# Playlist ufficiali StarSound

Guida su richiesta. Consultala quando l’utente chiede di creare o aggiornare una playlist ufficiale StarSound seguendo un modello esistente.

## Riutilizzare «Welcome to»

1. **Identità.** Parti da [welcome_pop.json](../../../../../../../assets/welcome/welcome_pop.json). Per aggiornare una scaletta mantieni il suo ID. Per un nuovo genere aggiungilo a `SearchGenrePersonalization.featured` in [SearchGenrePersonalization.kt](../../../../../../../../../../sharedLogic/src/commonMain/kotlin/com/metrolist/music/ui/screens/search/SearchGenrePersonalization.kt) e associa l’artista principale in `genreArtistIds` di [SearchGenreCardsRepository.kt](../../../data/remote/SearchGenreCardsRepository.kt). [WelcomeGenre.kt](../../../../../../../../../../sharedLogic/src/commonMain/kotlin/com/metrolist/music/discovery/WelcomeGenre.kt) ricava titolo e ID dal nome. Salva il JSON UTF-8 in `app/src/main/assets/welcome/<id>.json`. Esempi validi sono `welcome_rnb.json` e `welcome_k-pop.json`.
2. **Brani.** Segui lo schema di [WelcomePlaylist.kt](../../../discovery/WelcomePlaylist.kt). Inserisci in `tracks` 25 oggetti `SongItem` distinti nell’ordine richiesto. Cerca su YouTube Music, confronta titolo, artisti, album, durata e versione. Conserva ID, crediti, miniatura, tipo di contenuto e indicatore esplicito. Verifica gli ID nella coda e controlla separatamente la riproducibilità. Segnala eventuali versioni alternative o verifiche incomplete.
3. **Grafica.** In `portrait` usa il ritratto dell’artista della scheda Search. In `guests` inserisci quattro URL di ritratti distinti di artisti della scaletta. [WelcomeArtwork.kt](../../component/WelcomeArtwork.kt) aggiunge le prime quattro miniature diverse dei brani con album e ricava la sfumatura dal ritratto centrale. Lascia logo e icona ai componenti [PlaylistArtwork](../../component/PlaylistArtwork.kt) e [PlaylistArtworkBadge](../../component/PlaylistArtworkBadge.kt).
4. **Testo e comandi.** In `description` usa `*titolo*` per il corsivo e `\n` per andare a capo. [ArtistMixScreen.kt](ArtistMixScreen.kt) contiene `WelcomePlaylistScreen` e `OfficialPlaylistContent`, condiviso con Radio e Il meglio di. Mantieni crediti StarSound, salvataggio, download, ricerca interna e coda. Lo spazio `notice` usa `PlaylistEditorialDescription` per le descrizioni e `PlaylistNotice` per l’avviso Charts, entrambi in [PlaylistNotice.kt](PlaylistNotice.kt).
5. **Search.** [OnlineSearchResult.kt](../search/OnlineSearchResult.kt) usa `welcomeFirst` per il primo posto in Top Result, nel filtro Playlist e nella sezione Featured playlists. La corrispondenza è esatta, ignorando maiuscole e spazi esterni. «Pop Smoke» non deve attivare «Pop». Mantieni `GeneratedPlaylist.WELCOME` e `AppRoutes.localPlaylist(id)` anche per le riaperture da cronologia e libreria.

## Altre serie ufficiali

Per una serie diversa da Welcome riusa i componenti condivisi con una propria identità, origine dei brani e regola di accesso. Mantieni i 28 generi di Search se la richiesta riguarda un’altra sezione. Per classifiche e aggiornamenti periodici consulta anche [DailyChartScreen.kt](DailyChartScreen.kt).

## Verifica

Esegui `./gradlew compileDebugKotlin --no-daemon` dopo modifiche al codice e controlla [WelcomePlaylistTest.kt](../../../../../../../../test/kotlin/com/metrolist/music/discovery/WelcomePlaylistTest.kt). Aggiorna il conteggio atteso se cambia il numero di generi. Su dispositivo verifica apertura da Search, marchio e icona, descrizione, play, shuffle, salvataggio, riapertura e rimozione dalla libreria.
