package com.locationjoystick.feature.settings.impl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Unit tests for [GpsJoystickMigrator] using anonymized real .db fixtures.
 *
 * Coordinates and names in the fixtures have been randomized to avoid data leaks.
 * Structural counts (favorites, routes, waypoints) are extracted directly from
 * Realm's B-tree and Group table directory:
 *   20250809 — 3 named favs, 7 routes with 214 total waypoints
 *   20250812 — 3 named favs, 7 routes with 183 total waypoints
 *   20250901 — 4 named favs, 6 routes with 176 total waypoints
 *   20251004 — 4 named favs, 9 routes with 209 total waypoints
 *   20251008 — 4 named favs, 9 routes with 217 total waypoints
 *   20251008-1 — 4 named favs, 9 routes with 217 total waypoints (duplicate variant)
 *   20260508 — 8 named favs, 9 routes with 131 total waypoints
 *   20260520 — 4 named favs, 8 routes with 132 total waypoints
 *   20260613 — 0 favs, 2 routes with 21 total waypoints
 *   user_feedback — 30 named favs, 17 routes with 475 total waypoints
 */
class GpsJoystickMigratorTest {
    @Test
    fun `GPX import preserves named favorites and distinct routes`() {
        val gpx = """<gpx>
            <wpt lat="12.0" lon="34.0"><name>Saved point</name></wpt>
            <rte><name>First route</name><rtept lat="1.0" lon="2.0"/><rtept lat="3.0" lon="4.0"/></rte>
            <trk><name>Second route</name><trkseg><trkpt lat="5.0" lon="6.0"/></trkseg></trk>
        </gpx>"""
        val result = GpsJoystickMigrator.parse(gpx.toByteArray()).getOrThrow()
        assertEquals("Saved point", result.favorites.single().name)
        assertEquals(setOf("First route", "Second route"), result.routes.map { it.name }.toSet())
    }

    private fun loadFixture(name: String): ByteArray {
        val stream = javaClass.classLoader?.getResourceAsStream(name)
        assertNotNull("Test fixture not found: $name", stream)
        return stream!!.readBytes()
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private fun assertValidCoord(
        value: Double,
        label: String,
    ) {
        assertTrue("$label should be finite", value.isFinite())
        assertTrue("$label lat/lon should be plausible (abs <= 180)", Math.abs(value) <= 180.0)
    }

    private fun assertFavorites(
        migration: MigrationResult,
        expectedCount: Int,
    ) {
        assertEquals("favorites count", expectedCount, migration.favorites.size)
        migration.favorites.forEachIndexed { i, fav ->
            assertTrue("fav[$i].name should not be blank", fav.name.isNotBlank())
            assertValidCoord(fav.position.latitude, "fav[$i].lat")
            assertValidCoord(fav.position.longitude, "fav[$i].lon")
        }
    }

    private fun assertRoutes(
        migration: MigrationResult,
        expectedCount: Int,
        totalWaypoints: Int,
    ) {
        assertEquals("routes count", expectedCount, migration.routes.size)
        val actualTotal = migration.routes.sumOf { it.waypoints.size }
        assertEquals("total waypoints across all routes", totalWaypoints, actualTotal)
        migration.routes.forEachIndexed { ri, route ->
            assertTrue("route[$ri].name should not be blank", route.name.isNotBlank())
            assertTrue("route[$ri] should have ≥ 1 waypoint", route.waypoints.isNotEmpty())
            route.waypoints.forEachIndexed { wi, wp ->
                assertValidCoord(wp.position.latitude, "route[$ri].wp[$wi].lat")
                assertValidCoord(wp.position.longitude, "route[$ri].wp[$wi].lon")
            }
        }
    }

    // ── error cases ───────────────────────────────────────────────────────────

    @Test
    fun `returns failure on empty bytes`() {
        assertTrue(GpsJoystickMigrator.parse(ByteArray(0)).isFailure)
    }

    @Test
    fun `returns failure on non-realm bytes`() {
        assertTrue(GpsJoystickMigrator.parse("{}".toByteArray()).isFailure)
    }

    // ── synthetic structural fixtures (malformed input) ──────────────────────
    //
    // The structural parser walks live byte offsets through the file (array headers,
    // refs, cluster trees) rather than scanning for known-shape blocks, so a corrupt or
    // unexpected structure — a table that doesn't exist yet, a ref pointing past EOF, a
    // cluster whose root is unreachable — must degrade to an empty/partial result rather
    // than throw. These build a minimal valid Realm structural layout by hand (bottom-up,
    // since offsets are only known once each block is emitted) and then corrupt one part
    // of it per test.

    /** Minimal builder for the byte-level Realm array format `parseArrayHeader` decodes. */
    private class RealmBuilder {
        private val buf = ByteArrayOutputStream()

        /** Appends [block] and returns its byte offset in the eventual file, after the 24-byte file header. */
        private fun emit(block: ByteArray): Int {
            val offset = buf.size() + 24
            buf.write(block)
            return offset
        }

        private fun header(
            hasRefs: Boolean,
            widthIdx: Int,
            size: Int,
        ): ByteArray {
            val flags = (widthIdx and 7) or (if (hasRefs) 0x40 else 0)
            return byteArrayOf(
                0x41,
                0x41,
                0x41,
                0x41,
                flags.toByte(),
                (size ushr 16).toByte(),
                (size ushr 8).toByte(),
                size.toByte(),
            )
        }

        /** A ref/int array (widthScheme=1, elemBytes=width=8 → widthIdx 4). */
        fun refArray(refs: List<Long>): Int {
            val body = ByteArray(refs.size * 8)
            refs.forEachIndexed { i, r -> for (b in 0 until 8) body[i * 8 + b] = ((r ushr (b * 8)) and 0xff).toByte() }
            return emit(header(hasRefs = true, widthIdx = 4, size = refs.size) + body)
        }

        fun doublesArray(values: List<Double>): Int {
            val body = ByteBuffer.allocate(values.size * 8).order(ByteOrder.LITTLE_ENDIAN)
            values.forEach { body.putDouble(it) }
            return emit(header(hasRefs = false, widthIdx = 4, size = values.size) + body.array())
        }

        /** ArrayStringShort: each entry padded to [slotWidth] bytes, last byte = pad count. */
        fun stringArrayShort(
            names: List<String>,
            slotWidth: Int = 32,
        ): Int {
            val body = ByteArray(names.size * slotWidth)
            names.forEachIndexed { i, name ->
                val nb = name.toByteArray(Charsets.UTF_8)
                check(nb.size < slotWidth) { "'$name' too long for slotWidth=$slotWidth" }
                System.arraycopy(nb, 0, body, i * slotWidth, nb.size)
                body[i * slotWidth + slotWidth - 1] = (slotWidth - 1 - nb.size).toByte()
            }
            val widthIdx = intArrayOf(0, 1, 2, 4, 8, 16, 32, 64).indexOf(slotWidth)
            return emit(header(hasRefs = false, widthIdx = widthIdx, size = names.size) + body)
        }

        /** A 64-bit ref array; [inner] sets the B+tree inner-node flag. */
        fun wideRefArray(
            refs: List<Long>,
            inner: Boolean = false,
        ): Int {
            val body = ByteArray(refs.size * 8)
            refs.forEachIndexed { i, r -> for (b in 0 until 8) body[i * 8 + b] = ((r ushr (b * 8)) and 0xff).toByte() }
            val flags = 7 or 0x40 or (if (inner) 0x80 else 0)
            val head = header(hasRefs = true, widthIdx = 7, size = refs.size)
            head[4] = flags.toByte()
            return emit(head + body)
        }

        /** An 8-bit unsigned int array, the shape of a link list's target indices. */
        fun byteArray(values: List<Int>): Int =
            emit(
                header(hasRefs = false, widthIdx = 4, size = values.size) + ByteArray(values.size) { values[it].toByte() },
            )

        /** Prepends the 24-byte Realm file header with `topRef` pointing at [rootRef]. */
        fun build(rootRef: Int): ByteArray {
            val header = ByteArray(24)
            for (b in 0 until 8) header[b] = ((rootRef.toLong() ushr (b * 8)) and 0xff).toByte()
            header[16] = 'T'.code.toByte()
            header[17] = '-'.code.toByte()
            header[18] = 'D'.code.toByte()
            header[19] = 'B'.code.toByte()
            return header + buf.toByteArray()
        }
    }

    /** Builds a single-table, non-cluster (pre-Cluster) `class_PlaceLocationData` table. */
    private fun buildFavoritesRealm(
        columnNames: List<String>,
        columnValueRefs: (RealmBuilder) -> List<Int>,
    ): ByteArray {
        val b = RealmBuilder()
        val colNamesRef = b.stringArrayShort(columnNames)
        val specRef = b.refArray(listOf(0L, colNamesRef.toLong()))
        val colsRef = b.refArray(columnValueRefs(b).map { it.toLong() })
        val tableRef = b.refArray(listOf(specRef.toLong(), colsRef.toLong()))
        val schemaRef = b.stringArrayShort(listOf("class_PlaceLocationData"))
        val tablesRef = b.refArray(listOf(tableRef.toLong()))
        val rootRef = b.refArray(listOf(schemaRef.toLong(), tablesRef.toLong()))
        return b.build(rootRef)
    }

    @Test
    fun `route waypoints resolve when coordinate columns span several B+tree leaves`() {
        val b = RealmBuilder()

        fun tagged(n: Int) = (n.toLong() shl 1) or 1L

        fun split(values: List<Double>): Int {
            val first = b.doublesArray(values.subList(0, 2))
            val second = b.doublesArray(values.subList(2, 3))
            return b.wideRefArray(listOf(tagged(2), first.toLong(), second.toLong(), tagged(3)), inner = true)
        }
        val lats = split(listOf(1.0, 2.0, 3.0))
        val lons = split(listOf(10.0, 20.0, 30.0))
        val coordSpec = b.wideRefArray(listOf(0L, b.stringArrayShort(listOf("latitude", "longitude")).toLong()))
        val coordTable = b.wideRefArray(listOf(coordSpec.toLong(), b.wideRefArray(listOf(lats.toLong(), lons.toLong())).toLong()))

        val link = b.byteArray(listOf(0, 1, 2))
        val routeSpec = b.wideRefArray(listOf(0L, b.stringArrayShort(listOf("name", "coordinates")).toLong()))
        val routeCols =
            b.wideRefArray(listOf(b.stringArrayShort(listOf("Loop")).toLong(), b.wideRefArray(listOf(link.toLong())).toLong()))
        val routeTable = b.wideRefArray(listOf(routeSpec.toLong(), routeCols.toLong()))

        val schema = b.stringArrayShort(listOf("class_CoordinateData", "class_RouteData"))
        val tables = b.wideRefArray(listOf(coordTable.toLong(), routeTable.toLong()))
        val root = b.wideRefArray(listOf(schema.toLong(), tables.toLong()))

        val route =
            GpsJoystickMigrator
                .parse(b.build(root))
                .getOrThrow()
                .routes
                .single()
        assertEquals(listOf(1.0 to 10.0, 2.0 to 20.0, 3.0 to 30.0), route.waypoints.map { it.position.latitude to it.position.longitude })
    }

    @Test
    fun `valid header with no tables returns empty migration`() {
        val b = RealmBuilder()
        val schemaRef = b.stringArrayShort(emptyList())
        val tablesRef = b.refArray(emptyList())
        val rootRef = b.refArray(listOf(schemaRef.toLong(), tablesRef.toLong()))
        val result = GpsJoystickMigrator.parse(b.build(rootRef))
        assertTrue(result.isSuccess)
        val m = result.getOrThrow()
        assertTrue(m.favorites.isEmpty())
        assertTrue(m.routes.isEmpty())
    }

    @Test
    fun `table ref pointing past EOF is skipped, not crashed on`() {
        val b = RealmBuilder()
        val schemaRef = b.stringArrayShort(listOf("class_PlaceLocationData"))
        val tablesRef = b.refArray(listOf(999_999_999L))
        val rootRef = b.refArray(listOf(schemaRef.toLong(), tablesRef.toLong()))
        val result = GpsJoystickMigrator.parse(b.build(rootRef))
        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().favorites.isEmpty())
    }

    @Test
    fun `unreachable cluster root yields no favorites, not a crash`() {
        val b = RealmBuilder()
        val colNamesRef = b.stringArrayShort(listOf("name", "latitude", "longitude"))
        val specRef = b.refArray(listOf(0L, colNamesRef.toLong()))
        // size 3 → isCluster=true; clusterRoot (index 2) points past EOF.
        val tableRef = b.refArray(listOf(specRef.toLong(), 0L, 999_999_999L))
        val schemaRef = b.stringArrayShort(listOf("class_PlaceLocationData"))
        val tablesRef = b.refArray(listOf(tableRef.toLong()))
        val rootRef = b.refArray(listOf(schemaRef.toLong(), tablesRef.toLong()))
        val result = GpsJoystickMigrator.parse(b.build(rootRef))
        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().favorites.isEmpty())
    }

    @Test
    fun `table missing the latitude column degrades to zero favorites`() {
        // Spec declares only "name" and "longitude" — no "latitude" — matching a real column
        // dropped from an older/newer GPS Joystick schema variant.
        val bytes =
            buildFavoritesRealm(columnNames = listOf("name", "longitude")) { b ->
                listOf(b.stringArrayShort(listOf("Home")), b.doublesArray(listOf(2.3522)))
            }
        val result = GpsJoystickMigrator.parse(bytes)
        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().favorites.isEmpty())
    }

    @Test
    fun `truncated structural file degrades gracefully instead of throwing`() {
        // Truncates a real (cluster-format) fixture rather than a synthetic one — this is the
        // format real GPS Joystick exports actually use, so it's the more representative case.
        val bytes = loadFixture("gpsjoystick_20260613213704.db")
        val result = GpsJoystickMigrator.parse(bytes.copyOfRange(0, bytes.size / 2))
        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().favorites.isEmpty())
    }

    // ── per-fixture tests ─────────────────────────────────────────────────────

    @Test
    fun `20250809 - 3 named favs and 7 routes with 214 waypoints`() {
        val result = GpsJoystickMigrator.parse(loadFixture("gpsjoystick_20250809211402.db"))
        assertTrue(result.isSuccess)
        val m = result.getOrThrow()
        assertFavorites(m, expectedCount = 3)
        assertRoutes(m, expectedCount = 7, totalWaypoints = 214)
    }

    @Test
    fun `20250812 - 3 named favs and 7 routes with 183 waypoints`() {
        val result = GpsJoystickMigrator.parse(loadFixture("gpsjoystick_20250812234223.db"))
        assertTrue(result.isSuccess)
        val m = result.getOrThrow()
        assertFavorites(m, expectedCount = 3)
        assertRoutes(m, expectedCount = 7, totalWaypoints = 183)
    }

    @Test
    fun `20250901 - 4 named favs and 6 routes with 176 waypoints`() {
        val result = GpsJoystickMigrator.parse(loadFixture("gpsjoystick_20250901192919.db"))
        assertTrue(result.isSuccess)
        val m = result.getOrThrow()
        assertFavorites(m, expectedCount = 4)
        assertRoutes(m, expectedCount = 6, totalWaypoints = 176)
    }

    @Test
    fun `20251004 - 4 named favs and 9 routes with 209 waypoints`() {
        val result = GpsJoystickMigrator.parse(loadFixture("gpsjoystick_20251004095615.db"))
        assertTrue(result.isSuccess)
        val m = result.getOrThrow()
        assertFavorites(m, expectedCount = 4)
        assertRoutes(m, expectedCount = 9, totalWaypoints = 209)
    }

    @Test
    fun `20251008 - 4 named favs and 9 routes with 217 waypoints`() {
        val result = GpsJoystickMigrator.parse(loadFixture("gpsjoystick_20251008134939.db"))
        assertTrue(result.isSuccess)
        val m = result.getOrThrow()
        assertFavorites(m, expectedCount = 4)
        assertRoutes(m, expectedCount = 9, totalWaypoints = 217)
    }

    @Test
    fun `20251008-1 - duplicate variant same expectations`() {
        val result = GpsJoystickMigrator.parse(loadFixture("gpsjoystick_20251008134939-1.db"))
        assertTrue(result.isSuccess)
        val m = result.getOrThrow()
        assertFavorites(m, expectedCount = 4)
        assertRoutes(m, expectedCount = 9, totalWaypoints = 217)
    }

    @Test
    fun `20260508 - 8 named favs and 9 routes with 131 waypoints`() {
        val result = GpsJoystickMigrator.parse(loadFixture("gpsjoystick_20260508222509.db"))
        assertTrue(result.isSuccess)
        val m = result.getOrThrow()
        assertFavorites(m, expectedCount = 8)
        assertRoutes(m, expectedCount = 9, totalWaypoints = 131)
    }

    @Test
    fun `20260520 - 4 named favs and 8 routes with 132 waypoints`() {
        val result = GpsJoystickMigrator.parse(loadFixture("gpsjoystick_20260520131222.db"))
        assertTrue(result.isSuccess)
        val m = result.getOrThrow()
        assertFavorites(m, expectedCount = 4)
        assertRoutes(m, expectedCount = 8, totalWaypoints = 132)
    }

    @Test
    fun `20260613 - 0 favs and 2 routes with 21 waypoints`() {
        val result = GpsJoystickMigrator.parse(loadFixture("gpsjoystick_20260613213704.db"))
        assertTrue(result.isSuccess)
        val m = result.getOrThrow()
        assertFavorites(m, expectedCount = 0)
        assertRoutes(m, expectedCount = 2, totalWaypoints = 21)
    }

    @Test
    fun testGpsJoystickImportUserFeedback() {
        val result = GpsJoystickMigrator.parse(loadFixture("gpsjoystick_user_feedback.db"))
        assertTrue(result.isSuccess)
        val m = result.getOrThrow()
        assertFavorites(m, expectedCount = 30)
        assertRoutes(m, expectedCount = 17, totalWaypoints = 475)
    }

    // ── GPX format (newer GPS Joystick exports) ──────────────────────────────

    @Test
    fun `bare wpt GPX imports a favorite and retains the single-route fallback`() {
        val result = GpsJoystickMigrator.parse(loadFixture("gpsjoystick_20260904003942.gpx.txt"))
        assertTrue(result.isSuccess)
        val m = result.getOrThrow()
        assertEquals(1, m.favorites.size)
        assertRoutes(m, expectedCount = 1, totalWaypoints = 1)
        assertEquals("Imported Route", m.routes[0].name)
    }

    @Test
    fun `GPX export with a trk imports as a named route`() {
        val gpx =
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <gpx version="1.1"><trk><name>Morning walk</name><trkseg>
            <trkpt lat="35.0" lon="132.0"/><trkpt lat="35.1" lon="132.1"/>
            </trkseg></trk></gpx>
            """.trimIndent()
        val result = GpsJoystickMigrator.parse(gpx.toByteArray())
        assertTrue(result.isSuccess)
        val m = result.getOrThrow()
        assertTrue(m.favorites.isEmpty())
        assertRoutes(m, expectedCount = 1, totalWaypoints = 2)
        assertEquals("Morning walk", m.routes[0].name)
    }

    @Test
    fun `GPS Joystick db files do not contain speed profiles`() {
        listOf(
            "gpsjoystick_20260508222509.db",
            "gpsjoystick_20250901192919.db",
        ).forEach { fixture ->
            val m = GpsJoystickMigrator.parse(loadFixture(fixture)).getOrThrow()
            assertEquals("$fixture walkSpeed", null, m.walkSpeed)
            assertEquals("$fixture runSpeed", null, m.runSpeed)
            assertEquals("$fixture bikeSpeed", null, m.bikeSpeed)
        }
    }
}
