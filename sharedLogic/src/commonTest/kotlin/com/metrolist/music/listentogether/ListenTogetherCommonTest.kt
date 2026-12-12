package com.metrolist.music.listentogether

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.metrolist.music.constants.ListenTogetherPreferenceNames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ListenTogetherCommonTest {
    @Test
    fun protocolConstantsAndPayloadNamesRemainStable() {
        assertEquals("create_room", MessageTypes.CREATE_ROOM)
        assertEquals("sync_playback", MessageTypes.SYNC_PLAYBACK)
        assertEquals("change_track", PlaybackActions.CHANGE_TRACK)

        val encoded = Json.encodeToString(JoinRoomPayload("AB12", "listener"))
        assertEquals("""{"room_code":"AB12","username":"listener"}""", encoded)
    }

    @Test
    fun preferenceNamesRemainStableForExistingStoredData() {
        assertEquals("listenTogetherServerUrl", ListenTogetherPreferenceNames.SERVER_URL)
        assertEquals("listenTogetherUsername", ListenTogetherPreferenceNames.USERNAME)
        assertEquals("enableListenTogether", ListenTogetherPreferenceNames.ENABLED)
        assertEquals("listenTogetherAutoApproval", ListenTogetherPreferenceNames.AUTO_APPROVAL)
        assertEquals("listenTogetherAutoApproveSuggestions", ListenTogetherPreferenceNames.AUTO_APPROVE_SUGGESTIONS)
        assertEquals("listenTogetherSyncVolume", ListenTogetherPreferenceNames.SYNC_VOLUME)
        assertEquals("listenTogetherInTopBar", ListenTogetherPreferenceNames.IN_TOP_BAR)
        assertEquals("listenTogetherSessionToken", ListenTogetherPreferenceNames.SESSION_TOKEN)
        assertEquals("listenTogetherRoomCode", ListenTogetherPreferenceNames.ROOM_CODE)
        assertEquals("listenTogetherUserId", ListenTogetherPreferenceNames.USER_ID)
        assertEquals("listenTogetherIsHost", ListenTogetherPreferenceNames.IS_HOST)
        assertEquals("listenTogetherSessionTimestamp", ListenTogetherPreferenceNames.SESSION_TIMESTAMP)
        assertEquals("listenTogetherBlockedUsers", ListenTogetherPreferenceNames.BLOCKED_USERS)
    }

    @Test
    fun serverCatalogRetainsDefaultSelection() {
        val defaultUrl = ListenTogetherServers.defaultServerUrl
        assertEquals("wss://metroserverx.meowery.eu/ws", defaultUrl)
        assertEquals(defaultUrl, ListenTogetherServers.servers.first().url)
        assertEquals(defaultUrl, ListenTogetherServers.findByUrl(defaultUrl)?.url)
    }

    @Test
    fun moderationKeepsExactMatchAndQueueFilteringBehavior() {
        val requests = listOf(
            JoinRequestPayload("1", "blocked"),
            JoinRequestPayload("2", "allowed"),
        )
        val suggestions = listOf(
            SuggestionReceivedPayload("s1", "1", "blocked", TrackInfo("t1", "one", "artist", duration = 1)),
            SuggestionReceivedPayload("s2", "2", "allowed", TrackInfo("t2", "two", "artist", duration = 2)),
        )
        val blocked = ListenTogetherModerationPolicy.block(emptySet(), "blocked")

        assertTrue(ListenTogetherModerationPolicy.isBlocked(blocked, "blocked"))
        assertFalse(ListenTogetherModerationPolicy.isBlocked(blocked, "Blocked"))
        assertEquals(listOf("allowed"), ListenTogetherModerationPolicy.visibleJoinRequests(requests, blocked).map { it.username })
        assertEquals(listOf("allowed"), ListenTogetherModerationPolicy.visibleSuggestions(suggestions, blocked).map { it.fromUsername })
        assertEquals(emptySet(), ListenTogetherModerationPolicy.unblock(blocked, "blocked"))
    }

    @Test
    fun playbackSynchronizationPreservesLatencyAndDriftBoundaries() {
        assertEquals(2_500L, ListenTogetherPlaybackPolicy.adjustedPlaybackPosition(2_000L, 500L, 1_000L))
        assertEquals(2_000L, ListenTogetherPlaybackPolicy.adjustedPlaybackPosition(2_000L, 1_500L, 1_000L))
        assertEquals(2_000L, ListenTogetherPlaybackPolicy.adjustedPlaybackPosition(2_000L, null, 1_000L))
        assertFalse(ListenTogetherPlaybackPolicy.shouldSeek(2_000L, ListenTogetherPlaybackPolicy.POSITION_TOLERANCE_MS))
        assertTrue(ListenTogetherPlaybackPolicy.shouldSeek(2_001L, ListenTogetherPlaybackPolicy.POSITION_TOLERANCE_MS))
        assertTrue(
            ListenTogetherPlaybackPolicy.shouldDebouncePlaybackCommand(
                alreadyInRequestedState = true,
                positionDifferenceMs = 1_999L,
                timeSinceLastSyncMs = 999L,
                positionToleranceMs = ListenTogetherPlaybackPolicy.POSITION_TOLERANCE_MS,
            ),
        )
        assertFalse(ListenTogetherPlaybackPolicy.isSyncDebounceWindowActive(ListenTogetherPlaybackPolicy.SYNC_DEBOUNCE_THRESHOLD_MS))
    }

    @Test
    fun clientEventsAndPendingActionsKeepTheirData() {
        val action = PendingAction.JoinRoom("AB12", "listener")
        assertEquals("AB12", (action as PendingAction.JoinRoom).roomCode)

        val event = ListenTogetherEvent.Reconnecting(attempt = 3, maxAttempts = 15)
        assertEquals(3, (event as ListenTogetherEvent.Reconnecting).attempt)
        assertEquals(ConnectionState.DISCONNECTED, ConnectionState.entries.first())
        assertEquals(RoomRole.NONE, RoomRole.entries.last())
        assertEquals(LogLevel.INFO, LogEntry("12:00", LogLevel.INFO, "connected").level)
    }

    @Test
    fun reconnectDelayPreservesTheCurrentCurveAndJitterRange() {
        assertEquals(2_000L, ListenTogetherSessionPolicy.calculateBackoffDelayMs(attempt = 1, randomUnit = 0.0))
        assertEquals(4_800L, ListenTogetherSessionPolicy.calculateBackoffDelayMs(attempt = 2, randomUnit = 1.0))
        assertEquals(38_400L, ListenTogetherSessionPolicy.calculateBackoffDelayMs(attempt = 15, randomUnit = 1.0))
    }

    @Test
    fun persistedSessionValidityPreservesExistingWindow() {
        val now = 1_000_000L
        val valid = ListenTogetherSessionPolicy.SESSION_GRACE_PERIOD_MS - 1
        assertTrue(ListenTogetherSessionPolicy.hasValidPersistedSession("token", "AB12", now - valid, now))
        assertFalse(ListenTogetherSessionPolicy.hasValidPersistedSession("", "AB12", now, now))
        assertFalse(ListenTogetherSessionPolicy.hasValidPersistedSession("token", "", now, now))
        assertFalse(ListenTogetherSessionPolicy.hasValidPersistedSession("token", "AB12", now - ListenTogetherSessionPolicy.SESSION_GRACE_PERIOD_MS, now))
    }
}
