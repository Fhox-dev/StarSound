package com.metrolist.music.utils

import java.text.Normalizer

internal actual fun decomposeUnicode(value: String, compatibility: Boolean): String = Normalizer.normalize(
    value,
    if (compatibility) Normalizer.Form.NFKD else Normalizer.Form.NFD,
)
