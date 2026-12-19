package com.locationjoystick.core.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.math.BigInteger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Google Maps "Share" links are often shortened (e.g. https://goo.gl/maps/xxxx or
 * https://maps.app.goo.gl/xxxx) and carry no coordinates themselves — the real lat/lon only
 * appears in the URL the shortener redirects to. This follows that redirect chain to recover it.
 * A named place redirects to a URL with a place ID only, so a second request asks Google for its pin.
 */
@Singleton
class GoogleMapsShortLinkResolver
    @Inject
    constructor() {
        internal var client: OkHttpClient =
            OkHttpClient
                .Builder()
                .followRedirects(true)
                .followSslRedirects(true)
                .build()

        fun isShortLink(url: String): Boolean {
            val host = url.toHttpUrlOrNull()?.host ?: return false
            return host == "goo.gl" || host == "maps.app.goo.gl"
        }

        suspend fun resolve(url: String): String? =
            withContext(Dispatchers.IO) {
                runCatching {
                    val resolved = client.newCall(Request.Builder().url(url).build()).execute().use { it.request.url.toString() }
                    runCatching { placeUrl(resolved) }.getOrNull() ?: resolved
                }.getOrNull()
            }

        /** Unofficial endpoint: the embed page of a place carries its pin. Never read the normal page, which centres on the caller's IP. */
        private fun placeUrl(url: String): String? {
            if ("!3d" in url) return null
            val (id, cid) = PLACE_ID.find(url)?.destructured ?: return null
            val lookup = "https://maps.google.com/maps?cid=${BigInteger(cid, 16)}&output=embed"
            val body =
                client.newCall(Request.Builder().url(lookup).build()).execute().use { it.body?.string() } ?: return null
            // Anchored on the place ID, so the camera position elsewhere in the page never matches.
            val pin = Regex("""\["$id","(?:[^"\\]|\\.)*",\[(-?\d+\.\d+),(-?\d+\.\d+)\]""")
            val (lat, lon) = pin.find(body)?.destructured ?: return null
            return "https://www.google.com/maps/search/?api=1&query=$lat,$lon"
        }

        private companion object {
            val PLACE_ID = Regex("""!1s(0x[0-9a-f]+:0x([0-9a-f]+))""")
        }
    }
