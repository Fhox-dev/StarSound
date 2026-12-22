/*
 * Adapted from Melo (aarush-io/melo, commit 8bc9c96), licensed under GPL-3.0.
 */
package com.metrolist.music.utils.spotify.account

import okio.Buffer

/**
 * Small cross-platform Protocol Buffers reader and writer used by Spotify's
 * Login5, ClientToken, collection, playlist, and metadata endpoints.
 */
class Proto(bytes: ByteArray) {
    private val data = mutableMapOf<Int, MutableList<ByteArray>>()
    private val numbers = mutableMapOf<Int, Int>()
    private val longs = mutableMapOf<Int, Long>()
    private val fixed32 = mutableMapOf<Int, Int>()

    init {
        val input = Buffer().write(bytes)
        while (input.size > 0L) {
            val tag = input.readProtoVarint()
            val field = (tag ushr 3).toInt()
            require(field in 1..MAX_PROTO_FIELD_NUMBER) { "Invalid Protocol Buffers tag." }
            when ((tag and 7L).toInt()) {
                WIRE_VARINT -> input.readProtoVarint().let {
                    longs[field] = it
                    numbers[field] = it.toInt()
                }
                WIRE_FIXED64 -> input.skip(8L)
                WIRE_LENGTH_DELIMITED -> {
                    val length = input.readProtoVarint()
                    require(length >= 0L && length <= input.size && length <= Int.MAX_VALUE) {
                        "Invalid Protocol Buffers field length."
                    }
                    data.getOrPut(field) { mutableListOf() }.add(input.readByteArray(length))
                }
                WIRE_START_GROUP -> input.skipProtoGroup(field)
                WIRE_END_GROUP -> throw IllegalArgumentException(
                    "Unexpected Protocol Buffers end-group tag.",
                )
                WIRE_FIXED32 -> fixed32[field] = input.readIntLe()
                else -> throw IllegalArgumentException("Invalid Protocol Buffers wire type.")
            }
        }
    }

    fun bytes(field: Int): ByteArray? = data[field]?.lastOrNull()
    fun text(field: Int): String? = bytes(field)?.decodeToString()
    fun texts(field: Int): List<String> = data[field].orEmpty().map { it.decodeToString() }
    fun number(field: Int): Int? = numbers[field]
    fun long(field: Int): Long? = longs[field]
    fun float(field: Int): Float? = fixed32[field]?.let { Float.fromBits(it) }
    fun message(field: Int): Proto? = bytes(field)?.let(::Proto)
    fun messages(field: Int): List<Proto> = data[field].orEmpty().map(::Proto)
}

/**
 * Build a protobuf byte sequence with the same field-writing calls used by
 * CodedOutputStream, without depending on its JVM-only implementation.
 */
fun proto(write: SpotifyProtoWriter.() -> Unit): ByteArray =
    SpotifyProtoWriter().apply(write).toByteArray()

class SpotifyProtoWriter {
    private val output = Buffer()

    fun writeString(field: Int, value: String) = writeByteArray(field, value.encodeToByteArray())

    fun writeByteArray(field: Int, value: ByteArray) {
        tag(field, WIRE_LENGTH_DELIMITED)
        writeVarint(value.size.toLong())
        output.write(value)
    }

    fun writeInt32(field: Int, value: Int) = writeVarintField(field, value.toLong())

    fun writeUInt32(field: Int, value: Int) =
        writeVarintField(field, value.toLong() and UINT32_MASK)

    fun writeInt64(field: Int, value: Long) = writeVarintField(field, value)

    fun writeEnum(field: Int, value: Int) = writeVarintField(field, value.toLong())

    fun writeBool(field: Int, value: Boolean) = writeVarintField(field, if (value) 1L else 0L)

    fun toByteArray(): ByteArray = output.readByteArray()

    private fun writeVarintField(field: Int, value: Long) {
        tag(field, WIRE_VARINT)
        writeVarint(value)
    }

    private fun tag(field: Int, wireType: Int) {
        require(field in 1..MAX_PROTO_FIELD_NUMBER) { "Invalid Protocol Buffers field number." }
        writeVarint((field.toLong() shl 3) or wireType.toLong())
    }

    private fun writeVarint(value: Long) {
        var remaining = value
        while (remaining and -128L != 0L) {
            output.writeByte(((remaining and 0x7f) or 0x80).toInt())
            remaining = remaining ushr 7
        }
        output.writeByte(remaining.toInt())
    }
}

private fun Buffer.readProtoVarint(): Long {
    var value = 0L
    var shift = 0
    while (shift < 64) {
        val current = readByte().toInt() and 0xff
        if (shift == 63 && current > 1) {
            throw IllegalArgumentException("Malformed Protocol Buffers varint.")
        }
        value = value or ((current and 0x7f).toLong() shl shift)
        if (current and 0x80 == 0) return value
        shift += 7
    }
    throw IllegalArgumentException("Malformed Protocol Buffers varint.")
}

private fun Buffer.skipProtoGroup(groupField: Int) {
    while (size > 0L) {
        val tag = readProtoVarint()
        val field = (tag ushr 3).toInt()
        require(field in 1..MAX_PROTO_FIELD_NUMBER) { "Invalid Protocol Buffers tag." }
        when ((tag and 7L).toInt()) {
            WIRE_VARINT -> readProtoVarint()
            WIRE_FIXED64 -> skip(8L)
            WIRE_LENGTH_DELIMITED -> {
                val length = readProtoVarint()
                require(length >= 0L && length <= size) {
                    "Invalid Protocol Buffers field length."
                }
                skip(length)
            }
            WIRE_START_GROUP -> skipProtoGroup(field)
            WIRE_END_GROUP -> {
                require(field == groupField) { "Mismatched Protocol Buffers end group." }
                return
            }
            WIRE_FIXED32 -> skip(4L)
            else -> throw IllegalArgumentException("Invalid Protocol Buffers wire type.")
        }
    }
    throw IllegalArgumentException("Unterminated Protocol Buffers group.")
}

private const val WIRE_VARINT = 0
private const val WIRE_FIXED64 = 1
private const val WIRE_LENGTH_DELIMITED = 2
private const val WIRE_START_GROUP = 3
private const val WIRE_END_GROUP = 4
private const val WIRE_FIXED32 = 5
private const val MAX_PROTO_FIELD_NUMBER = 0x1fffffff
private const val UINT32_MASK = 0xffffffffL
