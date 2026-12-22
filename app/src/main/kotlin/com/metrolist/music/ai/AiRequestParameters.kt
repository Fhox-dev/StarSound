/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

// Adapted for Iride from ArchiveTune; upstream implementation retained (2026-10-25).
package com.metrolist.music.ai

import org.json.JSONObject

object AiRequestParameters {
    fun normalize(value: String): String = AiRequestParametersPolicy.normalize(value)

    internal fun applyTo(body: JSONObject, value: String) {
        val normalized = normalize(value)
        if (normalized.isEmpty()) return
        val parameters = JSONObject(normalized)
        if (parameters.has("max_tokens") && !parameters.isNull("max_tokens")) body.remove("max_completion_tokens")
        if (parameters.has("max_completion_tokens") && !parameters.isNull("max_completion_tokens")) body.remove("max_tokens")
        parameters.keys().forEach { name ->
            if (parameters.isNull(name)) body.remove(name) else body.put(name, parameters.get(name))
        }
    }
}
