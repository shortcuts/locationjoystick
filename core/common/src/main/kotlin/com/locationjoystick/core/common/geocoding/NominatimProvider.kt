package com.locationjoystick.core.common.geocoding

import android.util.Log
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.common.util.NominatimSearchClient
import com.locationjoystick.core.common.util.roundTenth
import com.locationjoystick.core.model.LatLng
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

private const val TAG = "NominatimProvider"
private const val SEARCH_LIMIT = 5

class NominatimProvider(
    private val language: () -> String = { Locale.getDefault().toLanguageTag() },
) : GeocodingProvider {
    private val searchClient = NominatimSearchClient(::fetchSearch, language = language)

    override suspend fun search(
        query: String,
        near: LatLng?,
    ): List<GeocodeResult> = searchClient.search(query, near) ?: throw IOException("Nominatim search failed")

    override suspend fun reverse(
        lat: Double,
        lon: Double,
    ): ReverseGeocodeResult? = parseReverseResponse(get("${AppConstants.NominatimConstants.REVERSE_URL}?lat=$lat&lon=$lon&format=json"))

    private suspend fun fetchSearch(
        query: String,
        near: LatLng?,
    ): List<GeocodeResult> =
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            parseSearchResponse(
                get(
                    "${AppConstants.NominatimConstants.SEARCH_URL}?q=$encoded&format=json&limit=$SEARCH_LIMIT${nominatimViewboxParam(
                        near,
                    )}",
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Search failed", e)
            throw e
        }

    private suspend fun get(url: String): String =
        withContext(Dispatchers.IO) {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "locationjoystick/1.0")
            // Without it, names come back in the local script of the place.
            conn.setRequestProperty("Accept-Language", acceptLanguage(language()))
            conn.connectTimeout = AppConstants.NominatimConstants.CONNECT_TIMEOUT_MS
            conn.readTimeout = AppConstants.NominatimConstants.READ_TIMEOUT_MS
            try {
                conn.inputStream.bufferedReader().readText()
            } finally {
                conn.disconnect()
            }
        }
}

/** A plain Chinese tag returns both scripts in one name ("法国;法國"), so the script goes first. */
internal fun acceptLanguage(tag: String): String {
    val script =
        when {
            !tag.startsWith("zh") -> return "$tag,en;q=0.5"
            listOf("Hant", "TW", "HK", "MO").any { it in tag } -> "zh-Hant"
            else -> "zh-Hans"
        }
    return "$script,$tag;q=0.9,en;q=0.5"
}

/** Soft box (`bounded=0`): ranks nearby places first without hiding far ones. Plain templates, never a locale-aware format. */
internal fun nominatimViewboxParam(near: LatLng?): String {
    if (near == null) return ""
    val half = AppConstants.NominatimConstants.VIEWBOX_HALF_SPAN_DEG
    val west = roundTenth((near.longitude - half).coerceIn(-180.0, 180.0))
    val east = roundTenth((near.longitude + half).coerceIn(-180.0, 180.0))
    val north = roundTenth((near.latitude + half).coerceIn(-90.0, 90.0))
    val south = roundTenth((near.latitude - half).coerceIn(-90.0, 90.0))
    return "&viewbox=$west,$north,$east,$south&bounded=0"
}

internal fun parseSearchResponse(body: String): List<GeocodeResult> {
    val array = JSONArray(body)
    return (0 until minOf(array.length(), SEARCH_LIMIT)).mapNotNull { i ->
        try {
            val obj = array.getJSONObject(i)
            GeocodeResult(
                lat = obj.getDouble("lat"),
                lon = obj.getDouble("lon"),
                displayName = obj.getString("display_name"),
            )
        } catch (_: Exception) {
            null
        }
    }
}

internal fun parseReverseResponse(body: String): ReverseGeocodeResult? {
    val address = JSONObject(body).optJSONObject("address") ?: return null

    fun field(name: String) = address.optString(name).takeIf { it.isNotBlank() }
    return ReverseGeocodeResult(
        locality = field("city") ?: field("town") ?: field("village") ?: field("municipality"),
        region = field("state"),
        country = field("country"),
    )
}
