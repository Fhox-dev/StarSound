/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.listentogether

/** Pure blocked-user rules used by the platform-specific Listen Together client. */
object ListenTogetherModerationPolicy {
    fun block(
        blocked: Set<String>,
        username: String,
    ): Set<String> = blocked + username

    fun unblock(
        blocked: Set<String>,
        username: String,
    ): Set<String> = blocked - username

    fun isBlocked(
        blocked: Set<String>,
        username: String,
    ): Boolean = username in blocked

    fun visibleJoinRequests(
        requests: List<JoinRequestPayload>,
        blocked: Set<String>,
    ): List<JoinRequestPayload> = requests.filter { it.username !in blocked }

    fun visibleSuggestions(
        suggestions: List<SuggestionReceivedPayload>,
        blocked: Set<String>,
    ): List<SuggestionReceivedPayload> = suggestions.filter { it.fromUsername !in blocked }
}
