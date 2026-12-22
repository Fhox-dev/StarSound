@file:Suppress("CAST_NEVER_SUCCEEDS")

package com.metrolist.innertube

import kotlinx.cinterop.BetaInteropApi
import platform.Foundation.NSString
import platform.Foundation.decomposedStringWithCanonicalMapping
import platform.Foundation.decomposedStringWithCompatibilityMapping

@OptIn(BetaInteropApi::class)
internal actual fun normalizeCatalogUnicode(value: String, compatibility: Boolean): String {
    val foundationString = value as NSString
    return if (compatibility) {
        foundationString.decomposedStringWithCompatibilityMapping
    } else {
        foundationString.decomposedStringWithCanonicalMapping
    }
}
