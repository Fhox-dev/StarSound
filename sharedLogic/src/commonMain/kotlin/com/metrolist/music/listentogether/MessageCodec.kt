/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.listentogether

import okio.Buffer

/**
 * Cross-platform codec for the Listen Together Protocol Buffers wire format.
 * The field numbers match metroproto/listentogether.proto.
 */
class MessageCodec(
    var compressionEnabled: Boolean = false,
) {
    fun encode(msgType: String, payload: Any?): ByteArray {
        var payloadBytes = payload?.let(::encodePayload) ?: byteArrayOf()
        var compressed = false
        if (compressionEnabled && payloadBytes.size > COMPRESSION_THRESHOLD) {
            val compressedBytes = gzip(payloadBytes)
            if (compressedBytes.size < payloadBytes.size) {
                payloadBytes = compressedBytes
                compressed = true
            }
        }
        return ListenTogetherEnvelopeCodec.encode(msgType, payloadBytes, compressed)
    }

    fun decode(data: ByteArray): Pair<String, ByteArray> {
        val envelope = ListenTogetherEnvelopeCodec.decode(data)
        val payload = if (envelope.compressed) {
            runCatching { gunzip(envelope.payload) }.getOrDefault(envelope.payload)
        } else {
            envelope.payload
        }
        return envelope.type to payload
    }

    fun decodePayload(msgType: String, payloadBytes: ByteArray): Any? {
        if (payloadBytes.isEmpty()) return null
        if (msgType !in DECODED_MESSAGE_TYPES) return null
        val message = ProtoMessage.parse(payloadBytes)
        return when (msgType) {
            MessageTypes.ROOM_CREATED -> RoomCreatedPayload(
                roomCode = message.string(1),
                userId = message.string(2),
                sessionToken = message.string(3),
            )
            MessageTypes.JOIN_REQUEST -> JoinRequestPayload(
                userId = message.string(1),
                username = message.string(2),
            )
            MessageTypes.JOIN_APPROVED -> JoinApprovedPayload(
                roomCode = message.string(1),
                userId = message.string(2),
                sessionToken = message.string(3),
                state = decodeRoomState(message.message(4)),
            )
            MessageTypes.JOIN_REJECTED -> JoinRejectedPayload(message.string(1))
            MessageTypes.USER_JOINED -> UserJoinedPayload(
                userId = message.string(1),
                username = message.string(2),
            )
            MessageTypes.USER_LEFT -> UserLeftPayload(
                userId = message.string(1),
                username = message.string(2),
            )
            MessageTypes.SYNC_PLAYBACK -> PlaybackActionPayload(
                action = message.string(1),
                trackId = message.string(2).takeIf(String::isNotEmpty),
                position = message.long(3).takeIf { it > 0 },
                trackInfo = message.messageOrNull(4)?.let(::decodeTrackInfo),
                insertNext = message.boolean(5).takeIf { it },
                queue = message.messages(6).map(::decodeTrackInfo),
                queueTitle = message.string(7).takeIf(String::isNotEmpty),
                volume = message.float(8).takeIf { it > 0f },
                serverTime = message.long(9).takeIf { it > 0 },
            )
            MessageTypes.BUFFER_WAIT -> BufferWaitPayload(
                trackId = message.string(1),
                waitingFor = message.strings(2),
            )
            MessageTypes.BUFFER_COMPLETE -> BufferCompletePayload(message.string(1))
            MessageTypes.ERROR -> ErrorPayload(
                code = message.string(1),
                message = message.string(2),
            )
            MessageTypes.HOST_CHANGED -> HostChangedPayload(
                newHostId = message.string(1),
                newHostName = message.string(2),
            )
            MessageTypes.KICKED -> KickedPayload(message.string(1))
            MessageTypes.SYNC_STATE -> SyncStatePayload(
                currentTrack = message.messageOrNull(1)?.let(::decodeTrackInfo),
                isPlaying = message.boolean(2),
                position = message.long(3),
                lastUpdate = message.long(4),
                queue = message.messages(5).map(::decodeTrackInfo),
                volume = message.float(6).takeIf { it > 0f },
            )
            MessageTypes.RECONNECTED -> ReconnectedPayload(
                roomCode = message.string(1),
                userId = message.string(2),
                state = decodeRoomState(message.message(3)),
                isHost = message.boolean(4),
            )
            MessageTypes.USER_RECONNECTED -> UserReconnectedPayload(
                userId = message.string(1),
                username = message.string(2),
            )
            MessageTypes.USER_DISCONNECTED -> UserDisconnectedPayload(
                userId = message.string(1),
                username = message.string(2),
            )
            MessageTypes.SUGGESTION_RECEIVED -> SuggestionReceivedPayload(
                suggestionId = message.string(1),
                fromUserId = message.string(2),
                fromUsername = message.string(3),
                trackInfo = decodeTrackInfo(message.message(4)),
            )
            MessageTypes.SUGGESTION_APPROVED -> SuggestionApprovedPayload(
                suggestionId = message.string(1),
                trackInfo = decodeTrackInfo(message.message(2)),
            )
            MessageTypes.SUGGESTION_REJECTED -> SuggestionRejectedPayload(
                suggestionId = message.string(1),
                reason = message.string(2).takeIf(String::isNotEmpty),
            )
            else -> null
        }
    }

    private fun encodePayload(payload: Any): ByteArray = when (payload) {
        is CreateRoomPayload -> proto {
            string(1, payload.username)
        }
        is JoinRoomPayload -> proto {
            string(1, payload.roomCode)
            string(2, payload.username)
        }
        is ApproveJoinPayload -> proto {
            string(1, payload.userId)
        }
        is RejectJoinPayload -> proto {
            string(1, payload.userId)
            string(2, payload.reason ?: "")
        }
        is PlaybackActionPayload -> proto {
            string(1, payload.action)
            string(2, payload.trackId ?: "")
            long(3, payload.position ?: 0L)
            payload.trackInfo?.let { message(4, encodeTrackInfo(it)) }
            boolean(5, payload.insertNext ?: false)
            payload.queue?.forEach { message(6, encodeTrackInfo(it)) }
            string(7, payload.queueTitle ?: "")
            float(8, payload.volume ?: 1f)
            long(9, payload.serverTime ?: 0L)
        }
        is BufferReadyPayload -> proto {
            string(1, payload.trackId)
        }
        is KickUserPayload -> proto {
            string(1, payload.userId)
            string(2, payload.reason ?: "")
        }
        is SuggestTrackPayload -> proto {
            message(1, encodeTrackInfo(payload.trackInfo))
        }
        is ApproveSuggestionPayload -> proto {
            string(1, payload.suggestionId)
        }
        is RejectSuggestionPayload -> proto {
            string(1, payload.suggestionId)
            string(2, payload.reason ?: "")
        }
        is ReconnectPayload -> proto {
            string(1, payload.sessionToken)
        }
        is TransferHostPayload -> proto {
            string(1, payload.newHostId)
        }
        else -> throw IllegalArgumentException(
            "Unsupported payload type: " + payload::class.simpleName,
        )
    }

    private fun encodeTrackInfo(track: TrackInfo): ByteArray = proto {
        string(1, track.id)
        string(2, track.title)
        string(3, track.artist)
        string(4, track.album ?: "")
        long(5, track.duration)
        string(6, track.thumbnail ?: "")
        string(7, track.suggestedBy ?: "")
    }

    private fun decodeTrackInfo(bytes: ByteArray): TrackInfo {
        val message = ProtoMessage.parse(bytes)
        return TrackInfo(
            id = message.string(1),
            title = message.string(2),
            artist = message.string(3),
            album = message.string(4).takeIf(String::isNotEmpty),
            duration = message.long(5),
            thumbnail = message.string(6).takeIf(String::isNotEmpty),
            suggestedBy = message.string(7).takeIf(String::isNotEmpty),
        )
    }

    private fun decodeRoomState(bytes: ByteArray): RoomState {
        val message = ProtoMessage.parse(bytes)
        return RoomState(
            roomCode = message.string(1),
            hostId = message.string(2),
            users = message.messages(3).map(::decodeUserInfo),
            currentTrack = message.messageOrNull(4)?.let(::decodeTrackInfo),
            isPlaying = message.boolean(5),
            position = message.long(6),
            lastUpdate = message.long(7),
            volume = message.float(8),
            queue = message.messages(9).map(::decodeTrackInfo),
        )
    }

    private fun decodeUserInfo(bytes: ByteArray): UserInfo {
        val message = ProtoMessage.parse(bytes)
        return UserInfo(
            userId = message.string(1),
            username = message.string(2),
            isHost = message.boolean(3),
            isConnected = message.boolean(4),
        )
    }

    private fun gzip(bytes: ByteArray): ByteArray {
        return gzipPayload(bytes)
    }

    private fun gunzip(bytes: ByteArray): ByteArray {
        return gunzipPayload(bytes)
    }

    private inline fun proto(block: ProtoWriter.() -> Unit): ByteArray =
        ProtoWriter().apply(block).toByteArray()

    private companion object {
        const val COMPRESSION_THRESHOLD = 100
        val DECODED_MESSAGE_TYPES = setOf(
            MessageTypes.ROOM_CREATED,
            MessageTypes.JOIN_REQUEST,
            MessageTypes.JOIN_APPROVED,
            MessageTypes.JOIN_REJECTED,
            MessageTypes.USER_JOINED,
            MessageTypes.USER_LEFT,
            MessageTypes.SYNC_PLAYBACK,
            MessageTypes.BUFFER_WAIT,
            MessageTypes.BUFFER_COMPLETE,
            MessageTypes.ERROR,
            MessageTypes.HOST_CHANGED,
            MessageTypes.KICKED,
            MessageTypes.SYNC_STATE,
            MessageTypes.RECONNECTED,
            MessageTypes.USER_RECONNECTED,
            MessageTypes.USER_DISCONNECTED,
            MessageTypes.SUGGESTION_RECEIVED,
            MessageTypes.SUGGESTION_APPROVED,
            MessageTypes.SUGGESTION_REJECTED,
        )
    }
}

private class ProtoWriter {
    private val output = Buffer()

    fun string(field: Int, value: String) {
        if (value.isNotEmpty()) lengthDelimited(field, value.encodeToByteArray())
    }

    fun long(field: Int, value: Long) {
        if (value != 0L) {
            tag(field, WIRE_VARINT)
            varint(value)
        }
    }

    fun boolean(field: Int, value: Boolean) {
        if (value) {
            tag(field, WIRE_VARINT)
            varint(1L)
        }
    }

    fun float(field: Int, value: Float) {
        if (value != 0f) {
            tag(field, WIRE_FIXED32)
            output.writeIntLe(value.toBits())
        }
    }

    fun message(field: Int, value: ByteArray) {
        lengthDelimited(field, value)
    }

    fun toByteArray(): ByteArray = output.readByteArray()

    private fun lengthDelimited(field: Int, value: ByteArray) {
        tag(field, WIRE_LENGTH_DELIMITED)
        varint(value.size.toLong())
        output.write(value)
    }

    private fun tag(field: Int, wireType: Int) {
        require(field > 0 && field <= MAX_FIELD_NUMBER) { "Invalid Protocol Buffers field number" }
        varint((field.toLong() shl 3) or wireType.toLong())
    }

    private fun varint(value: Long) {
        var remaining = value
        while (remaining and -128L != 0L) {
            output.writeByte(((remaining and 0x7f) or 0x80).toInt())
            remaining = remaining ushr 7
        }
        output.writeByte(remaining.toInt())
    }
}

private class ProtoMessage private constructor(
    private val fields: Map<Int, List<ProtoValue>>,
) {
    fun string(field: Int, default: String = ""): String =
        lengthDelimited(field)?.decodeToString(throwOnInvalidSequence = true) ?: default

    fun strings(field: Int): List<String> =
        fields[field].orEmpty().mapNotNull {
            (it as? ProtoValue.Bytes)?.value?.decodeToString(throwOnInvalidSequence = true)
        }

    fun long(field: Int, default: Long = 0L): Long =
        fields[field].orEmpty().lastOrNull { it is ProtoValue.Varint }
            ?.let { (it as ProtoValue.Varint).value } ?: default

    fun boolean(field: Int, default: Boolean = false): Boolean =
        fields[field].orEmpty().lastOrNull { it is ProtoValue.Varint }
            ?.let { (it as ProtoValue.Varint).value != 0L } ?: default

    fun float(field: Int, default: Float = 0f): Float =
        fields[field].orEmpty().lastOrNull { it is ProtoValue.Fixed32 }
            ?.let { (it as ProtoValue.Fixed32).value } ?: default

    fun message(field: Int): ByteArray = lengthDelimited(field) ?: byteArrayOf()

    fun messageOrNull(field: Int): ByteArray? = lengthDelimited(field)

    fun messages(field: Int): List<ByteArray> =
        fields[field].orEmpty().mapNotNull { (it as? ProtoValue.Bytes)?.value }

    private fun lengthDelimited(field: Int): ByteArray? =
        fields[field].orEmpty().lastOrNull { it is ProtoValue.Bytes }
            ?.let { (it as ProtoValue.Bytes).value }

    companion object {
        fun parse(bytes: ByteArray): ProtoMessage {
            val input = Buffer().write(bytes)
            val fields = mutableMapOf<Int, MutableList<ProtoValue>>()
            while (input.size > 0L) {
                val tag = input.readVarint()
                val fieldNumberLong = tag ushr 3
                require(fieldNumberLong in 1..MAX_FIELD_NUMBER.toLong()) {
                    "Invalid Protocol Buffers tag"
                }
                val field = fieldNumberLong.toInt()
                val wireType = (tag and 7L).toInt()
                val value = when (wireType) {
                    WIRE_VARINT -> ProtoValue.Varint(input.readVarint())
                    WIRE_FIXED64 -> {
                        input.skip(8L)
                        null
                    }
                    WIRE_LENGTH_DELIMITED -> {
                        val length = input.readVarint()
                        require(length >= 0L && length <= input.size && length <= Int.MAX_VALUE) {
                            "Invalid Protocol Buffers field length"
                        }
                        ProtoValue.Bytes(input.readByteArray(length))
                    }
                    WIRE_START_GROUP -> {
                        input.skipGroup(field)
                        null
                    }
                    WIRE_END_GROUP -> throw IllegalArgumentException(
                        "Unexpected Protocol Buffers end-group tag",
                    )
                    WIRE_FIXED32 -> ProtoValue.Fixed32(Float.fromBits(input.readIntLe()))
                    else -> throw IllegalArgumentException("Invalid Protocol Buffers wire type")
                }
                if (value != null) fields.getOrPut(field) { mutableListOf() }.add(value)
            }
            return ProtoMessage(fields)
        }
    }
}

private sealed interface ProtoValue {
    data class Varint(val value: Long) : ProtoValue
    data class Bytes(val value: ByteArray) : ProtoValue
    data class Fixed32(val value: Float) : ProtoValue
}

private fun Buffer.readVarint(): Long {
    var value = 0L
    var shift = 0
    while (shift < 64) {
        val current = readByte().toInt() and 0xff
        if (shift == 63 && current > 1) {
            throw IllegalArgumentException("Malformed Protocol Buffers varint")
        }
        value = value or ((current and 0x7f).toLong() shl shift)
        if (current and 0x80 == 0) return value
        shift += 7
    }
    throw IllegalArgumentException("Malformed Protocol Buffers varint")
}

private fun Buffer.skipGroup(groupField: Int) {
    while (size > 0L) {
        val tag = readVarint()
        val fieldNumberLong = tag ushr 3
        require(fieldNumberLong in 1..MAX_FIELD_NUMBER.toLong()) {
            "Invalid Protocol Buffers tag"
        }
        val fieldNumber = fieldNumberLong.toInt()
        when ((tag and 7L).toInt()) {
            WIRE_VARINT -> readVarint()
            WIRE_FIXED64 -> skip(8L)
            WIRE_LENGTH_DELIMITED -> {
                val length = readVarint()
                require(length >= 0L && length <= size) {
                    "Invalid Protocol Buffers field length"
                }
                skip(length)
            }
            WIRE_START_GROUP -> skipGroup(fieldNumber)
            WIRE_END_GROUP -> {
                require(fieldNumber == groupField) { "Mismatched Protocol Buffers end group" }
                return
            }
            WIRE_FIXED32 -> skip(4L)
            else -> throw IllegalArgumentException("Invalid Protocol Buffers wire type")
        }
    }
    throw IllegalArgumentException("Unterminated Protocol Buffers group")
}

private const val WIRE_VARINT = 0
private const val WIRE_FIXED64 = 1
private const val WIRE_LENGTH_DELIMITED = 2
private const val WIRE_START_GROUP = 3
private const val WIRE_END_GROUP = 4
private const val WIRE_FIXED32 = 5
private const val MAX_FIELD_NUMBER = 0x1fffffff
