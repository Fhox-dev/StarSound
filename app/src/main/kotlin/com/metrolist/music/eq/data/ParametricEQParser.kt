package com.metrolist.music.eq.data

import java.io.File
import timber.log.Timber

/** Android file/logging facade for the shared ParametricEQ text parser. */
object ParametricEQParser {
    fun parseFile(file: File): ParametricEQ {
        if (!file.exists()) throw IllegalArgumentException("File does not exist: ${file.absolutePath}")
        return parseText(file.readText())
    }

    fun parseFile(filePath: String): ParametricEQ = parseFile(File(filePath))

    fun parseText(content: String): ParametricEQ =
        ParametricEQText.parseText(content) { Timber.w(it, "Failed to parse EQ filter line") }

    fun toString(eq: ParametricEQ): String = ParametricEQText.toString(eq)

    fun toFileFormat(eq: ParametricEQ): String =
        ParametricEQText.toFileFormat(eq) { String.format("%.2f", it) }

    fun validate(eq: ParametricEQ): List<String> = ParametricEQText.validate(eq)
}
