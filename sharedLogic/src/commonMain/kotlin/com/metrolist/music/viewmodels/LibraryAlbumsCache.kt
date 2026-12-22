package com.metrolist.music.viewmodels

import com.metrolist.music.models.DischiPerTeItem

/** Process-level album recommendation cache shared by the library adapters. */
object LibraryAlbumsCache {
    var recommendedAlbums: List<DischiPerTeItem>? = null

    fun clear() {
        recommendedAlbums = null
    }
}
