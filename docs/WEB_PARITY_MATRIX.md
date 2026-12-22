# Inventario iniziale per la parità Web - Iride StarSound

**Data:** 19 dicembre 2026<br>
**Roadmap:** ROADMAP_PARITA_WEB_KMP.md<br>
**Stato:** checkpoint 40% completato; inventario sorgenti iniziale, verifica dei singoli comportamenti ancora da completare.

## Baseline verificata

- L’app Android contiene 614 file Kotlin in app/src/main/kotlin; il sottoalbero UI Android contiene 351 file Kotlin tra schermate, componenti, menu, player, utility e tema.
- Il catalogo iniziale delle schermate comprende 122 file Kotlin sotto ui/screens. La tabella sotto li registra tutti; ogni schermata va poi scomposta in azioni e stati.
- sharedUi contiene 164 file Kotlin in commonMain, inclusi temi, animazioni, componenti e alcuni contenuti condivisi; il target wasmJs è attivo e compila.
- sharedLogic contiene 284 file Kotlin in commonMain; il target wasmJs e i primi adattatori browser sono attivi.
- webApp contiene 1 file commonMain e 1 wasmJsMain per il punto d'ingresso. Usa `SharedLibraryApp` e Room da sharedLogic; la libreria completa di schermate Android non è ancora portata.
- sharedUiCore è un solo file comune di supporto. Non rappresenta l’interfaccia completa dell’app.
- Versione app letta: 0.1.0-alpha37. Branch locale: migration/kmp-compose-multiplatform. Backup integrale: C:\Archivio\StarSound-20261219-web-parity-start.

## Stati

- **Audit da fare:** comportamento e stati utente non ancora confrontati con Android.
- **File omonimo:** esiste un file con lo stesso nome nel commonMain di sharedUi; serve verificare se è lo stesso componente o solo una coincidenza di nome.
- Il nome di un file o la build non dimostrano che una funzione sia già condivisa o funzioni su Web. Il checkpoint del 20% ha prodotto la distribuzione Wasm e compilato i moduli Android e condivisi, ma non ha collegato l’app Android completa alla Web UI.

## Fondamenta KMP di tema e navigazione — fase 30–40 completata

- `sharedLogic/.../navigation/AppRoutes.kt` ora contiene il contratto comune delle destinazioni, le route principali, la selezione del tab proprietario, la classificazione delle pagine musicali e i builder con codifica URI condivisa.
- `app/.../NavigationBuilder.kt`, `Screens.kt`, `MainActivity.kt` e i collegamenti interni di schermate, player, menu e code usano il contratto comune; il grafo Android mantiene i composable originali.
- `AppNavigation.kt` delega la selezione del tab alla policy in `sharedLogic`, così Android e il futuro host Web possono usare la stessa regola.
- Il tema Compose condiviso è in `sharedUi`; il browser comunica la preferenza di movimento ridotto alla UI comune.
- Queste fondamenta non portano ancora le schermate Android nel target Web. `webApp` continua a mostrare `SharedLibraryApp`; Home, ricerca, impostazioni, pagine di catalogo, player e integrazioni Web sono ancora da collegare.
- Al checkpoint del 40%, build Wasm/distribuzione Web e compilazione Android sono riuscite; `sharedLogic:jvmTest` 395/395 e `sharedUi:jvmTest` 251/251 sono passati.
- Le prime compilazioni hanno trovato chiamate con identificativi facoltativi non gestiti e un tipo `YearMonth`; le chiamate sono state rese sicure sui valori assenti e l’intero checkpoint è stato ripetuto con successo.
- La build segnala bundle JS/Wasm più grandi delle soglie consigliate da Webpack. È un tema di prestazioni da rivalutare una volta collegata l’app reale.
- Queste fondamenta non portano ancora le schermate Android nel target Web. `webApp` continua a mostrare `SharedLibraryApp`; Home, ricerca, impostazioni, pagine di catalogo, player e integrazioni Web sono ancora da collegare.

## Root e schermate principali — fase 40–50 in corso

- `sharedUi` include ora la dipendenza Navigation Compose Multiplatform e `IrideMainNavigationHost`, un root comune per Home, Libreria, Account e Ricerca che accetta i composable originali, destinazioni aggiuntive e le transizioni della piattaforma.
- Android usa ora questo root per le sue quattro destinazioni principali; i composable originali e le transizioni esistenti sono passati al root comune, mentre `NavigationBuilder` aggiunge le altre pagine Android.
- La classificazione delle route delle impostazioni in Android delega ora alla stessa regola comune in `AppRoutes`.
- Il root non è ancora collegato all’host Web: le schermate Android attuali dipendono da ViewModel Hilt, servizi, risorse e API di sistema Android. Queste dipendenze vanno sostituite con provider/adattatori di piattaforma preservando i composable e i flussi originali.
- Ricerca condivide ora stato/rendering del gesto Back, formula di blur, overscan, movimento e regola di navigazione per le transizioni d’arte; la correzione delle coordinate ha actual Android/Web e il gesto predittivo nativo resta nell’adapter Android. `AccountContentType` è stato spostato nel modulo UI comune.
- L’integrazione dell’host comune è una modifica del blocco 40–50 e non è ancora stata compilata; verrà verificata al checkpoint del 50% insieme ai flussi portati in quel blocco.
- Portare prima Home, Ricerca, Libreria e Account/Impostazioni con i relativi stati, azioni, animazioni e componenti già presenti.
- Il blocco non si considera completo finché i flussi principali reali funzionano nell’host Web e il checkpoint di build e test non passa.

## Inventario di ui/screens

La navigazione principale è definita in Screens.kt; le destinazioni e le schermate secondarie sono collegate in NavigationBuilder.kt. Le categorie sono raggruppate per cartella sorgente. Ogni riga richiede controllo di UI, animazioni, dati, azioni, errori e corrispondenza Web.

### artist

| File Android | Presenza con stesso nome in sharedUi commonMain | Stato Web |
| --- | --- | --- |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistAlbumsScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistDiscographyScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistGameAudioService.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistGameScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistItemsScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistSongsScreen.kt | Non rilevato | Da auditare |

### equalizer

| File Android | Presenza con stesso nome in sharedUi commonMain | Stato Web |
| --- | --- | --- |
| app/src/main/kotlin/com/metrolist/music/ui/screens/equalizer/EqCurve.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/equalizer/EqEditorScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/equalizer/EqEditorViewModel.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/equalizer/EqualizerResponseCurve.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/equalizer/VerticalGainSlider.kt | Non rilevato | Da auditare |

### library

| File Android | Presenza con stesso nome in sharedUi commonMain | Stato Web |
| --- | --- | --- |
| app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryPodcastsScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt | Non rilevato | Da auditare |

### playlist

| File Android | Presenza con stesso nome in sharedUi commonMain | Stato Web |
| --- | --- | --- |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/AutoPlaylistScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/DailyChartScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/DailyChartsWorldScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/LocalPlaylistScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/NewReleaseCharts.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/OnlinePlaylistScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/PlaylistCoverPickerActivity.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/TopPlaylistScreen.kt | Non rilevato | Da auditare |

### podcast

| File Android | Presenza con stesso nome in sharedUi commonMain | Stato Web |
| --- | --- | --- |
| app/src/main/kotlin/com/metrolist/music/ui/screens/podcast/OnlinePodcastScreen.kt | Non rilevato | Da auditare |

### Principali

| File Android | Presenza con stesso nome in sharedUi commonMain | Stato Web |
| --- | --- | --- |
| app/src/main/kotlin/com/metrolist/music/ui/screens/AccountScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/AlbumScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/BrowseScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/ButtonNavigationConfirmation.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/CrashActivity.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/DeviceExperienceGate.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/DevicePerformancePage.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/ExploreScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/GenresScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/GestureWelcomePeek.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/HeroCarouselSection.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/HistoryScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/HomePageTitle.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/HomeScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/HomeScrollPerformance.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/IrideMonthlyDrop.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/IrideScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/ListenTogetherScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/LoginScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/MoodAndGenresScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/MusicImportScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/NavigationBuilder.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/NavigationMotionIllustration.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/NewReleasesScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingAccountPage.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingArtistPage.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingLaunchReveal.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingWelcomeAudio.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingWelcomePage.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/PlaylistImportComponents.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/ReverieScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/Screens.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/SpotifyImportScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/StatsComponents.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/StatsScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/VideoPlayerScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/YouTubeBrowseScreen.kt | Non rilevato | Da auditare |

### recognition

| File Android | Presenza con stesso nome in sharedUi commonMain | Stato Web |
| --- | --- | --- |
| app/src/main/kotlin/com/metrolist/music/ui/screens/recognition/RecognitionHistoryScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/recognition/RecognitionScreen.kt | Non rilevato | Da auditare |

### search

| File Android | Presenza con stesso nome in sharedUi commonMain | Stato Web |
| --- | --- | --- |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/LocalSearchScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/OnlineSearchResult.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/OnlineSearchScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/RockModuleScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchArtistBackdrop.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchBackPull.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchGenreDataStoreKeys.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchGenreGrid.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchRecallPanel.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchScene.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchTextFieldAndroid.kt | Non rilevato | Da auditare |

### settings

| File Android | Presenza con stesso nome in sharedUi commonMain | Stato Web |
| --- | --- | --- |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/AboutScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/AiIntegrationControls.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/AiSettings.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/AlarmSettings.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/AndroidAutoSettings.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/BackupAndRestore.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/ContentSettings.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/DesignTestScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/DiscordLoginScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/InterfaceSettings.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/LauncherIconSettings.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/MyAccountScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/NotesScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/PlayerSettings.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/PrivacySettings.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/ProfilePhotoCropper.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/ProfilePhotoScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/RomanizationSettings.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/SettingsMosaic.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/SettingsNavigationPanel.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/SettingsScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/SprayTextView.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/StorageSettings.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/UpdaterSettings.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/VisualPerformanceSettings.kt | Non rilevato | Da auditare |

### settings/integrations

| File Android | Presenza con stesso nome in sharedUi commonMain | Stato Web |
| --- | --- | --- |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/integrations/DiscordSettings.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/integrations/IntegrationScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/integrations/LastFMSettings.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/integrations/ListenTogetherSettings.kt | Non rilevato | Da auditare |

### wrapped

| File Android | Presenza con stesso nome in sharedUi commonMain | Stato Web |
| --- | --- | --- |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/WrappedAudioService.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/WrappedData.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/WrappedEntryPoint.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/WrappedManager.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/WrappedScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/WrappedViewModel.kt | Non rilevato | Da auditare |

### wrapped/pages

| File Android | Presenza con stesso nome in sharedUi commonMain | Stato Web |
| --- | --- | --- |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/AlbumPages.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/ConclusionPage.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/PlaylistPage.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedIntro.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedMinutesScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedMinutesTease.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedTop5ArtistsScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedTop5SongsScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedTopArtistScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedTopSongScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedTotalArtistsScreen.kt | Non rilevato | Da auditare |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedTotalSongsScreen.kt | Non rilevato | Da auditare |

## Funzioni trasversali da mappare

| Famiglia | Elementi da verificare uno per uno | Stato |
| --- | --- | --- |
| Navigazione e animazione | Tab principali, gesture, transizioni, blur, gradienti, motion, stato salvato, back e resize | Da auditare |
| Catalogo e libreria | Home, suggerimenti, ricerca, brani, album, artisti, playlist locali e online, podcast, cronologia, preferiti, raccolte e filtri | Da auditare |
| Playlist | Automatiche, create da Iride, YouTube personali, importate e scoperte; proprietà, identità, ordine e operazioni | Da auditare |
| Riproduzione | Avvio, pausa, seek, volume, coda, avanti/indietro, shuffle, repeat, notifiche, background e ripristino sessione | Da auditare |
| Audio e contenuti | Testi sincronizzati, karaoke, video, equalizzatore, riconoscimento brani, statistiche e Wrapped/Reverie | Da auditare |
| Account e servizi | Login, profilo, import Spotify/Apple Music, Discord, Last.fm, preferenze, integrazioni, backup e ripristino | Da auditare |
| Archiviazione e offline | Database, migrazioni, file locali, download, cache, permessi, resilienza e dati tra riavvii | Da auditare |
| Rete e protocolli | InnerTube, LRCLIB, Last.fm, Kugou, Kizzy, BetterLyrics, ShazamKit, Paxsenix, SimpMusic, MetroProto; CORS, errori e autenticazione | Da auditare |
| Sistema e accessibilità | Notifiche, condivisione, casting, Android Auto, tema, lingue, font, contrasto, reduced motion, telefono/tablet/desktop | Da auditare |

## Limite di questo primo inventario

La tabella copre i file sorgente delle schermate, non ancora ogni pulsante o ramo di codice. Il gate 10-20% deve trasformare ogni area in righe verificabili per singola funzione, collegando route, componenti, repository, protocollo, storage e adattatore Web. Nessuna riga si considera completata solo perché il suo file è già nel progetto KMP.

## Perimetro dell’intero codice Android

La cartella `app/src/main/kotlin` contiene 614 file Kotlin, non soltanto le schermate. Il conteggio per area impedisce che componenti o funzioni dietro le schermate restino fuori dalla migrazione.

| Area sorgente | File Kotlin | Copertura nella matrice |
| --- | ---: | --- |
| Radice app | 7 | Entry point e collegamenti principali |
| AI e API | 8 | Servizi, parametri, modelli e gestione risposte |
| Costanti e modelli | 11 | Preferenze, tipi e formati dati |
| Data e database | 18 | Repository dati, schema e accesso alla libreria |
| Dependency injection | 5 | Costruzione e ciclo di vita dei servizi |
| Scoperta | 13 | Feed, classifiche, raccomandazioni e pianificazioni |
| Equalizzatore | 6 | Profili e funzioni EQ |
| Estensioni e utilità | 63 | Helpers: ancora da collegare alle azioni e ai dati che supportano |
| Ascolto insieme | 3 | Client/sessione e integrazione |
| Testi | 15 | Provider, parsing, sincronizzazione e strumenti lingua |
| Playback | 50 | Media3, servizio, queue, download, sorgenti e stato player |
| Riconoscimento audio | 4 | Servizi ed entry point; la tile è conteggiata insieme ai widget |
| Repository | 9 | Dati e fonti classifiche/contenuti |
| UI | 351 | 122 schermate, 173 componenti, 23 menu, 20 player, 11 utilità UI e 2 temi |
| ViewModel | 45 | Stato e callback da collegare a schermate e repository |
| Widget e Quick Settings | 6 | Widget, tile e azioni rapide |
| Totale | **614** | Conteggio dei sorgenti Kotlin sotto `app/src/main/kotlin` |

La tabella usa le cartelle di primo livello e non somma le sottocartelle UI. Prima del 20% i 614 file devono essere assegnati a una famiglia funzionale oppure marcati come supporto, con origine Android e destinazione condivisa/adattatore.

## Moduli Gradle da verificare

| Modulo | Ruolo iniziale | Stato per il Web |
| --- | --- | --- |
| :app | App Android, schermate, player e servizi nativi | Da preservare; è la fonte per la parità |
| :sharedLogic | Modelli, repository e logica comune | Target Wasm e actual browser compilati; database usa lo schema condiviso |
| :sharedUi | Tema, componenti e parti di schermate condivise | Target Wasm compilato; font Inter e primitive di tempo/matematica configurati |
| :sharedUiCore | Fondazioni UI condivise | Un file comune; non rappresenta l’intera interfaccia |
| :webApp | Host Kotlin/Wasm e contenitore PWA | Usa ora la UI di libreria già condivisa tra Desktop/iOS; mancano le altre schermate Android |
| :desktopApp | Entry point desktop JVM | Da usare come riferimento solo per codice già comune |
| :innertube | Client e modelli YouTube Music | Il bundle Web lo include; audit dei flussi ancora aperto |
| :kugou, :lrclib, :kizzy, :lastfm | Servizi e integrazioni musicali | Compatibilità browser, CORS e credenziali da verificare |
| :betterlyrics, :shazamkit, :paxsenix | Testi, riconoscimento e servizi aggiuntivi | API e sostituti browser da verificare |
| :sqliteWasmWorker | Worker SQLite per il browser | Collegato al driver Room condiviso; compilazione KSP e target Wasm riuscita, persistenza reale da verificare su browser |

## Destinazioni definite in Screens.kt

Le quattro schede principali sono Home, Libreria, Account e Ricerca. Ascolto Insieme e Importazione Spotify sono destinazioni secondarie, non schede principali.

| Destinazione | Route | Ruolo | Audit Web |
| --- | --- | --- | --- |
| Home | home | Scheda principale | Da fare |
| Libreria | library | Scheda principale | Da fare |
| Account | settings | Scheda principale | Da fare |
| Ricerca | search_input | Scheda principale | Da fare |
| Ascolto Insieme | listen_together | Secondaria / top bar | Da fare |
| Importazione Spotify | spotify_import | Secondaria | Da fare |

Il grafo completo comprende inoltre pagine di album, artista e discografia; classifiche e nuove uscite; playlist locali, online, automatiche e cache; podcast; ricerca e navigazione YouTube; onboarding, accesso, importazione, cronologia, riconoscimento, player, testi, equalizzatore, statistiche, Wrapped/Reverie e impostazioni. Le route sono definite in NavigationBuilder.kt e vanno enumerate insieme ai controlli e ai rispettivi stati.

## Mappa delle route rilevate nel grafo Android

Le route seguenti sono estratte da NavigationBuilder.kt; home, search_input, listen_together, library e settings provengono da Screens.kt. Le route elencano ingressi e pagine, non coprono ancora ogni azione interna. La verifica deve aprire ciascuna schermata sorgente e registrare contenuti, click, menu, animazioni, permessi, caricamento, errore, dati offline e uscita.

| Route Android | Area | Verifica da completare |
| --- | --- | --- |
| home | Home | Sezioni, raccomandazioni, personalizzazione e animazioni |
| search_input; search/{query} | Ricerca | Ricerca locale/online, suggerimenti, filtri, cronologia ed errori |
| library; library_songs; library_songs_local; library_songs_offline | Libreria brani | Filtri, ordinamenti, file locali, download e playlist |
| library_albums; library_albums_offline | Libreria album | Ordinamento, copertine, accesso dettaglio e dati offline |
| library_artists; library_artists_offline | Libreria artisti | Ordinamento, copertine e navigazione |
| library_playlists; library_playlists_offline | Libreria playlist | Tutti i tipi, proprietari, permessi, modifiche e stato offline |
| album/{albumId}?offline={offline} | Album | Dettaglio, track list, artwork, azioni, animazioni e fonti offline |
| artist/{artistId}?isPodcastChannel={isPodcastChannel}&portraitSource={portraitSource} | Artista e ritratto | Dettaglio, transizioni immagine, podcast e origine ritratto |
| artist/{artistId}/songs; artist/{artistId}/albums; artist/{artistId}/discography; artist/{artistId}/items?browseId={browseId}?params={params} | Pagine artista | Contenuti, ordini, filtri, paginazione e transizioni |
| artist/{artistId}/game | Gioco artista | Audio, risorse, stato e dipendenze Android |
| browse/{browseId}; youtube_browse/{browseId}?params={params} | Navigazione catalogo | Sezioni, paginazione, risultati eterogenei e protocollo |
| mood_and_genres; genres_screen; rock_module | Esplora | Generi, feed, immagini, dati e ricerca |
| new_releases; new_releases_chart/{market}; daily_charts; daily_chart/{market}; all_charts | Novità e classifiche | Mercato, aggiornamento, pagine e salvataggio playlist |
| online_playlist/{playlistId}?offline={offline}; local_playlist/{playlistId}?offline={offline}; auto_playlist/{playlist}?offline={offline}; cache_playlist/{playlist}; top_playlist/{top} | Playlist | Identità, sorgente, permessi, CRUD, ordinamento, cache e playback |
| online_podcast/{podcastId}; library podcasts | Podcast | Feed, episodi, libreria e player |
| listen_together; listen_together_from_topbar; settings/integrations/listen_together | Ascolto insieme | Sessione, sincronizzazione, rete, inviti e stato disconnesso |
| video_player/{videoId}?title={title} | Video | Player, controlli, passaggio al prossimo contenuto e limiti browser |
| recognition?autoStart={autoStart}; recognition_history | Riconoscimento audio | Microfono, permessi, servizio, cronologia e risultato |
| settings; settings/about; settings/ai; settings/android_auto; settings/backup_restore; settings/content; settings/content/design-test; settings/content/romanization; settings/equalizer; settings/integrations; settings/integrations/discord; settings/integrations/lastfm; settings/my_account; settings/player; settings/privacy; settings/profile_photo; settings/storage; settings/updater | Impostazioni | Ogni sezione, preferenza, file, credenziale e API di sistema |
| account; login; settings/discord/login | Accesso e profilo | Sessione, provider, callback Web, logout e dati protetti |
| music_import; apple_music_import; spotify_import | Importazione musica | File, accessi provider, parsing, anteprima e import senza duplicati |
| history; notes | Cronologia e note | Ricerca, persistenza, modifica, cancellazione e backup |
| stats; wrapped; reverie/{month}; iride | Statistiche e contenuti stagionali | Calcolo dati, pagine, media, animazioni e periodi senza dati |
| onboarding | Primo avvio | Tutte le pagine, scelte account, artista, permessi e ritorno dopo chiusura |

## Matrice iniziale degli adattatori di piattaforma

| Area | Codice già presente da riusare | Adattamento Web richiesto | Stato/limite da verificare |
| --- | --- | --- | --- |
| UI e motion | sharedUi commonMain: temi Iride, font, design token, player geometry, artwork, blur policy e motion; app Android: schermate complete e transizioni | Riutilizzare la stessa UI Compose e migrare i sorgenti ancora nel modulo Android | sharedUi Wasm compila; renderer Compose Web è Beta; ogni blur/transizione va verificato a vista |
| Navigazione | Screens.kt, AppRoutes e NavigationBuilder.kt | Riutilizzare gli identificatori; portare il grafo e lo stato navigazione | Sei route principali sono condivise; route secondarie, back e deep link restano da portare |
| Logica e dati | sharedLogic commonMain, modelli/repository e migrazioni | Completare gli actual Web e collegare i flussi ai repository | Target Wasm compila; CORS, persistenza e funzioni non ancora usate dall'app Web restano da verificare |
| Rete | Ktor common code e Innertube con target Wasm già dichiarato | Motore browser basato su Fetch; adapters per gli altri client | CORS, richieste bloccate, autorizzazioni e limiti di servizio |
| Storage | Room/SQLite in common; worker SQLite Web esistente | Driver browser e migrazione dati senza sovrascrivere il database Android | Ricostruire prova di persistenza su browser mobile, in particolare Safari/iOS |
| Player | Logica di coda e modelli comuni; app usa Media3 Android | Motore browser e bridge per play/pausa/seek/prossimo, stato e artwork | Background, DRM, CORS e funzioni native richiedono API diverse |
| Equalizzatore/karaoke | Modelli, profili, curve e UI Android; alcuni controlli già condivisi | Web Audio API o adattatore browser compatibile | Effetti e disponibilità del flusso audio da provare; nessuna equivalenza presunta |
| File e backup | Formati e repository presenti nell’app Android | File picker, download, import/export e persistenza browser | Il backup JSON limitato al prototipo è stato rimosso; permessi e file Web restano da collegare |
| Servizi di dispositivo | Implementazioni Android presenti per notifiche, media session, riconoscimento, casting e Android Auto | Implementazione browser soltanto dove l’API supporta lo stesso esito | Le API Android/ShazamKit/Android Auto non si portano invarianti nel browser; ogni caso va risolto singolarmente |

## Source set expect/actual

Il rilievo conta 38 dichiarazioni expect di piattaforma in sharedLogic/commonMain e sharedUi/commonMain, più il costruttore Room generato da KSP. Sono stati aggiunti i target wasmJs ai due moduli e i relativi actual browser: motore Ktor Fetch/WebSocket, log, tempo, ID, Unicode, font, dispatcher, database, lock, ordinamento e preferenze persistenti. Le compilazioni Wasm dei moduli condivisi passano; gli actual non costituiscono prova di comportamento completo.

Il database Web usa `WebWorkerSQLiteDriver` e il worker SQLite già presente, mentre Android, iOS e desktop continuano a usare `BundledSQLiteDriver`. Il target Web riusa lo schema e le migrazioni di `InternalDatabase`; le operazioni SQL delle migrazioni usano le estensioni asincrone KMP e superano la compilazione. La persistenza e le migrazioni effettive vanno ancora verificate in un browser.

## Route condivise

`sharedLogic/commonMain/navigation/AppRoutes.kt` contiene ora le sei route principali e i 69 pattern secondari dichiarati in `NavigationBuilder.kt`. Il grafo Android usa le stesse costanti, evitando di duplicare i nomi quando si porta la navigazione nel target Wasm. I composable delle destinazioni e le transizioni restano nel modulo Android: per migrarli servono adapter per `Activity`, navigazione, ViewModel e servizi di sistema.

## Mappatura route Android → composable di origine

Questa tabella collega ogni ingresso al composable e al file Android che contiene la funzione. Le schermate sono ancora nel modulo `:app`; la colonna di stato indica il lavoro di migrazione necessario.

| Route | Composable / comportamento | File sorgente Android | Stato Web |
| --- | --- | --- | --- |
| onboarding | OnboardingScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| Screens.Home.route | HomeScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/HomeScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| search_input (Screens.Search.route) | SearchScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| Screens.Library.route | LibraryScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| Screens.ListenTogether.route | ListenTogetherScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/ListenTogetherScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| listen_together_from_topbar | ListenTogetherScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/ListenTogetherScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| history | HistoryScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/HistoryScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| new_releases | Redirect verso Home; route ritirata | — | Route ritirata: mantenere solo il redirect verso Home |
| all_charts | AllChartsScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/NewReleaseCharts.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| stats | StatsScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/StatsScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| reverie/{month} | ReverieScreen dentro una route dialog con parsing del mese | app/src/main/kotlin/com/metrolist/music/ui/screens/ReverieScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| notes | NotesScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/NotesScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| iride | IrideScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/IrideScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| video_player/{videoId}?title={title} | VideoPlayerScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/VideoPlayerScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| mood_and_genres | MoodAndGenresScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/MoodAndGenresScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| genres_screen | GenresScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/GenresScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| rock_module | RockModuleScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/search/RockModuleScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| account | AccountScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/AccountScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| browse/{browseId} | BrowseScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/BrowseScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| search/{query} | OnlineSearchResult | app/src/main/kotlin/com/metrolist/music/ui/screens/search/OnlineSearchResult.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| album/{albumId}?offline={offline} | AlbumScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/AlbumScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| artist/{artistId}?isPodcastChannel={isPodcastChannel}&portraitSource={portraitSource} | ArtistScreen dentro CompositionLocalProvider per la transizione | app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| artist/{artistId}/songs | ArtistSongsScreen dentro IrideArtistPageSurface | app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistSongsScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| artist/{artistId}/game | ArtistGameScreen dentro IrideArtistPageSurface | app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistGameScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| artist/{artistId}/albums | ArtistAlbumsScreen dentro IrideArtistPageSurface | app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistAlbumsScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| artist/{artistId}/discography | ArtistDiscographyScreen dentro IrideArtistPageSurface | app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistDiscographyScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| artist/{artistId}/items?browseId={browseId}?params={params} | ArtistItemsScreen dentro IrideArtistPageSurface | app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistItemsScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| daily_charts | DailyChartsWorldScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/DailyChartsWorldScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| new_releases_chart/{market} | DailyChartScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/DailyChartScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| daily_chart/{market} | DailyChartScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/DailyChartScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| online_playlist/{playlistId}?offline={offline} | OnlinePlaylistScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/OnlinePlaylistScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| online_podcast/{podcastId} | OnlinePodcastScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/podcast/OnlinePodcastScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| local_playlist/{playlistId}?offline={offline} | LocalPlaylistScreen oppure DailyChartScreen se l’identità è una classifica | app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/LocalPlaylistScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| auto_playlist/{playlist}?offline={offline} | AutoPlaylistScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/AutoPlaylistScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| cache_playlist/{playlist} | LibraryScreen in categoria CACHE | app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| top_playlist/{top} | TopPlaylistScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/TopPlaylistScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| youtube_browse/{browseId}?params={params} | YouTubeBrowseScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/YouTubeBrowseScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings | SettingsScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/SettingsScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/profile_photo | ProfilePhotoScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/ProfilePhotoScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/my_account | MyAccountScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/MyAccountScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/my_account/sign_in (ACCOUNT_SIGN_IN_ROUTE) | OnboardingAccountPage | app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingAccountPage.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| music_import | MusicImportScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/MusicImportScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| apple_music_import | AppleMusicImportScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/SpotifyImportScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/interface (INTERFACE_SETTINGS_ROUTE) | InterfaceSettings | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/InterfaceSettings.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/interface/visual_performance (VISUAL_PERFORMANCE_SETTINGS_ROUTE) | VisualPerformanceSettings | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/VisualPerformanceSettings.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/content | ContentSettings | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/ContentSettings.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/content/design-test | DesignTestScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/DesignTestScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/content/romanization | RomanizationSettings | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/RomanizationSettings.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/ai | AiSettings | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/AiSettings.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/player | PlayerSettings | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/PlayerSettings.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/storage | StorageSettings | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/StorageSettings.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/privacy | PrivacySettings | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/PrivacySettings.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/backup_restore | BackupAndRestore | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/BackupAndRestore.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/integrations | IntegrationScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/integrations/IntegrationScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/integrations/discord | DiscordSettings | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/integrations/DiscordSettings.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/integrations/lastfm | LastFMSettings | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/integrations/LastFMSettings.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/integrations/listen_together | ListenTogetherSettings | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/integrations/ListenTogetherSettings.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/discord/login | DiscordLoginScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/DiscordLoginScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/updater | UpdaterScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/UpdaterSettings.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/about | AboutScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/AboutScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| iride/monthly-drop (IrideMonthlyDropRoute) | IrideMonthlyDropScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/IrideMonthlyDrop.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/equalizer | EqEditorScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/equalizer/EqEditorScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| login | LoginScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/LoginScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| wrapped | WrappedScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/WrappedScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| recognition?autoStart={autoStart} | RecognitionScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/recognition/RecognitionScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| recognition_history | RecognitionHistoryScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/recognition/RecognitionHistoryScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| settings/android_auto | AndroidAutoSettings | app/src/main/kotlin/com/metrolist/music/ui/screens/settings/AndroidAutoSettings.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| spotify_import | SpotifyImportScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/SpotifyImportScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| library_playlists | LibraryScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| library_songs | LibraryScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| library_songs_local | LibraryScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| library_albums | LibraryScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| library_artists | LibraryScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| library_playlists_offline | LibraryScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| library_songs_offline | LibraryScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| library_albums_offline | LibraryScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |
| library_artists_offline | LibraryScreen | app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt | Sorgente :app; spostare/collegare mantenendo la composable |

## Dipendenze e compatibilità verificate nel progetto

| Libreria/versione attuale | Stato nel codice locale | Decisione tecnica per Web |
| --- | --- | --- |
| Kotlin 2.4.20; Compose Multiplatform 1.10.3 | Il target Web Compose usa Kotlin/Wasm; la documentazione JetBrains classifica ancora Compose Web come Beta | Non sostituire la UI con HTML. Prima provare il source set Wasm del modulo sharedUi con versioni attuali; aggiornamenti solo se indispensabili e controllati |
| Room 3.0.3; SQLite 2.7.1 | sharedLogic dichiara il target Wasm e il driver worker; webApp usa ora `InternalDatabase` con lo schema condiviso | Verificare worker, migrazioni e persistenza reale nel browser prima di collegare tutte le schermate |
| DataStore 1.3.0 | Versione del catalogo aggiornata; sharedLogic usa DataStore common e ha un actual Web su localStorage | Conservare lo stesso modello Preferences e verificare lettura/scrittura dopo riavvio del browser |
| Ktor 3.5.2 | innertube e sharedLogic hanno actual engine `Js` per Wasm; i moduli compilano | Mantenere repository/protocolli comuni e verificare connessioni browser; CORS resta imposto dal server remoto |
| Material3, Compose UI, risorse, shimmer, squircle | sharedUi ora dichiara Wasm; 164 sorgenti Compose sono in commonMain | Verificare i metadata Wasm delle dipendenze, senza creare un set grafico parallelo |

Riferimenti tecnici ufficiali: [Compose Multiplatform e stato Web](https://kotlinlang.org/docs/multiplatform/faq.html), [Room 3 Web/Wasm](https://developer.android.com/jetpack/androidx/releases/room3), [DataStore Web storage](https://developer.android.com/jetpack/androidx/releases/datastore), [engine Ktor](https://ktor.io/docs/client-engines.html).

## Codice visuale già condiviso da riusare

- 164 file sono già in sharedUi/commonMain. Un controllo per nome trova 106 composable Shared*/Iride* dichiarati e 80 nomi richiamati anche dal codice Android. È un indizio di riuso, non una prova che i due contenuti siano identici.
- Tra i sorgenti condivisi ci sono IrideArtworkGradient, IrideThemeProvider e token Iride, font e typography, AlbumBackdrop, transizioni ritratto/artwork, IrideExpansionMotion, StarSoundFolioMotion, IrideBottomDockMotion, curve equalizzatore, geometrie player e stili sfondo testi.
- Il codice Android FrostedTopBar.kt implementa il blur usando GraphicsLayer e BlurEffect ma importa anche android.os.Build. La matematica, il timing, le tinte e la schermata sorgente vanno condivisi; il renderer Web va adattato e confrontato a vista.
- MainActivity.kt contiene ancora la radice Compose e il NavHost inline; chiama NavigationBuilder per schermate Android. La radice app completa non è ancora nel modulo sharedUi.
- webApp avvia ora `SharedLibraryApp` con Room condiviso. Sono stati rimossi il mini catalogo fittizio, il relativo database, la ricerca web specifica e il player iframe; il grafo delle schermate Android resta da migrare.

## Funzioni legate a Android da mantenere in parità

| Funzione attuale | Codice/prova sorgente rilevata | Requisito per il target Web |
| --- | --- | --- |
| Riproduzione e controlli media | MusicService, PlayerConnection, Media3, queue, sessione media, player completo e controlli | Stesso stato player, riproduzione, pausa, seek, volume, avanti/indietro e coda. Scegliere engine browser senza cambiare la UI |
| Download e offline | ExoDownloadService, DownloadUtil, dati playlist offline, storage del database | Salvare soltanto media consentiti, gestire spazio browser e rendere chiaro cosa è disponibile offline |
| Equalizzatore e karaoke | audio processors, profili EQ, VocalNativeRuntime/SpleeterNative e schermate EQ | Riutilizzare profili, curve, controlli e policy; Web Audio/Wasm deve fornire elaborazione equivalente se possibile |
| Timer e allarmi | SleepTimer, MusicAlarmScheduler/Receiver e boot/timezone receivers | Ricreare il flusso consentito nel browser; non presumere che una PWA possa svegliarsi o riprodurre a un orario con l’app chiusa |
| Riconoscimento audio | RECORD_AUDIO, RecognitionForegroundService, widget riconoscimento e Quick Settings tile | Stesso flusso di riconoscimento con permesso microfono nel browser e adattatore servizio compatibile |
| Media session e auto | MediaLibrarySession, MediaButtonReceiver, Android Auto, Cast | Collegare Media Session e API disponibili sui browser; ogni integrazione senza API Web resta un gap da risolvere |
| Widget e scorciatoie sistema | MusicWidgetReceiver, TurntableWidgetReceiver, MusicRecognizerWidgetReceiver e launcher aliases | Non esiste lo stesso widget Android nel browser; mappare l’azione utente disponibile su desktop/iOS/Android PWA, senza dichiarare equivalenza se manca |
| File e condivisione | import locali, backup, profile cropper, intent Android e chooser | File picker, download e Web Share dove supportati; conservare formati e contenuto dei backup |
| Permessi | Microfono, esecuzione in foreground, wake lock, alarm esatto, boot receiver, download e notifiche | Mappare ogni permesso a API browser e comportamento iOS; niente uso di API private o permission prompt fuori gesto utente |

La matrice resta aperta finché ogni riga ha sorgente Android, schermata e callback, stato dati, adattatore Web, limite e controllo associato. In particolare, widget Android, Android Auto, allarmi e funzioni native Spleeter non si sostituiscono automaticamente con una pagina PWA.

## Azioni che vanno mappate dentro le schermate

| Famiglia | Azioni/stati da verificare in Android e portare nel Web |
| --- | --- |
| Home e scoperta | Speed Dial, Quick Picks, Daily Discover, feed personalizzato, mood, playlist dell’account, nuove uscite, sezioni mischiate, caricamento e feed vuoto |
| Brano e menu contestuale | Riproduci, prossimo, coda, aggiungi alla playlist, preferito/rimuovi preferito, download, condivisione, dettagli e messaggi di esito |
| Album e artista | Apri pagina, riproduci/shuffle, salva in libreria, artwork, transizioni, filtri, discografia, brani, album, game e articoli associati |
| Playlist | Mantieni ogni origine e proprietario; apri, riproduci, riordina, aggiungi/rimuovi brani, crea/modifica, importa/esporta, salva e recupera offline secondo i permessi della sorgente |
| Ricerca | Ricerca locale/online, suggerimenti, completamento, storico, filtri per tipo, genre grid, risultati multipli, paginazione, query vuota e servizio non disponibile |
| Coda e player | Brano attuale, play/pausa, avanti/indietro, seek, volume, ripeti, shuffle, coda, aggiornamento metadati, mini player, player esteso, notifiche e sessione media |
| Testi, video e karaoke | Sincronizzazione parole, scroll automatico/manuale, provider lyrics, lingua/romanizzazione, player video, mix voce/strumentale e stato senza contenuto |
| Libreria e statistiche | Ordinamento, filtri, multi-selezione, cronologia, ascolti, periodi, Wrapped/Reverie, progressi e schermate senza dati |
| Account e impostazioni | Accesso/uscita, provider, profilo, preferenze, permessi, tema, reduced motion, font, equalizzatore, privacy, note, backup e ripristino |
| Importazione | Account Spotify/Apple/YouTube, selezione sorgente, parsing, anteprima, gestione duplicati, esito e annullamento |
| Ascolto insieme | Crea/entra/esci sessione, inviti, comandi sincronizzati, perdita rete, riconnessione e stato di sincronizzazione |
| Riconoscimento audio | Avvio manuale/automatico, richiesta microfono, annulla, risultato, cronologia e servizio non disponibile |

Queste sono voci da collegare ai route e ai callback reali; la lista non sostituisce la lettura del sorgente. Ogni azione deve mantenere etichetta, gesto, esito, animazione e gestione errore del codice Android.

## Audit meccanico dei 122 sorgenti schermata

La scansione sotto misura accoppiamenti da controllare; non decide da sola se una API Compose sia compatibile Wasm. I nomi shared sono confronti esatti con funzioni dichiarate in sharedUi/commonMain. La colonna dei callback conta occorrenze sorgente di onClick/clickable/onValueChange/onCheckedChange/onDismissRequest/onLongClick: aiuta a trovare i punti di interazione, ma ogni comportamento va letto e annotato manualmente. Nei 122 file sono state rilevate 918 occorrenze candidate, che non equivalgono a 918 azioni distinte né a una verifica del loro esito.

| File | Composable pubblici candidati | Import android.* | Import AndroidX piattaforma | R risorse | Riferimenti a sistema | Nomi shared usati | Callback/controlli candidati |
| --- | --- | ---: | ---: | ---: | ---: | ---: |
| app/src/main/kotlin/com/metrolist/music/ui/screens/AccountScreen.kt | AccountScreen, PodcastAccountItem, PodcastChannelAccountItem, SePlaylistAccountItem | 0 | 3 | 14 | 0 | 0  | 23 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/AlbumScreen.kt | AlbumScreen | 0 | 6 | 18 | 2 | 1  | 19 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/BrowseScreen.kt | BrowseScreen | 0 | 2 | 0 | 0 | 0  | 2 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/ButtonNavigationConfirmation.kt | AlternativeMusicApps, ButtonNavigationConfirmation | 0 | 1 | 13 | 2 | 0  | 5 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/CrashActivity.kt | CrashScreen | 7 | 4 | 13 | 2 | 0  | 3 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/DeviceExperienceGate.kt | DeviceExperienceGate, ExperienceBody, ExperienceButton, ExperiencePage | 4 | 2 | 23 | 6 | 2  | 5 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/DevicePerformancePage.kt | DevicePerformancePage | 0 | 0 | 10 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/ExploreScreen.kt | ExploreScreen | 0 | 3 | 4 | 0 | 1  | 10 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/GenresScreen.kt | GenreChip, GenresScreen | 0 | 1 | 184 | 0 | 0  | 7 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/GestureWelcomePeek.kt | GestureWelcomePeek | 0 | 1 | 1 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/HeroCarouselSection.kt | FeaturedBackground, HeroCard, HeroCarouselSection, HeroCarouselSkeleton | 0 | 0 | 1 | 3 | 0  | 2 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/HistoryScreen.kt | HistoryScreen | 0 | 3 | 15 | 2 | 0  | 19 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/HomePageTitle.kt | - | 0 | 0 | 1 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/HomeScreen.kt | ForYouShelfSkeleton, HomeFeedLoadingShelf, HomeScreen, HomeScreenContent | 0 | 3 | 45 | 6 | 2  | 43 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/HomeScrollPerformance.kt | SampleHomeScroll | 5 | 4 | 0 | 4 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/IrideMonthlyDrop.kt | IrideMonthlyDropArtwork, IrideMonthlyDropHomeCard, IrideMonthlyDropScreen, MonthlyDropTextItem | 4 | 2 | 14 | 2 | 0  | 5 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/IrideScreen.kt | IrideScreen | 1 | 2 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/ListenTogetherScreen.kt | ConnectedUsersSection, ConnectionStatusCard, HeaderSection, JoinCreateRoomSection | 1 | 2 | 91 | 2 | 0  | 33 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/LoginScreen.kt | LoginScreen, YouTubeLoginPanel | 7 | 3 | 1 | 5 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/MoodAndGenresScreen.kt | MoodAndGenresButton, MoodAndGenresPlaceholder, MoodAndGenresScreen | 1 | 2 | 1 | 0 | 2  | 3 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/MusicImportScreen.kt | MusicImportScreen, MusicServiceButton | 0 | 1 | 16 | 0 | 0  | 9 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/NavigationBuilder.kt | - | 1 | 8 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/NavigationMotionIllustration.kt | NavigationMotionIllustration | 0 | 0 | 6 | 0 | 2  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/NewReleasesScreen.kt | NewReleasesContent, NewReleasesScreen, ReleaseDiscoveryShelf, ReleaseHeading | 1 | 3 | 31 | 0 | 0  | 7 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingAccountPage.kt | OnboardingAccountPage | 0 | 1 | 19 | 0 | 1  | 1 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingArtistPage.kt | OnboardingArtistPage | 0 | 0 | 4 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingLaunchReveal.kt | OnboardingLaunchOverlay | 0 | 1 | 0 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingScreen.kt | OnboardingScreen | 1 | 3 | 0 | 4 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingWelcomeAudio.kt | - | 4 | 9 | 1 | 2 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/OnboardingWelcomePage.kt | OnboardingWelcomeBackdrop, OnboardingWelcomePage, PreviewLyrics, PreviewRecord | 2 | 3 | 15 | 3 | 2  | 9 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/PlaylistImportComponents.kt | PlaylistImportCard, PlaylistImportCover, PlaylistImportDetail, PlaylistTrackMosaic | 0 | 0 | 13 | 0 | 3  | 3 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/ReverieScreen.kt | ReverieFolioControls, ReveriePlayback, ReverieScreen, ReverieSheet | 0 | 2 | 31 | 6 | 0  | 8 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/Screens.kt | - | 0 | 0 | 15 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/SpotifyImportScreen.kt | AppleMusicImportScreen, ServicePlaylistImportScreen, SpotifyImportScreen | 2 | 6 | 22 | 3 | 1  | 4 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/StatsComponents.kt | SectionHeader, StatsDataBox, TopAlbumCard, TopArtistCard | 0 | 0 | 9 | 0 | 4  | 9 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/StatsScreen.kt | StatsScreen | 0 | 2 | 6 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/VideoPlayerScreen.kt | VideoPlayerScreen | 0 | 1 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/YouTubeBrowseScreen.kt | YouTubeBrowseScreen | 0 | 2 | 0 | 0 | 0  | 2 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistAlbumsScreen.kt | ArtistAlbumsScreen | 0 | 3 | 1 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistDiscographyScreen.kt | ArtistDiscographyScreen | 0 | 2 | 8 | 0 | 0  | 2 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistGameAudioService.kt | - | 2 | 0 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistGameScreen.kt | ArtistAvatar, ArtistGameScreen, CountdownContent, FinishedContent | 1 | 2 | 22 | 3 | 0  | 5 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistItemsScreen.kt | ArtistItemsScreen | 0 | 2 | 3 | 0 | 0  | 7 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistScreen.kt | ArtistScreen, ArtistScreenContent, RecentAlbumPanel | 0 | 2 | 18 | 0 | 1  | 26 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/artist/ArtistSongsScreen.kt | ArtistSongsScreen | 0 | 2 | 8 | 0 | 0  | 5 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/equalizer/EqCurve.kt | - | 0 | 0 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/equalizer/EqEditorScreen.kt | BandTrimControls, CardHeader, CustomPanel, DeleteConfirmDialog | 0 | 2 | 42 | 0 | 3  | 25 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/equalizer/EqEditorViewModel.kt | - | 0 | 0 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/equalizer/EqualizerResponseCurve.kt | EqualizerResponseCurve | 0 | 0 | 0 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/equalizer/VerticalGainSlider.kt | VerticalGainSlider | 0 | 0 | 0 | 0 | 1  | 3 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryPodcastsScreen.kt | AutoPlaylistCard, LibraryPodcastsScreen, PodcastArtistChannelItem, PodcastEpisodePlaylistItem | 1 | 3 | 33 | 3 | 0  | 21 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/library/LibraryScreen.kt | CategoriesContent, LibraryAlbumsScreen, LibraryArtistsScreen, LibraryCategoryCard | 1 | 6 | 98 | 2 | 0  | 41 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/AutoPlaylistScreen.kt | AutoPlaylistHeader, AutoPlaylistScreen | 1 | 8 | 53 | 2 | 0  | 23 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/DailyChartScreen.kt | DailyChartScreen, DailyChartsHomeShelf | 0 | 5 | 14 | 2 | 0  | 9 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/DailyChartsWorldScreen.kt | DailyChartsWorldScreen | 0 | 2 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/LocalPlaylistScreen.kt | LocalPlaylistHeader, LocalPlaylistScreen, MetadataChip | 1 | 6 | 29 | 3 | 0  | 21 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/NewReleaseCharts.kt | AllChartsScreen, ChartCard, NewReleaseChartsShelf, PreloadHomeCharts | 0 | 2 | 5 | 0 | 2  | 6 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/OnlinePlaylistScreen.kt | OnlinePlaylistHeader, OnlinePlaylistScreen | 0 | 5 | 24 | 3 | 1  | 21 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/PlaylistCoverPickerActivity.kt | - | 2 | 3 | 2 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/playlist/TopPlaylistScreen.kt | TopPlaylistHeader, TopPlaylistScreen | 0 | 6 | 18 | 2 | 0  | 15 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/podcast/OnlinePodcastScreen.kt | OnlinePodcastScreen, PodcastHeader | 0 | 3 | 12 | 3 | 0  | 10 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/recognition/RecognitionHistoryScreen.kt | RecognitionHistoryScreen | 0 | 1 | 17 | 0 | 0  | 6 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/recognition/RecognitionScreen.kt | ErrorState, ListeningState, NoMatchState, ProcessingState | 2 | 4 | 35 | 4 | 0  | 16 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/LocalSearchScreen.kt | LocalSearchScreen | 0 | 2 | 17 | 0 | 0  | 16 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/OnlineSearchResult.kt | OnlineSearchResult, OnlineSearchResultsBody, SearchResultsStyle | 0 | 2 | 19 | 0 | 1  | 5 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/OnlineSearchScreen.kt | DiscoveryWeeklyCard, OnlineSearchScreen, SuggestionItem | 0 | 2 | 17 | 3 | 0  | 20 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/RockModuleScreen.kt | RockModuleScreen, RockPlaylistItem, RockSongItem | 0 | 2 | 7 | 0 | 0  | 6 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchArtistBackdrop.kt | SearchArtistBackdrop | 0 | 0 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchBackPull.kt | SearchEditorPredictiveBack | 4 | 0 | 0 | 2 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchGenreDataStoreKeys.kt | - | 0 | 1 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchGenreGrid.kt | SearchGenreGridBlock | 0 | 0 | 0 | 2 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchRecallPanel.kt | SearchRecallPanel | 0 | 1 | 2 | 0 | 1  | 8 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchScene.kt | SearchScene, SearchScenePage | 0 | 2 | 6 | 0 | 0  | 10 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchScreen.kt | SearchScreen | 0 | 4 | 2 | 0 | 0  | 3 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/search/SearchTextFieldAndroid.kt | SearchTextField | 0 | 0 | 0 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/AboutScreen.kt | AboutScreen, AboutUpdateStatus | 3 | 1 | 28 | 2 | 1  | 1 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/AiIntegrationControls.kt | AiIntegrationControls, AiModelPicker, AiSecretKeyDialog, GeminiQuickSetup | 0 | 0 | 41 | 0 | 1  | 15 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/AiSettings.kt | AiSettings | 0 | 1 | 83 | 0 | 0  | 18 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/AlarmSettings.kt | AlarmEditorDialog, AlarmSettingsSection, AlarmSwitch, AlarmTimePickerDialog | 6 | 0 | 40 | 9 | 1  | 19 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/AndroidAutoSettings.kt | AndroidAutoSettings | 0 | 1 | 28 | 0 | 2  | 11 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/BackupAndRestore.kt | BackupAndRestore | 0 | 4 | 20 | 2 | 0  | 6 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/ContentSettings.kt | ContentSettings | 3 | 1 | 139 | 5 | 2  | 58 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/DesignTestScreen.kt | DesignTestScreen, HaloControls, SprayControl, SpraySection | 1 | 1 | 28 | 4 | 0  | 5 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/DiscordLoginScreen.kt | DiscordLoginScreen | 8 | 2 | 1 | 2 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/InterfaceSettings.kt | InterfaceSettings | 1 | 1 | 26 | 0 | 1  | 8 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/LauncherIconSettings.kt | LauncherIconPicker | 3 | 2 | 4 | 2 | 0  | 1 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/MyAccountScreen.kt | MyAccountScreen, SwipeToSignOut | 0 | 2 | 56 | 2 | 2  | 15 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/NotesScreen.kt | AlbumNoteRow, EmptyNotesState, LongPressToDeleteNoteRow, NoteRow | 0 | 1 | 9 | 0 | 1  | 6 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/PlayerSettings.kt | PlayerSettings | 0 | 1 | 140 | 0 | 2  | 52 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/PrivacySettings.kt | PrivacySettings | 0 | 1 | 27 | 0 | 1  | 12 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/ProfilePhotoCropper.kt | ProfilePhotoCropper | 1 | 1 | 7 | 0 | 0  | 3 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/ProfilePhotoScreen.kt | ProfilePhotoScreen | 5 | 4 | 7 | 3 | 0  | 4 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/RomanizationSettings.kt | RomanizationSettings | 0 | 1 | 20 | 0 | 1  | 7 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/SettingsMosaic.kt | SettingsMosaic, SettingsTile, Tile | 1 | 0 | 9 | 2 | 0  | 5 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/SettingsNavigationPanel.kt | - | 0 | 0 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/SettingsScreen.kt | AccountProfileHeader, SettingsFooter, SettingsFooterLink, SettingsFooterRow | 0 | 4 | 22 | 2 | 0  | 19 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/SprayTextView.kt | - | 11 | 0 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/StorageSettings.kt | StorageSettings | 0 | 1 | 43 | 2 | 2  | 11 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/UpdaterSettings.kt | UpdaterScreen | 0 | 1 | 12 | 0 | 0  | 1 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/VisualPerformanceSettings.kt | VisualPerformanceSettings | 0 | 2 | 28 | 2 | 1  | 3 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/integrations/DiscordSettings.kt | DiscordSettings, RichPresence, SongProgressBar | 1 | 2 | 70 | 4 | 1  | 19 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/integrations/IntegrationScreen.kt | IntegrationScreen | 0 | 1 | 6 | 0 | 0  | 2 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/integrations/LastFMSettings.kt | LastFMSettings | 0 | 1 | 59 | 2 | 2  | 25 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/settings/integrations/ListenTogetherSettings.kt | BlockedUsersDialog, ListenTogetherSettings, LogEntryItem, LogsDialog | 0 | 2 | 74 | 4 | 1  | 29 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/WrappedAudioService.kt | - | 3 | 3 | 1 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/WrappedData.kt | - | 1 | 0 | 42 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/WrappedEntryPoint.kt | - | 1 | 0 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/WrappedManager.kt | - | 3 | 0 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/WrappedScreen.kt | WrappedScreen, WrappedScreenContent | 0 | 4 | 5 | 4 | 1  | 2 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/WrappedViewModel.kt | - | 0 | 0 | 0 | 0 | 0  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/AlbumPages.kt | WrappedTop5AlbumsScreen, WrappedTopAlbumScreen, WrappedTotalAlbumsScreen | 0 | 0 | 9 | 0 | 3  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/ConclusionPage.kt | ConclusionPage | 0 | 0 | 5 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/PlaylistPage.kt | PlaylistPage | 0 | 0 | 7 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedIntro.kt | AutoResizingText, WrappedIntro | 0 | 0 | 6 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedMinutesScreen.kt | WrappedMinutesScreen | 0 | 0 | 0 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedMinutesTease.kt | WrappedMinutesTease | 0 | 0 | 0 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedTop5ArtistsScreen.kt | WrappedTop5ArtistsScreen | 0 | 0 | 3 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedTop5SongsScreen.kt | WrappedTop5SongsScreen | 0 | 0 | 2 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedTopArtistScreen.kt | WrappedTopArtistScreen | 0 | 0 | 4 | 2 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedTopSongScreen.kt | WrappedTopSongScreen | 0 | 0 | 4 | 2 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedTotalArtistsScreen.kt | WrappedTotalArtistsScreen | 0 | 0 | 2 | 0 | 1  | 0 |
| app/src/main/kotlin/com/metrolist/music/ui/screens/wrapped/pages/WrappedTotalSongsScreen.kt | WrappedTotalSongsScreen | 0 | 0 | 2 | 0 | 1  | 0 |
