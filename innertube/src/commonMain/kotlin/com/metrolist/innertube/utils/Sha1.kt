package com.metrolist.innertube.utils

expect fun sha1(str: String): String

internal fun sha1PureKotlin(str: String): String {
    val input = str.encodeToByteArray()
    val paddedLength = ((input.size + 9 + 63) / 64) * 64
    val padded = ByteArray(paddedLength)
    input.copyInto(padded)
    padded[input.size] = 0x80.toByte()

    val bitLength = input.size.toLong() * 8
    for (index in 0 until Long.SIZE_BYTES) {
        padded[paddedLength - 1 - index] = (bitLength ushr (index * 8)).toByte()
    }

    var h0 = 0x67452301
    var h1 = 0xEFCDAB89.toInt()
    var h2 = 0x98BADCFE.toInt()
    var h3 = 0x10325476
    var h4 = 0xC3D2E1F0.toInt()
    val words = IntArray(80)

    for (blockStart in padded.indices step 64) {
        for (index in 0 until 16) {
            val offset = blockStart + index * 4
            words[index] =
                ((padded[offset].toInt() and 0xFF) shl 24) or
                    ((padded[offset + 1].toInt() and 0xFF) shl 16) or
                    ((padded[offset + 2].toInt() and 0xFF) shl 8) or
                    (padded[offset + 3].toInt() and 0xFF)
        }
        for (index in 16 until 80) {
            words[index] = rotateLeft(
                words[index - 3] xor words[index - 8] xor words[index - 14] xor words[index - 16],
                1,
            )
        }

        var a = h0
        var b = h1
        var c = h2
        var d = h3
        var e = h4

        for (index in 0 until 80) {
            val (function, constant) = when (index) {
                in 0..19 -> (b and c) or (b.inv() and d) to 0x5A827999
                in 20..39 -> (b xor c xor d) to 0x6ED9EBA1
                in 40..59 -> ((b and c) or (b and d) or (c and d)) to 0x8F1BBCDC.toInt()
                else -> (b xor c xor d) to 0xCA62C1D6.toInt()
            }
            val temp = rotateLeft(a, 5) + function + e + constant + words[index]
            e = d
            d = c
            c = rotateLeft(b, 30)
            b = a
            a = temp
        }

        h0 += a
        h1 += b
        h2 += c
        h3 += d
        h4 += e
    }

    return listOf(h0, h1, h2, h3, h4).joinToString("") { word ->
        buildString(8) {
            for (shift in 7 downTo 0) {
                append(HEX[(word ushr (shift * 4)) and 0x0F])
            }
        }
    }
}

private fun rotateLeft(value: Int, bitCount: Int): Int =
    (value shl bitCount) or (value ushr (Int.SIZE_BITS - bitCount))

private const val HEX = "0123456789abcdef"
