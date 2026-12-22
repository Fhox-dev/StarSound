/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.metrolist.music.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

fun extractJsonArray(raw: String): JsonArray {
    val trimmed = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
    val start = trimmed.indexOf('[')
    val end = trimmed.lastIndexOf(']')
    require(start >= 0 && end > start) { "AI response did not contain a JSON array" }
    return Json.parseToJsonElement(trimmed.substring(start, end + 1)) as? JsonArray
        ?: throw IllegalArgumentException("AI response did not contain a JSON array")
}

fun extractJsonErrorMessage(raw: String): String? {
    val root = runCatching { Json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return null
    val nestedMessage = (root["error"] as? JsonObject)?.get("message")
        ?.takeUnless { it == JsonNull }
        ?.let { (it as? JsonPrimitive)?.content ?: it.toString() }
        ?.takeIf(String::isNotBlank)
    val errorText = root["error"]
        ?.takeUnless { it == JsonNull }
        ?.let { (it as? JsonPrimitive)?.content ?: it.toString() }
        ?.takeIf(String::isNotBlank)
    return nestedMessage ?: errorText
}
