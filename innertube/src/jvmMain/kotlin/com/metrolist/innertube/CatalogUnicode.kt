package com.metrolist.innertube

import java.text.Normalizer

internal actual fun normalizeCatalogUnicode(value: String, compatibility: Boolean): String = Normalizer.normalize(
    value,
    if (compatibility) Normalizer.Form.NFKD else Normalizer.Form.NFD,
)
