package com.metrolist.music.utils.spotify

/** Localized Spotify export headers accepted by the platform-specific file reader. */
object SpotifyExportColumns {
    val titles = setOf(
        "اسم الأغنية",
        "Track-Name",
        "Όνομα κομματιού",
        "Track Name",
        "Nombre de la canción",
        "Nom du titre",
        "Nome della traccia",
        "トラック名",
        "Nummernaam",
        "Nome da faixa",
        "Låtens namn",
        "Parça Adı",
    ).map { it.lowercase() }.toSet()

    val artists = setOf(
        "أسماء الفنانين",
        "Künstlername(n)",
        "Όνομα/τα καλλιτέχνη",
        "Artist Name(s)",
        "Nombre(s) del artista",
        "Nom(s) de l'artiste",
        "Nome dell'artista",
        "アーティスト名",
        "Naam van artiest",
        "Nome(s) do artista",
        "Artistens namn",
        "Sanatçı Adı",
    ).map { it.lowercase() }.toSet()

    val durations = setOf(
        "مدة الأغنية (بالمللي ثانية)",
        "Track-Dauer (ms)",
        "Διάρκεια κομματιού (ms)",
        "Track Duration (ms)",
        "Duración de la canción (ms)",
        "Durée du titre (ms)",
        "Durata della traccia (ms)",
        "トラックの長さ（ミリ秒）",
        "Nummerduur (ms)",
        "Duração da faixa (ms)",
        "Låtlängd (ms)",
        "Parça Süresi (ms)",
        "Duration (ms)",
    ).map { it.lowercase() }.toSet()

    val uris = setOf(
        "رابط الأغنية (URI)",
        "Track-URI",
        "URI κομματιού",
        "Track URI",
        "URI de la canción",
        "URI du titre",
        "URI della traccia",
        "トラックURI",
        "Nummer URI",
        "URI da faixa",
        "Låtens URI",
        "Parça URI",
    ).map { it.lowercase() }.toSet()

    val albumArtworkUrls = setOf(
        "album image url",
        "album artwork url",
        "url immagine album",
        "url immagine dell'album",
        "url de imagen del álbum",
        "url de la imagen del álbum",
        "url de l'image de l'album",
        "album-bild-url",
        "albumafbeeldings-url",
    ).map { it.lowercase() }.toSet()
}
