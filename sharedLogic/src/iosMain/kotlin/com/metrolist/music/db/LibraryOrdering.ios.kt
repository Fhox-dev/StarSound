package com.metrolist.music.db

internal actual fun platformLocalePrimaryComparator(): Comparator<String> =
    Comparator { first, second ->
        first.lowercase().compareTo(second.lowercase())
    }
