package com.metrolist.music.db

import java.text.Collator
import java.util.Locale

internal actual fun platformLocalePrimaryComparator(): Comparator<String> {
    val collator = Collator.getInstance(Locale.getDefault()).apply {
        strength = Collator.PRIMARY
    }
    return Comparator { first, second -> collator.compare(first, second) }
}
