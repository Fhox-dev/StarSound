package com.metrolist.music.data.remote

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class GenreArtworkRepository @Inject constructor() {
    private val delegate = SharedGenreArtworkRepository()

    suspend fun appleCandidates(genre: String): List<GenreArtworkCandidate> = delegate.appleCandidates(genre)

    suspend fun deezerCandidates(genre: String): List<GenreArtworkCandidate> = delegate.deezerCandidates(genre)

    suspend fun matchesGenre(genre: String, candidate: GenreArtworkCandidate): Boolean =
        delegate.matchesGenre(genre, candidate)
}
