package com.metrolist.music.listentogether

import okio.Buffer

/** Protobuf-compatible envelope framing shared by every Listen Together platform. */
data class ListenTogetherEnvelope(
    val type: String,
    val payload: ByteArray,
    val compressed: Boolean,
)

object ListenTogetherEnvelopeCodec {
    fun encode(type: String, payload: ByteArray, compressed: Boolean): ByteArray {
        val output = Buffer()
        if (type.isNotEmpty()) {
            output.writeVarint(((1 shl 3) or WIRE_LENGTH_DELIMITED).toLong())
            val encodedType = type.encodeToByteArray()
            output.writeVarint(encodedType.size.toLong())
            output.write(encodedType)
        }
        if (payload.isNotEmpty()) {
            output.writeVarint(((2 shl 3) or WIRE_LENGTH_DELIMITED).toLong())
            output.writeVarint(payload.size.toLong())
            output.write(payload)
        }
        if (compressed) {
            output.writeVarint(((3 shl 3) or WIRE_VARINT).toLong())
            output.writeByte(1)
        }
        return output.readByteArray()
    }

    fun decode(bytes: ByteArray): ListenTogetherEnvelope {
        val input = Buffer().write(bytes)
        var type = ""
        var payload = byteArrayOf()
        var compressed = false
        while (input.size > 0) {
            val tag = input.readVarint()
            val fieldNumber = (tag ushr 3).toInt()
            val wireType = (tag and 7L).toInt()
            require(fieldNumber > 0) { "Invalid Protocol Buffers tag" }
            when (fieldNumber) {
                1 -> {
                    require(wireType == WIRE_LENGTH_DELIMITED) { "Invalid envelope type field" }
                    type = input.readLengthDelimited().decodeToString()
                }
                2 -> {
                    require(wireType == WIRE_LENGTH_DELIMITED) { "Invalid envelope payload field" }
                    payload = input.readLengthDelimited()
                }
                3 -> {
                    require(wireType == WIRE_VARINT) { "Invalid envelope compression field" }
                    compressed = input.readVarint() != 0L
                }
                else -> input.skipField(wireType)
            }
        }
        return ListenTogetherEnvelope(type, payload, compressed)
    }

    private fun Buffer.readLengthDelimited(): ByteArray {
        val length = readVarint()
        require(length >= 0 && length <= size && length <= Int.MAX_VALUE) { "Invalid Protocol Buffers field length" }
        return readByteArray(length)
    }

    private fun Buffer.readVarint(): Long {
        var value = 0L
        var shift = 0
        while (shift < 64) {
            val current = readByte().toInt() and 0xff
            if (shift == 63 && current > 1) throw IllegalArgumentException("Malformed Protocol Buffers varint")
            value = value or ((current and 0x7f).toLong() shl shift)
            if (current and 0x80 == 0) return value
            shift += 7
        }
        throw IllegalArgumentException("Malformed Protocol Buffers varint")
    }

    private fun Buffer.skipField(wireType: Int) {
        when (wireType) {
            WIRE_VARINT -> readVarint()
            WIRE_FIXED64 -> skip(8)
            WIRE_LENGTH_DELIMITED -> {
                val length = readVarint()
                require(length >= 0 && length <= size) { "Invalid Protocol Buffers field length" }
                skip(length)
            }
            WIRE_FIXED32 -> skip(4)
            else -> throw IllegalArgumentException("Unsupported Protocol Buffers wire type: $wireType")
        }
    }

    private fun Buffer.writeVarint(value: Long) {
        var remaining = value
        while (remaining and -128L != 0L) {
            writeByte(((remaining and 0x7f) or 0x80).toInt())
            remaining = remaining ushr 7
        }
        writeByte(remaining.toInt())
    }

    private const val WIRE_VARINT = 0
    private const val WIRE_FIXED64 = 1
    private const val WIRE_LENGTH_DELIMITED = 2
    private const val WIRE_FIXED32 = 5
}
