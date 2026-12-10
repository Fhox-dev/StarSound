package com.metrolist.innertube.pages

import timber.log.Timber

internal actual fun logInnertubeDebug(message: String) {
    Timber.d(message)
}
