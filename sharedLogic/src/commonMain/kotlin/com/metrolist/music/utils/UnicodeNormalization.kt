package com.metrolist.music.utils

/** Platform normalization primitive; common policies choose canonical or compatibility form. */
internal expect fun decomposeUnicode(value: String, compatibility: Boolean): String
