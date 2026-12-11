package com.metrolist.innertube.utils

fun parseCookieString(cookie: String): Map<String, String> =
    cookie.split("; ")
        .filter { it.isNotEmpty() }
        .mapNotNull { part ->
            val splitIndex = part.indexOf('=')
            if (splitIndex == -1) null
            else part.substring(0, splitIndex) to part.substring(splitIndex + 1)
        }
        .toMap()

fun sapisidAuthorizationHeader(
    cookieValues: Map<String, String>,
    timestampSeconds: Long,
    origin: String,
    sha1: (String) -> String,
): String? {
    val sapisid = cookieValues["SAPISID"] ?: return null
    val digest = sha1("$timestampSeconds $sapisid $origin")
    return "SAPISIDHASH ${timestampSeconds}_$digest"
}

fun String.parseTime(): Int? {
    try {
        val parts = split(":").map { it.toInt() }
        if (parts.size == 2) {
            return parts[0] * 60 + parts[1]
        }
        if (parts.size == 3) {
            return parts[0] * 3600 + parts[1] * 60 + parts[2]
        }
    } catch (e: Exception) {
        return null
    }
    return null
}

fun isPrivateId(browseId: String): Boolean = browseId.contains("privately")
