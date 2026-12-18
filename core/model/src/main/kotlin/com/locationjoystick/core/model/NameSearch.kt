package com.locationjoystick.core.model

/**
 * Case-insensitive substring match used by favorites and routes list search.
 * Blank [query] matches everything. [extra] is an optional second field (e.g. favorite category).
 */
fun matchesNameSearch(
    name: String,
    query: String,
    extra: String? = null,
): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    if (name.contains(q, ignoreCase = true)) return true
    return extra?.contains(q, ignoreCase = true) == true
}

fun FavoriteLocation.matchesSearch(query: String): Boolean =
    matchesNameSearch(name, query, extra = category) || (isHot() && hotIdMatches(id, query))

fun Route.matchesSearch(query: String): Boolean = matchesNameSearch(name, query, extra = category) || (isHot() && hotIdMatches(id, query))

/**
 * A hot entry's city is stored only in its id, so city search reads the id. The id keeps
 * a-z and 0-9 and turns the rest into "_", so the query gets the same treatment.
 */
private fun hotIdMatches(
    id: String,
    query: String,
): Boolean {
    val q = query.trim().lowercase()
    if (q.count { it in 'a'..'z' } < 2) return false
    return id.removePrefix("hot_route_").removePrefix("hot_").contains(q.replace(Regex("[^a-z0-9]"), "_"))
}
