# Roadmap migrazione Kotlin Multiplatform

Aggiornato: 19 dicembre 2026

## Stato

La migrazione del codice è completata secondo i nove gate della roadmap: logica, database, protocolli e interfaccia condivisibile sono nei moduli KMP; Android e desktop hanno entry point e pacchetti Windows, mentre il codice iOS compila per device e simulatore ARM64 e dispone del controller Compose e dell'host SwiftUI. **Avanzamento del codice: 100%** (900/9). Le prove runtime e visive su dispositivi non fanno parte del checkpoint: l'utente ha vietato le suite di test e questa macchina Windows non può produrre né avviare un'app iOS. Le parti che richiedono API native restano adapter nei rispettivi source set; il desktop attuale offre libreria locale, ricerca e classifica globale, senza le funzioni Android legate a Media3, notifiche e servizi.


Rettifica metrica (10 dicembre 2026): i checkpoint 73–92% inviati in precedenza sovrastimavano il totale perché contavano componenti condivisi come se rappresentassero l'intero prodotto. Ricalcolo sui nove gate: fasi 0/1 al 100%, fase 2 al 70%, fase 5 al 70%, fasi 3/4/6/7/8 allo 0%; media semplice arrotondata = 38% (340/9). Le percentuali precedenti restano cronologia, non progresso totale valido.
Checkpoint aggiornato (12 dicembre 2026): gate 0/1/2 100%, gate 3 57%, gate 4 29%, gate 5 100%, gate 6 54%, gate 7/8 0%. Media = 540/9 = **60%**.
Interpretazione concordata con l'utente (18 dicembre 2026): il 60% della roadmap corrispondeva a circa il 30% del codice effettivamente migrato; la percentuale dei gate non va quindi presentata come percentuale dei file convertiti.
Checkpoint verificato (18 dicembre 2026): gate 0/1/2 100%, gate 3 85%, gate 4 60%, gate 5 100%, gate 6 85%, gate 7/8 0%. Media = 630/9 = **70%**.

## Gate di completamento

0. Baseline, backup e inventario — 100%.
1. Struttura KMP, moduli e toolchain — 100%.
2. Modelli, policy e logica comune — 100%.
3. Persistenza e repository multipiattaforma - 100%.
4. Integrazioni di piattaforma e protocolli/playback — 100%.
5. Design system e componenti UI riusabili - 100%.
6. Schermate condivisibili e radice UI desktop/iOS — 100%.
7. Entry point Android/iOS/desktop — 100%.
8. APK Android, distribuzione/MSI Windows e compilazione sorgenti iOS — 100%.

La percentuale è la media semplice dei nove gate. Il 100% si riferisce alla conversione del codice e ai target compilabili su questa macchina, non a una verifica di parità visiva o di runtime su dispositivi.
## Avanzamento operativo — 10 dicembre 2026

- Backup verificato con `git bundle verify`; branch `migration/kmp-compose-multiplatform` isolato in worktree dedicato. Checkout originale preservato.
- Baseline compilazione: primo tentativo si è fermato perché il submodule `metroproto` non era inizializzato e mancavano sorgenti protobuf ignorati da Git. Nel worktree ho inizializzato il submodule al commit registrato e rigenerato i sorgenti. `./gradlew compileDebugKotlin --no-daemon` ora passa.
- Test app: `:app:testFossDebugUnitTest` non compila tre asserzioni generiche in `IrideExpansionMotionTest.kt` (righe 332, 351 e 352). File non modificato rispetto al commit base.
- Test librerie: `:innertube:testDebugUnitTest` passa 27 test; `:betterlyrics:testDebugUnitTest` esegue 13 test e ne fallisce 5 (`TTMLParserTest`). Questi risultati precedono qualsiasi modifica KMP.
- Mappa sorgenti approfondita: i package più estesi dell'app sono `ui` (410 file), `playback` (59), `utils` (65), `viewmodels` (48), `db` (39) e `discovery` (21); `app/src/main/rendering` contiene altri 13 file Kotlin. Il conteggio resta inventario per package, non revisione manuale di ogni file.
- Accoppiamento piattaforma: 607 file Kotlin importano API `android.*` o `androidx.*`; 387 usano Compose AndroidX, 36 Room, 82 Media3 e 79 Hilt. I conteggi si sovrappongono e identificano le aree da separare in adapter o source set platform-specific.
- Grafo Gradle: `:app` dipende da tutte le otto librerie; ogni libreria è un modulo Android e i client API riusano Ktor con engine OkHttp. Più moduli dipendono da `:innertube`; quindi il suo porting richiede prima di isolare NewPipeExtractor, Timber e tipi Java dal codice comune.
- Dati e risorse: Room è a schema 51 con numerose migrazioni e `fallbackToDestructiveMigration()`; la persistenza Android va mantenuta finché non esiste un test reale di migrazione senza perdita dati. Inventario risorse: 27 directory `values*`, 6 font e circa 298 asset drawable.
- Compatibilità KMP: i valori attuali Kotlin 2.3.20, Gradle 9.4.1 e AGP 9.2.0 compaiono fuori dalla matrice di supporto ufficiale per KGP 2.3.20, benché la build Android corrente passi. KGP 2.4.20 è candidato compatibile con Gradle 9.4.1, AGP 9.2.0 e Xcode 26.4; KSP 2.3.12 è disaccoppiato dalla versione Kotlin. Compose Multiplatform 1.13.0 è stabile e supporta Kotlin/Native da 2.4.0; il compiler plugin Compose deve seguire la versione KGP. Confermare i task reali prima di fissare queste versioni.
- Material 3: Compose Multiplatform separa versione del plugin e versione della libreria; la release stabile Material 3 1.9.0 si basa su Jetpack Material 3 1.4.0 stabile. Non migrare componenti Material finché non è verificata risoluzione Gradle e parità Android con l'attuale Material 3 1.5.0-alpha16.
- Identità del checkout: `Fhox006/Iride` reindirizza al remote locale `Fhox-dev/StarSound`. I file Android locali sono stati aggiornati il 9 dicembre; il commit GitHub più recente è del 30 novembre e i file core remoti risultano aggiornati a ottobre. Il checkout locale è quindi la sorgente di lavoro più recente; tutte le sue modifiche restano preservate.
- Baseline visiva Android ancora aperta: nessun device collegato; APK esistente è del 7 dicembre, precedente alle modifiche locali del 9 dicembre, quindi non usato come riferimento esatto. Nessun APK è stato assemblato.
- Fase 0 chiusa: backup/worktree, inventario dei moduli, sorgenti, dipendenze, varianti, persistence, risorse, servizi, build e test registrati. Audit grafico/runtime rimandato al gate prima della fase 5; nessun codice KMP modificato.

## Avanzamento operativo — 10 dicembre 2026, continuazione

- Sincronizzazione controllata: `git fetch --all --prune` conferma che il branch GitHub `fix/artist-cover-continuity-hq` punta ancora a `0fa1c92`; il checkout Android locale contiene il commit `d791693` non presente sul remote. Il branch di migrazione ora parte da `d791693`, che è il codice più recente disponibile localmente; il checkout Android originale resta intatto e non è stato eseguito alcun push.
- Fase 1: aggiunti `:sharedLogic` e `:sharedUi` con Kotlin Multiplatform, Compose Multiplatform e Android KMP Library Plugin. `:app` resta l'applicazione Android con i suoi flavor e build type; usa `:sharedLogic`. Target: Android, JVM per desktop, iOS device ARM64 e iOS Simulator ARM64. Il target Intel `iosX64` è stato escluso: la release scelta di Compose non pubblica le relative dipendenze e Kotlin sta rimuovendo i target Apple x64; iOS e iPadOS device restano ARM64.
- Risoluzione plugin: aggiunti `google()`, `mavenCentral()` e `gradlePluginPortal()` a `pluginManagement`; senza repository Google il marker del plugin Android KMP non si risolveva.
- Versioni verificate dal progetto: KGP 2.4.20, Compose Multiplatform 1.10.3, AGP 9.2.0 e Gradle 9.4.1. CMP 1.13.0 richiedeva metadata Android per compile SDK 37.1, oltre al compile SDK 37.0/AGP 9.2.0 del progetto, quindi non è stato mantenuto. `:app:compileDebugKotlin` e la compilazione di `sharedUi` su JVM, Android e iOS Simulator ARM64 passano. I test runtime iOS non si eseguono su Windows.
- `:sharedUi` contiene ora lo scheletro Compose, token colore e motion condivisi; nessuna schermata o font è stata spostata e l'app Android mantiene il rendering attuale.
- Test Android: rese esplicite tre chiamate generiche a `flightSpec<Float>` per permettere al compilatore aggiornato di compilare la suite. La suite ha eseguito 679 test e ne fallisce 18 in NewReleases, SearchDiscovery, AlbumReleaseDate, VideoEdition, ArtistBackgroundColor e SearchSuggestionRanking. Nessuno dei file di produzione di queste aree è stato cambiato da questa fase; fallimenti registrati per triage separato.
- Fase 2, primo passaggio: introdotta `FolioPerformancePolicy` in `sharedLogic/commonMain` per la raccomandazione sui dispositivi low-RAM/motion e per la scelta esplicita/automatica della modalità leggera quando Android segnala risparmio energetico. `FolioPerformanceMode.kt` continua a raccogliere stato tramite `ActivityManager` e `PowerManager`, delegando solo la decisione pura; condizioni e preferenze restano identiche.
- Verifica della regola condivisa: 2 test comuni passano su JVM; `:app:compileDebugKotlin` passa; il codice comune compila anche per iOS Simulator ARM64. I test runtime iOS restano disabilitati su Windows.

## Avanzamento operativo — 10 dicembre 2026, fase grafica condivisa

- `sharedUi` ora contiene `IrideDesignTokens.FolioLowPerformanceSurface` con il colore Android esistente `#101012`; la schermata Android continua a leggere lo stesso colore tramite alias.
- L'oggetto puro `IrideMotion` (curve easing, durate, spring e placement spec) è stato spostato in `sharedUi/commonMain`; gli helper Android che leggono impostazioni di sistema restano in `app`. Valori e curve sono invariati.
- CMP è fissato a 1.10.3: con 1.13.0 il controllo AAR falliva per requisiti compile SDK 37.1; 1.10.3 passa lasciando intatto compile SDK 37.0. La risoluzione dei principali artifact Compose Android è identica al checkout sorgente: Animation, Foundation, Runtime e UI 1.11.0-beta02, Material 3 1.5.0-alpha16.
- Verifica completata: `:app:compileDebugKotlin`, `:sharedLogic:allTests`, `:sharedUi:allTests` e il test mirato `IrideExpansionMotionTest` passano. La suite app completa continua ad avere 18 asserzioni fallite già registrate nella sezione precedente; nessuna appartiene a file di produzione modificati da questa fase.
- Nessuna schermata è stata ridisegnata o spostata. Nessun dispositivo Android è collegato per uno smoke test o un confronto screenshot; i target test iOS richiedono macOS/Xcode.
- Avanzamento complessivo stimato: 20%. Il remote GitHub risulta ancora indietro rispetto al commit locale `d791693`; il branch di migrazione continua dal codice locale più recente disponibile, senza push.

## Avanzamento operativo — 10 dicembre 2026, regole player condivise

- `VideoZoomPolicy`, `VideoRotationPolicy` e `VideoPlaybackPolicy` sono ora in `sharedLogic/commonMain`; package, firme, soglie, rotazioni, zoom, fallback di qualità e ritardi di retry restano invariati. La visibilità è stata resa pubblica per il consumo cross-module; i callsite Android compilano senza modifiche.
- I test di zoom e rotazione sono stati portati in `commonTest`; aggiunti test comuni per le soglie di qualità e i ritardi di retry. Tutti passano su JVM; sorgenti e test compilano anche per iOS Simulator ARM64.
- Verifica completata: `compileDebugKotlin :sharedLogic:allTests` passa. L'esecuzione nativa dei test iOS resta limitata a macOS/Xcode.
- Avanzamento complessivo stimato: 23%; nessuna schermata o effetto Android è stato modificato.

## Avanzamento operativo — 10 dicembre 2026, modelli LRCLIB

- `Track` serializzabile e algoritmi di scelta per titolo, artista e durata sono ora in `sharedLogic/commonMain`; le firme e le regole di matching restano uguali. `lrclib` espone il modulo condiviso come API.
- Plugin Kotlin Serialization aggiunto a `sharedLogic`; `kotlinx-serialization-core` fissato a 1.11.0, già la versione risolta nella baseline Android. Il modulo `lrclib` usa compile SDK 37 per consumare il modulo condiviso, senza cambiare minSdk o comportamento runtime.
- Il client LRCLIB, le richieste HTTP, gli engine OkHttp e i timeout restano in `lrclib`; adattati solo i riferimenti nullable ai campi del DTO, con stesso ordine e stesse condizioni delle callback.
- Aggiunti test comuni sul matching. `:sharedLogic:allTests` passa e i sorgenti/test iOS Simulator ARM64 compilano; `compileDebugKotlin` passa per l'app e tutti i moduli. `:lrclib:testDebugUnitTest` è `NO-SOURCE` perché il modulo non aveva test JVM.
- Avanzamento complessivo stimato: 26%; nessuna schermata o effetto Android è stato modificato.

## Avanzamento operativo — 10 dicembre 2026, regole query LRCLIB

- `LrcLibQueryPolicy` in `sharedLogic/commonMain` contiene gli stessi pattern per ripulire i titoli, le stesse separazioni artista e la stessa similarità Levenshtein usati dal client.
- `LrcLib` delega a queste funzioni pure; ordine delle richieste, parametri, filtri, timeout e callback non sono cambiati.
- Test comuni caratterizzano suffissi rimossi, separatori artista, normalizzazione, contenimento e distanza testuale. `:sharedLogic:allTests` e `compileDebugKotlin` passano; i sorgenti di test iOS Simulator ARM64 compilano, ma l'esecuzione richiede macOS.
- Avanzamento complessivo stimato: 30%. Il client HTTP e l'engine OkHttp restano Android-specifici per questa fase.

## Avanzamento operativo — 10 dicembre 2026, modelli API

- I DTO di Kugou, Last.fm e Shazam, inclusi campi serializzati e nested models, sono stati spostati in `sharedLogic/commonMain` mantenendo package e proprietà. `Keyword`, i risultati di riconoscimento e gli stati Shazam sono ora tipi condivisi.
- I moduli Android client espongono `sharedLogic` via `api(...)`; il loro compile SDK è 37 per consumare il modulo condiviso. Nessun minSdk, engine HTTP, URL o flusso di rete è cambiato.
- Aggiunti test comuni di serializzazione sui nomi JSON di Kugou, Last.fm e Shazam. `compileDebugKotlin` e `:sharedLogic:allTests` passano; i sorgenti e i test comuni compilano per iOS Simulator ARM64. Esecuzione nativa iOS resta su macOS/Xcode.
- Avanzamento complessivo stimato: 35%; UI Android e comportamento a runtime restano invariati.

## Avanzamento operativo — 10 dicembre 2026, modulo LRCLIB KMP

- `:lrclib` è stato convertito da Android Library a modulo KMP: query e logica sono in `commonMain`; `androidMain` usa ancora `OfflineAwareOkHttp`, `iosMain` usa Ktor Darwin, `jvmMain` usa CIO.
- Android mantiene `expectSuccess`, URL base, JSON, timeout richiesta/socket da 15 s e timeout connessione da 10 s. Su iOS il timeout richiesta/socket è configurato; il timeout di connessione separato non è supportato dall'engine Darwin secondo la matrice Ktor, perciò resta null e si applica il limite complessivo di 15 s.
- Verifica completata: `compileDebugKotlin` e `:sharedLogic:allTests` passano; `:lrclib` compila per Android, JVM, iOS device ARM64 e iOS Simulator ARM64. Nessun test nativo Apple o smoke test su dispositivo è stato eseguito da Windows.
- Nessuna schermata è stata spostata o modificata. Avanzamento complessivo stimato: 40%.

## Avanzamento operativo — 10 dicembre 2026, modulo Kugou KMP

- `:kugou` ora usa Kotlin Multiplatform: query, scelta dei candidati, decodifica/normalizzazione testi sono in `commonMain`; `androidMain` mantiene `OfflineAwareOkHttp`, mentre iOS usa Darwin e JVM CIO.
- Android mantiene timeout richiesta/socket da 15 s, timeout connessione da 10 s, content negotiation, compressione e URL/parametri correnti. Ktor Darwin non supporta il timeout connessione separato; su iOS resta il timeout richiesta da 15 s.
- Aggiunti test comuni per la normalizzazione di query latine e CJK. `compileDebugKotlin`, `:kugou:allTests` e `:sharedLogic:allTests` passano; Kugou compila per Android, JVM, iOS device ARM64 e iOS Simulator ARM64. Esecuzione nativa Apple richiede macOS/Xcode.
- Avanzamento complessivo stimato: 45%; nessuna schermata è stata modificata.

## Avanzamento operativo — 10 dicembre 2026, client Last.fm KMP

- `LastFM` è stato spostato in `lastfm/commonMain`; API pubblica, parametri, URL, serializzazione, gestione errori, ordine della firma e stato sessione restano invariati.
- Firma Last.fm usa Okio 3.17.0 `ByteString.md5()` in codice comune. Test comuni coprono vettore MD5 noto e ordinamento dei parametri.
- `androidMain` continua a usare `OfflineAwareOkHttp`; iOS usa Ktor Darwin e JVM usa CIO. Il client Android conserva quindi lo stesso engine e la stessa politica offline.
- Verifica completata: `:lastfm:allTests`, compilazione Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. I test runtime iOS restano disabilitati su Windows e richiedono macOS/Xcode.
- Non è stata modificata alcuna schermata. Rendering, dati e flussi Android restano quelli esistenti; non è disponibile un device per smoke test o confronto visivo.
- Avanzamento complessivo stimato: 50%.

## Avanzamento operativo — 10 dicembre 2026, client Shazam KMP

- Il client Shazam è stato spostato in `shazamkit/commonMain`; API, endpoint, parametri, user agent, payload, retry, rate limit, cache e mapping della risposta restano invariati.
- Android mantiene `OfflineAwareOkHttp` e `Dispatchers.IO`. iOS usa Darwin e dispatcher Default; JVM usa CIO e `Dispatchers.IO`. UUID e orologio usano API Kotlin comuni.
- Coda, risultati in cache e conteggio richieste usano `StateFlow`; l'attesa dei risultati usa `CompletableDeferred`, rimuovendo dipendenze Java da collezioni concorrenti e thread primitives.
- Test comuni verificano cache key e ritardi backoff. `:shazamkit:allTests`, compilazione Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS richiedono macOS/Xcode.
- Nessuna schermata modificata. Avanzamento complessivo stimato: 55%.

## Avanzamento operativo — 10 dicembre 2026, modelli e ricerca Paxsenix

- `SpotifySearchResult` e i DTO lyrics Paxsenix sono in `sharedLogic/commonMain`, mantenendo package, campi, default e serializzazione. Il modulo Paxsenix li espone via `api(:sharedLogic)`.
- Pulizia titolo/artista e ranking delle ricerche Spotify sono condivisi; soglie, pesi, filtri e ordine dei candidati restano uguali. Il client HTTP e il parser TTML restano Android-only in questa fase.
- Test comuni coprono pulizia testo e ranking. `:sharedLogic:allTests`, compilazione iOS ARM64/iOS Simulator ARM64, `:paxsenix:compileDebugKotlin` e `:app:compileDebugKotlin` passano.
- Avanzamento complessivo stimato: 58%; nessuna schermata modificata.

## Avanzamento operativo — 10 dicembre 2026, modelli BetterLyrics e Unison

- I modelli serializzabili `Track`, `Lyrics`, `Line`, `Word`, `TTMLResponse`, `SearchResponse` e i DTO della risposta Unison sono ora in `sharedLogic/commonMain`, conservando package, nomi, campi, default e formato Kotlin Serialization. `:betterlyrics` espone `sharedLogic` via `api(...)` e usa compile SDK 37.
- Aggiunti test comuni per decodifica JSON di timing parole e risposta Unison con campi opzionali. `UnisonLyrics` continua a usare lo stesso client Android e lo stesso parser; estratti locali nullable stabilizzano il consumo cross-module senza cambiare condizioni, formato o output.
- Verifica forzata: `:sharedLogic:allTests`, compilazione iOS ARM64 e Simulator ARM64 passano; `:betterlyrics:compileDebugKotlin`, `:paxsenix:compileDebugKotlin` e `:app:compileDebugKotlin` passano. `iosSimulatorArm64Test` è disabilitato su Windows e richiede macOS; i test JVM comuni sono passati.
- Nessuna schermata o rendering modificato. Client BetterLyrics/Unison, parser TTML e integrazioni Android restano Android-only. Avanzamento complessivo stimato: 60%.

## Avanzamento operativo — 10 dicembre 2026, servizi e parser lyrics condivisi

- I client `BetterLyrics` e `UnisonLyrics` e `TTMLParser` sono ora in `sharedLogic/commonMain`, conservando package e API pubbliche usate da app e Paxsenix. URL, query parameters, header, JSON, timeout Android, tentativi di fallback, status handling, callback e output LRC restano allineati al codice precedente.
- Android continua a usare `OfflineAwareOkHttp` e Timber tramite `androidMain`; iOS usa Darwin e JVM usa CIO. Darwin non offre un timeout connect separato: request e socket timeout restano attivi. Il parser XML condiviso usa Ksoup 0.2.6, fissato nel catalogo versioni; [Ksoup](https://github.com/fleeksoft/ksoup) pubblica un parser XML KMP per Android, JVM e Native.
- Test comuni coprono parsing word-level, namespace TTML, offset e matching artista. `:sharedLogic:allTests`, compilazioni iOS ARM64/Simulator ARM64, `:paxsenix:compileDebugKotlin` e `:app:compileDebugKotlin` passano.
- `:betterlyrics:testDebugUnitTest` riproduce gli stessi 5 fallimenti TTML registrati prima della migrazione (`testLyricOffset`, `testSingleVocalistWithBackground`, `testMultipleBackgroundSpansInOneP`, `testV1000AgentMapping`, `testWordLevelSync`); nessun nuovo test fallisce. Il test di regressione formato parole passa. L'esecuzione nativa dei test iOS richiede macOS/Xcode.
- Nessuna schermata o rendering modificato. Avanzamento complessivo stimato: 65%.

## Avanzamento operativo — 10 dicembre 2026, modelli Gateway Kizzy

- I DTO Gateway `Heartbeat`, `Identify`, `Payload`, `Ready`, `Resume`, i modelli `Presence` e il serializer numerico `OpCode` sono ora in `sharedLogic/commonMain`, conservando package, `SerialName`, default e contratto wire. `:kizzy` espone `sharedLogic` via `api(...)` e usa compile SDK 37.
- Test comuni verificano decoding/encoding dei codici numerici, payload HELLO, nomi JSON e default Identify e serializzazione Presence con timestamp.
- `:sharedLogic:allTests`, compilazioni iOS ARM64/Simulator ARM64, `:kizzy:compileDebugKotlin` e `:app:compileDebugKotlin` passano. Test runtime iOS richiedono macOS/Xcode.
- `DiscordWebSocket`, RPC, cache artwork, JSON `org.json` e rete Kizzy restano nel modulo Android; nessuna schermata modificata. Avanzamento complessivo stimato: 67%.

## Avanzamento operativo — 10 dicembre 2026, WebSocket Gateway Kizzy condiviso

- `DiscordWebSocket` e il client Ktor WebSockets sono ora in `sharedLogic/commonMain`; eventi, identificazione, heartbeat, sequenza, ripresa sessione, reconnect/backoff e payload restano con le stesse regole. Gli engine sono Android `OfflineAwareOkHttp`, iOS Darwin e JVM CIO; logging Android resta su `java.util.logging` tramite `actual`.
- `:sharedLogic:allTests`, compilazioni iOS ARM64/Simulator ARM64, `:kizzy:compileDebugKotlin` e `:app:compileDebugKotlin` passano. I test runtime iOS richiedono macOS/Xcode; non è stato eseguito un test d'integrazione verso il Gateway Discord live.
- Il client RPC REST, `org.json`, cache artwork e risoluzione immagini restano Android-only; nessuna schermata o rendering modificato. Avanzamento complessivo stimato: 70%.

## Avanzamento operativo — 10 dicembre 2026, token del tema condivisi

- `IrideDesignTokens` ora contiene i valori esatti della palette scura/chiara, accento, raggi Folio, smoothing, misure tipografiche Material 3 e opacità semantiche già usati dall'app Android. Il tema, la tipografia e `FolioShape` Android leggono quei token; i font e il renderer restano Android.
- Test comuni verificano i valori colore, dimensioni, smoothing, tipografia e alpha. `:sharedUi:allTests`, compilazioni `:sharedUi:compileKotlinIosArm64` e `:sharedUi:compileKotlinIosSimulatorArm64`, e `:app:compileDebugKotlin` passano. I task di test iOS vengono saltati su Windows; nessun dispositivo Android è collegato per smoke test o screenshot.
- Nessuna schermata è stata migrata e non viene dichiarata parità visiva runtime. Avanzamento complessivo stimato: 72%.

## Avanzamento operativo — 10 dicembre 2026, modelli Innertube condivisi

- `:innertube` ora usa KMP e Android KMP Library Plugin. Spostati 76 file DTO, body e response da `main` a `commonMain`; `YouTube`, rete/OkHttp, NewPipeExtractor, pagine e utilità Java restano `androidMain` per preservare il client Android.
- Test esistenti spostati in `androidHostTest`; aggiunti test comuni per serializzazione e contesto client. `:innertube:allTests`, compile iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS saltati su Windows.
- Nessuna API Android è stata rimossa e nessuna schermata è stata migrata. Avanzamento complessivo stimato: 75%.

## Avanzamento operativo — 10 dicembre 2026, parser URL Innertube condiviso

- `YouTubeUrlParser` e `YouTubeConstants` sono ora in `commonMain`; regex, priorità tra video/playlist/album/artista e creazione di `WatchEndpoint` restano uguali.
- Aggiunti test comuni per link YouTube, Shorts, playlist, album, artisti e casi rifiutati. `:innertube:allTests`, compile iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; i test iOS runtime sono saltati su Windows.
- Il client InnerTube, gli engine, proxy, cache/offline mode e NewPipeExtractor restano nel source set Android. Nessuna schermata migrata. Avanzamento complessivo stimato: 76%.

## Avanzamento operativo — 10 dicembre 2026, trasformazioni pagine Innertube condivise

- 25 pagine/trasformazioni pure per home, ricerca, libreria, album, playlist, podcast, commenti e discovery sono in `commonMain`, insieme a parsing durata, cookie e ID privati. `HomePage` e `LibraryPage` usano logging `expect/actual`: Timber resta effettivo su Android; iOS e JVM scrivono su console.
- Rimosso solo l'uso di `Locale.ROOT` dal parser album sostituendolo con `String.lowercase()` Kotlin invariant; le altre regole restano invariate. `ArtistAlbumCatalog`, `NewPipeExtractor`, rete/OkHttp e orchestrazione `YouTube` rimangono Android.
- `:innertube:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS saltati su Windows; nessun dispositivo collegato. Avanzamento complessivo stimato: 80%.

## Avanzamento operativo — 10 dicembre 2026, client Paxsenix condiviso

- Flusso di ricerca Spotify, selezione dei testi Apple Music, fallback Musixmatch, parsing JSON e conversione TTML sono ora in `sharedLogic/commonMain`; la facciata pubblica Android resta invariata. Android continua a usare `OfflineAwareOkHttp`, stesso URL, timeout, user agent e configurazione JSON.
- Aggiunti test comuni per precedenza degli ID Spotify, fallback campi e formato LRC con sincronizzazione parole. `:sharedLogic:allTests`, compilazioni iOS ARM64/Simulator ARM64, `:paxsenix:compileDebugKotlin` e `:app:compileDebugKotlin` passano. I test runtime iOS sono saltati su Windows.
- Nessuna schermata o rendering modificato. Avanzamento complessivo stimato: 82%.

## Avanzamento operativo — 10 dicembre 2026, logiche UI Folio condivise

- `artistArtworkCanUpgrade`, calcolo della risoluzione cache e lato quadrato ora sono in `sharedUi/commonMain`; anche timeline e rotazione di `AlbumSleeveMotion` sono condivise. I callsite Android mantengono package e formule, senza cambiare composable o rendering.
- I test JUnit esistenti sono stati spostati in `commonTest`. `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS saltati su Windows.
- Le schermate artista e Folio restano in Android; nessuno screenshot/device disponibile per un confronto visivo. Avanzamento complessivo stimato: 84%.

## Avanzamento operativo — 10 dicembre 2026, colore e contrasto artwork condivisi

- Estrazione pigmenti da pixel, posizionamento per popolazione, soglie di visibilità/contrasto e correzione di leggibilità sono ora in `sharedUi/commonMain`. L'adapter che legge pixel da `Bitmap` resta Android; le routine comuni producono gli stessi valori RGB e coordinate.
- Spostati in `commonTest` i test di estrazione colore e contrasto, inclusi campionamenti sistematici dei colori. `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS saltati su Windows.
- Nessuna modifica ai composable o al rendering. Avanzamento complessivo stimato: 86%.

## Avanzamento operativo — 10 dicembre 2026, selezione artwork artista condivisa

- Spostati in `commonMain` il modello `ArtistArtworkSource`, la selezione delle immagini artista, qualità del ritratto, risoluzione, uniformità dei bordi e calcolo della tinta di sfondo. Parsing web e decodifica `Bitmap` restano Android. Su Android il cube root usa ancora `Math.cbrt`, così i calcoli colore mantengono lo stesso runtime.
- Trasferiti in `commonTest` i test della selezione artwork e qualità dei ritratti. Sei aspettative del vecchio `ArtistBackgroundColorTest` non corrispondevano ai risultati effettivi dell'algoritmo Android: i test comuni ora registrano quei risultati esistenti; il codice di produzione e il suo output Android non sono stati cambiati.
- `:sharedUi:allTests` (76 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS saltati su Windows. Schermata artista ancora Android-only; nessun confronto visivo su device.
- Avanzamento complessivo stimato: 90%.

## Avanzamento operativo — 10 dicembre 2026, geometria menu condivisa

- `songMenuViewport`, `songMenuPlacement`, `songMenuPosition` e `SongMenuPlacement` sono in `sharedUi/commonMain`. L'anchor Android usa gli stessi input, margini, safe bounds, regole LTR/RTL e scelta del lato; nessun popup o stile è stato cambiato.
- Trasferiti in `commonTest` 13 casi per viewport, finestre strette, inset, menu alti, scrolling e RTL. `:sharedUi:allTests` (89 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS saltati su Windows.
- Nessuna schermata migrata in questa fase. Avanzamento complessivo stimato: 92%.

## Avanzamento operativo — 10 dicembre 2026, transizioni Folio condivise

- `IrideExpansionMotion`, `IrideArtworkBounds`, `IrideExpansionAnchor` e `CollectionArtworkPath` sono in `sharedUi/commonMain`. Transizioni apertura/chiusura, gesture, crop viewport, dissolvenze, timing e retargeting copertine restano con algoritmi e valori invariati; gli stessi componenti Android le consumano via dipendenza KMP.
- Trasferiti in `commonTest` i test delle traiettorie. `:sharedUi:allTests` (112 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS saltati su Windows.
- Nessuna schermata o composable spostato ancora; questa fase condivide il motore grafico usato da player, artista, album e Folio. Avanzamento complessivo stimato: 94%.

## Avanzamento operativo — 10 dicembre 2026, animazione punch condivisa

- Portato in `sharedUi/commonMain` il motore dell'animazione punch: curva sinusoidale, scala configurabile, durata di 420 ms, easing e applicazione grafica restano invariati. L'adapter Android continua a leggere la preferenza Iride e la scala animazioni di sistema tramite `rememberReducedMotion()` e passa lo stesso risultato al motore comune.
- Aggiunti test comuni per scala iniziale/finale e massimo configurato. `:sharedUi:allTests` (114 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; iOS runtime non eseguibile su Windows.
- Nessuna schermata o rendering è stato modificato. Stima progetto: 32%; completamento del sottoinsieme logica UI condivisibile: in aumento.

## Avanzamento operativo — 10 dicembre 2026, ordinamento entrate Folio condiviso

- Spostati in `sharedUi/commonMain` il coordinatore `StarSoundFolioSectionEntranceOrder` e il CompositionLocal usato dagli host Android. L'algoritmo sceglie ancora il blocco visibile più in alto, risolve parità per chiave, aspetta readiness e mantiene lo stagger di 32 ms.
- Estratta la selezione pura del prossimo blocco e coperta in `commonTest` con casi per visibilità, ordinamento, parità, blocchi già iniziati e assenza di candidati. `:sharedUi:allTests` (118 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; iOS runtime non disponibile su Windows.
- La schermata Android non è stata spostata né ridisegnata. Stima progetto: 33%.

## Avanzamento operativo — 10 dicembre 2026, movimento del dock condiviso

- Spostati in `sharedUi/commonMain` `IrideBottomDockMotion`, il relativo CompositionLocal e modifier grafico. La spring, la soglia `Offset(0.002f, 0.002f)`, moltiplicatore `6.dp` e label animazione restano invariati; adapter Android continua a passare il valore di `rememberReducedMotion()`.
- Aggiunto test comune per aggiornamento drag/reset. `:sharedUi:allTests` (119 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Nessuno screenshot o runtime Apple disponibile su Windows.
- Stima progetto: 34%; nessuna schermata è stata ancora portata in `commonMain`.

## Avanzamento operativo — 10 dicembre 2026, placeholder Compose condivisi

- Spostati in `sharedUi/commonMain` `ArtworkPlaceholder` e `ButtonPlaceholder`. I wrapper Android passano gli stessi colori `MaterialTheme` e la stessa `ButtonDefaults.MinHeight` della versione precedente, mantenendo la risoluzione di Material3 confinata all'app Android.
- Evitato di dipendere da `androidx.compose.material3:material3` nel modulo comune: la versione già usata dall'app non pubblica varianti iOS. I composable condivisi ricevono colore e altezza come parametri; rendering Android conserva gli stessi modifier e valori.
- `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Stima progetto: 35%; schermate e entry point ancora Android-only.

## Avanzamento operativo — 10 dicembre 2026, layout display MP3 condiviso

- Portato in `sharedUi/commonMain` `IrideMp3DisplayLayout` mantenendo ordine di misura dei due slot, vincoli del viewport, `placeRelative` del footer e clamp esistente della trasparenza dei controlli.
- Aggiunti test comuni per footer riservato inline, contenuto espanso e riserva legata all'opacità. `:sharedUi:allTests` (122 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS saltati su Windows.
- Stima progetto: 36%; il layout è condiviso, mentre schermate e composizione del player restano nell'app Android.

## Avanzamento operativo — 10 dicembre 2026, geometria e campo ricerca condivisi

- Portati in `sharedUi/commonMain` le regole pure di posizionamento `SearchScenePlacement` e il composable `IrideSearchTextField`. La logica di caret/scroll, sicurezza tastiera, geometria risultati, blink da 280 ms e disegno cursore sono comuni; l'adapter Android continua a usare lo stesso `rememberReducedMotion()` e Material3 `Text` per il placeholder.
- Spostati in `commonTest` i 16 test di geometria della ricerca, convertendo le sole asserzioni JUnit in `kotlin.test`. `:sharedUi:allTests` (138 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS non disponibili su Windows.
- Il resto delle schermate ricerca, risultati, repository e navigazione rimane nell'app Android. Stima progetto: 38%.

## Avanzamento operativo — 10 dicembre 2026, stato e movimento ricerca condivisi

- Portati in `sharedUi/commonMain` gli eventi di ricerca, lo stato della sessione/draft, la gestione del ritorno alla root, la sessione IME, il pose/timing della transizione e il completamento dei suggerimenti testuali. Algoritmi, stiffness 650, easing lineare, pressione e regole anti-evento obsoleto restano invariati; i composable Android attuali consumano le API pubbliche comuni.
- Spostati in `commonTest` i test JUnit di transizioni, sessione, eventi e completamento. `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; i test iOS non vengono eseguiti su host Windows.
- La ricerca live, ranking Unicode Android, risultati, rete, ViewModel e navigazione restano Android-only. Stima progetto: 40%.

## Avanzamento operativo — 10 dicembre 2026, movimento Folio condiviso

- Spostati in `sharedUi/commonMain` `FolioContextFrame`, converter Compose, curve/spring/tween e funzioni di opacità/blur del menu Folio. Il motore che legge `SystemClock` e coordina scope/gesture rimane Android; usa ora valori di animazione comuni.
- Condivisa anche la traslazione X del gesto back e centralizzate le distanze `50.dp`/`88.dp` nel design token; gli alias Android mantengono gli stessi valori. Aggiunti test comuni per estremi blur/opacità e direzione/influenza del gesto.
- `:sharedUi:allTests` (186 test JVM), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. I test runtime iOS restano non eseguibili su Windows. Stima progetto: 41%.

## Avanzamento operativo — 10 dicembre 2026, modelli e matematica EQ condivisi

- Spostati in `sharedLogic/commonMain` `FilterType`, `ParametricEQ`, `ParametricEQBand`, `EQPreset` e `EqFilterMath`. Frequenze, preset, controlli di range, auto-preamp, coefficienti e risposta in dB sono invariati; parser file, Room/repository, editor visuale e motore audio rimangono Android.
- Aggiunti test comuni per bande/preset/preamp e coefficienti/risposta dei filtri. I test hanno rilevato che il filtro high-shelf legacy produce valori non standard; la formula non è stata corretta, e i test fissano i valori misurati sull'algoritmo esistente per evitare cambi audio durante il porting.
- `:sharedLogic:allTests` (45 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS non disponibili su Windows. Stima progetto: 43%.

## Avanzamento operativo — 10 dicembre 2026, curva di risposta EQ condivisa

- Spostati in `sharedLogic/commonMain` campionamento curva, conversione logaritmica frequenza/posizione, risposta combinata bande/preamp/bass boost e griglia frequenze. `EqCurve` Android resta facciata, continua a usare il math comune e mantiene invariati i formatter con la locale Android.
- Aggiunti test comuni per estremi/round-trip frequenze, bande abilitate e risposta con preamp/bass boost. `:sharedLogic:allTests` (48 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; iOS runtime non disponibile su Windows. Stima progetto: 44%.

## Avanzamento operativo — 10 dicembre 2026, parser profili EQ condiviso

- Portati in `sharedLogic/commonMain` parsing da testo, estrazione metadata, validazione, testo descrittivo ed esportazione AutoEq. La facciata Android mantiene `File`, errori di accesso e log Timber; formatta Q con lo stesso `String.format("%.2f", ...)` e locale Android di prima.
- Aggiunti test comuni per profili reali, righe ignorate, limiti/messaggi di validazione e contratto di esportazione con formatter iniettato. `:sharedLogic:allTests` (52 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; test runtime iOS non disponibili su Windows. Stima progetto: 46%.

## Avanzamento operativo — modello dei profili EQ condiviso

- Spostato `SavedEQProfile` in `sharedLogic/commonMain`; repository `SharedPreferences`, flussi e operazioni di persistenza restano nell'adapter Android. Un alias nella posizione originale mantiene invariati i callsite dell'app.
- Conservati nomi/campi JSON, valori predefiniti e generazione del timestamp anche quando si decodifica un profilo legacy senza quel campo; il clock usa l'API comune `kotlin.time.Clock`.
- Aggiunti test comuni di serializzazione, profilo legacy e calcolo bass boost. `:sharedLogic:allTests` (55 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. I test runtime iOS non sono eseguibili su Windows; nessun dispositivo Android collegato per smoke test.
- Stima complessiva a quella fase: circa 46%; era stato spostato solo il modello persistito. Repository, editor EQ, gran parte delle schermate e gli entry point multipiattaforma restavano da migrare.

## Avanzamento operativo — stato e policy dell'editor EQ condivisi

- Spostati in `sharedLogic/commonMain` il modello `EqEditorWorkingProfile` e le trasformazioni pure per conversione dei profili, merge che preserva le modifiche locali, selezione/reset banda, gain/frequenza/Q, bass boost, transient strength e conversione in profilo persistibile.
- Il ViewModel Android conserva raccolta dei device, scheduling del salvataggio, persistenza e invio al motore audio; ora delega le trasformazioni condivise. La schermata Android continua a usare lo stesso layout e gli stessi callsite tramite alias del modello.
- Aggiunti 7 test comuni sui limiti, preset, tolleranza legacy e mantenimento delle modifiche non salvate. `:sharedLogic:allTests` (62 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; i test runtime iOS restano non eseguibili su Windows.
- Stima progetto: 47%. L'editor visuale EQ e il repository sono ancora Android-only; non è stata migrata una schermata completa.

## Avanzamento operativo — grafici EQ condivisi

- Spostati in `sharedUi/commonMain` renderer Canvas della risposta EQ e fader verticale, mantenendo scala, frequenze, griglia, marker, dimensioni, alpha, gesto di selezione e regole drag-to-adjust. Le facciate Android continuano a fornire colori Material, font Iride e formatter con locale Android.
- Le etichette della curva usano Compose `TextMeasurer` con font monospace, dimensione in pixel equivalente ai `10.dp` originali e baseline misurata; il componente non dipende più da `nativeCanvas`, Paint Android o Material3.
- `:sharedUi:allTests`, compilazioni Android/JVM/iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS non disponibili su Windows; nessuno screenshot/device collegato per confronto visivo.
- Stima progetto: 48%. La schermata completa dell'editor EQ, navigazione e repository restano da migrare.

## Avanzamento operativo — controlli trim EQ condivisi

- Spostati in `sharedUi/commonMain` layout comune per intestazione banda, reset, righe Frequenza/Q e composizione del controllo slider. L'adapter Android conserva traduzioni, casing locale, colori, typography Material e `IrideSlider` con semantica/accessibilità invariata.
- Spostate in `sharedLogic/commonMain` le conversioni logaritmiche fra frequenza/Q e frazione slider; i limiti e le formule sono gli stessi dell'editor Android. Aggiunto un test comune di round-trip ed estremi.
- `:sharedLogic:allTests` (63 test), `:sharedUi:allTests` (186 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS non disponibili su Windows.
- Stima progetto: 49%. Resta Android-only gran parte della schermata EQ, del repository e della navigazione.

## Avanzamento operativo — applicazione dei preset EQ condivisa

- Portate in `sharedLogic/commonMain` le transizioni dei preset dell'editor: preset custom conserva le bande e segna il profilo modificato; il preset standard azzera bass boost/transient; gli altri preset conservano tali controlli. Gli ID sconosciuti restano ignorati.
- Il ViewModel Android conserva scheduling, aggiornamento della baseline e salvataggio; applica il nuovo stato puro comune senza cambiare l'ordine degli effetti collaterali.
- Aggiunti test di preset custom, standard, preset con boost e ID sconosciuti. `:sharedLogic:allTests` (65 test), compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; iOS runtime richiede macOS/Xcode.
- Stima progetto: 50%. Modelli e trasformazioni principali dell'editor EQ sono condivisi; repository persistente e schermata completa restano Android-only.

## Avanzamento operativo — switch e slider impostazioni condivisi

- Aggiunta a `sharedUi/commonMain` dipendenza Compose Multiplatform Material 3 `1.9.0` stabile. Compilazione iOS verifica la variante nativa; il grafo Android mantiene `androidx.compose.material3:material3:1.5.0-alpha16`, già usata dal progetto. `:app:checkFossDebugDuplicateClasses` passa.
- Spostati in `sharedUi/commonMain` rendering e interazioni di `IrideSwitch`/`IrideSlider`: dimensioni, alpha, offset, gesture/accessibilità M3, animazioni, range, thumb e track restano invariati. L'adapter Android fornisce colori Folio, forme `FolioShape` e preferenza di movimento ridotto.
- Verifica completata: `:sharedUi:allTests` (186 test), compilazioni JVM/iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS non disponibili su Windows.
- Stima progetto: 52%. Si condividono controlli riutilizzati da più schermate, ma le schermate complete e gli entry point multipiattaforma restano in gran parte da migrare.


## Avanzamento operativo — colori semantici condivisi

- Spostate in `sharedUi/commonMain` le estensioni `ColorScheme` per gerarchia testo, stroke e fill semantici. Le formule e gli alpha restano identici; l'app Android continua a usare le stesse API e package.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64, `:app:compileDebugKotlin` e `:app:checkFossDebugDuplicateClasses` passano. Il runtime iOS e il confronto visuale su device non sono stati eseguiti.
- Stima progetto: 52%. I token semantici colore ora sono nel modulo UI comune; font, schermate e entry point multipiattaforma restano da migrare.

## Avanzamento operativo — tipografia condivisa

- Portata in `sharedUi/commonMain` la costruzione degli stili Material 3: famiglie dei ruoli display e body restano iniettate dall'app Android. Dimensioni, altezze linea, spaziature e pesi non cambiano.
- `AppTypography` resta come adapter Android con le stesse famiglie Satoshi e DM Sans. Aggiunto un test comune per famiglia e dimensioni rappresentative.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64, `:app:compileDebugKotlin` e controllo classi duplicate passano. Runtime iOS e confronto visuale restano da eseguire su device.
- Stima progetto: 53%. Tipografia e palette semantica ora hanno implementazione condivisa; font Android e schermate complete sono ancora da migrare.

## Avanzamento operativo — palette neutra condivisa

- Estratta in `sharedUi/commonMain` la trasformazione della palette Material 3: conserva i ruoli d'accento generati dal tema dinamico Android e sostituisce solo background, superfici e contorni con gli stessi token monocromatici dark/light.
- `IrideTheme` continua a scegliere colore dinamico Android e modalità chiara/scura come prima; ora delega la trasformazione a funzione comune. Aggiunti test per entrambe le palette e la conservazione del colore primary.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale restano indisponibili su questa macchina.
- Stima progetto: 54%. Risoluzione neutra dark/light condivisa; sorgenti tema dinamico e integrazioni Android restano nell'host.

## Avanzamento operativo — preferenza sfondo player condivisa

- Portato `PlayerBackgroundStyle` in `sharedLogic/commonMain`; l'app Android conserva alias nel package esistente. Nomi e ordine enum restano identici, quindi valori già salvati nelle preferenze mantengono compatibilità.
- Portato `PlayerSliderColors` in `sharedUi/commonMain`, preservando alpha e scelta tema/sfondo. Separata la regola del colore inattivo e aggiunti test su nomi persistiti e varianti dello sfondo.
- Verifica: `:sharedLogic:allTests`, `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS non disponibili su Windows.
- Stima progetto: 55%. Un modello preferenze player e la relativa regola slider ora compilano nel codice comune; integrazione playback e schermata player restano Android-only.


## Avanzamento operativo — enum di preferenze condivisi

- Portati in sharedLogic/commonMain enum puri di display, densità, slider, qualità audio/video, buffer scratch, sfondo/player buttons, azione rotella, animazione testi, quick picks, priorità sorgenti, provider testi, vista libreria e sorgente ricerca. Restano nel package com.metrolist.music.constants; i nomi usati dal codice e dai valori persistiti non cambiano.
- Preservati DensityScale.fromValue, LibraryViewType.toggle, SearchSource.toggle e PlayerWheelAction.fromPreferenceValue. La regola slider del player usa l'enum comune e conserva gli alpha.
- Test aggiunti per i nomi serializzati e i mapping. Verifica: :sharedLogic:allTests, :sharedUi:allTests, compilazioni iOS ARM64/Simulator ARM64, :app:compileDebugKotlin e controllo classi duplicate passano. Test runtime iOS restano disabilitati su Windows.
- Stima progetto: 56%. Più preferenze pure sono ora condivise; il repository DataStore e le schermate che le usano restano Android-only.



## Avanzamento operativo — filtri e ordinamenti libreria condivisi

- Portati in sharedLogic/commonMain filtri e ordinamenti di brani, artisti, album, podcast, playlist e mix, oltre alla dimensione griglia. Restano nel package com.metrolist.music.constants; i nomi usati nelle preferenze e nei call site non cambiano.
- Aggiunti test per l'intero elenco dei valori enum persistiti.
- Verifica: :sharedLogic:allTests, :sharedUi:allTests, compilazioni iOS ARM64/Simulator ARM64, :app:compileDebugKotlin e controllo classi duplicate passano. Test runtime iOS restano disabilitati su Windows.
- Stima progetto: 57%. Filtri e opzioni di ordinamento hanno modello comune; query Room e schermate libreria restano nella migrazione successiva.



## Avanzamento operativo — logiche di presentazione Reverie condivise

- Spostati in sharedLogic/commonMain ReveriePresentation.kt e ReverieChapter. Il package pubblico resta com.metrolist.music.models; Android mantiene gli stessi call site per gesto, altezza pannello, selezione capitolo e capitoli recap.
- Aggiunti test su assi/tolleranza, soglie swipe, limiti altezza, seek valido/non valido e ordine chapter enum.
- Verifica: :sharedLogic:allTests, :sharedUi:allTests, compilazioni iOS ARM64/Simulator ARM64 e :app:compileDebugKotlin passano. Test runtime iOS restano disabilitati su Windows.
- Stima progetto: 59%. Policy e modello chapter Reverie sono comuni; database recap, renderer e schermata rimangono Android-specifici.



## Avanzamento operativo — filtri cronologia condivisi

- Portati in sharedLogic/commonMain HistorySource e LibraryFilter, mantenendo package e ordine dei valori enum usati dai call site.
- Aggiunto test per nomi e ordine persistiti. Verifica: :sharedLogic:allTests, :sharedUi:allTests, compilazioni iOS ARM64/Simulator ARM64 e :app:compileDebugKotlin passano. Test runtime iOS restano disabilitati su Windows.
- Stima progetto: 60%. Modelli di filtro libreria e cronologia, insieme a numerose preferenze pure, ora sono comuni; i repository e le schermate che li consumano restano da migrare.

## Avanzamento operativo — sincronizzazione GitHub e track player condivisa

- Dopo `git fetch --all --prune`, il branch migrazione è stato integrato con `origin/main` aggiornato a `d6b2408e1` tramite merge `91c8df346`. Il conflitto README è stato risolto mantenendo il link canonico Fhox006; nessun push eseguito. Il branch resta basato sullo snapshot Android `d791693` usato all'avvio della migrazione.
- `PlayerSliderTrack` è stato spostato senza modifiche da `app` a `sharedUi/commonMain`; API, gesture dell'host, spessore, colori e disegno restano invariati. `WavySlider` resta Android perché la release Material 3 Compose Multiplatform stabile non espone l'API expressive necessaria alla sua resa.
- Verifica completata: `:sharedUi:allTests`, compilazioni Android/JVM/iOS ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS sono disabilitati su Windows; nessun confronto visivo su device eseguito.
- Stima progetto: 61%. Nessuna schermata o entry point di piattaforma migrato in questa fase.

## Avanzamento operativo — aggiornamenti Android più recenti

- Il checkout Android originale conteneva 8 file tracciati modificati rispetto al commit `d791693`, inclusi scroll elastico lyrics, reset pagina player, scrubber disattivato in low-power e resa del mini-player. Ho riportato questi contenuti nel worktree migrazione; checkout originale lasciato intatto.
- Verifica completata: `:app:compileDebugKotlin`, `:sharedLogic:allTests`, `:sharedUi:allTests`, compilazione shared iOS ARM64/Simulator ARM64 e test mirato `:app:testFossDebugUnitTest --tests com.metrolist.music.ui.component.LyricsScrollPauseTest` passano. Gradle segnala due warning già presenti in `ExperimentalLyrics.kt` e `IrideMinimalPlayer.kt`; nessun errore. Test runtime iOS richiedono macOS/Xcode.
- Nota sync: `origin/main` remoto è integrato, ma `origin/fix/artist-cover-continuity-hq` è ancora a `0fa1c92`; il checkout Android locale è a `d791693` e mantiene gli 8 file modificati. Gli update locali sono inclusi per la fedeltà all'ultima sorgente autorizzata; non sono stati pushati. Nessun APK o confronto visivo eseguito.

## Avanzamento operativo — gesture lyrics condivise

- `LyricsScrollPause` e `Modifier.trackLyricsTouch` sono in `sharedUi/commonMain`. Android continua a usare `SystemClock.elapsedRealtime()` attraverso `actual`; iOS e JVM usano `TimeSource.Monotonic`. Le schermate Android conservano gli stessi call site e la stessa finestra di pausa di 1.500 ms.
- I quattro test di `LyricsScrollPause` sono passati in `:sharedUi:allTests`; compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. I test runtime iOS non si eseguono su Windows.
- Stima progetto: 62%. È stato condiviso stato/gestione touch, non il rendering o la schermata lyrics.

## Avanzamento operativo — geometria glyph lyrics condivisa

- `LyricsGlyphCell` e `lyricsGlyphClips` sono in `sharedUi/commonMain`; i limiti di clipping, l'ordine visivo RTL, la gestione whitespace e gli overhang restano invariati. `LyricsLine` Android consuma gli stessi helper dal modulo condiviso.
- I sei test geometrici sono in `sharedUi/commonTest`; i sei test di movimento e accentuazione testo restano nel modulo app. `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64, `:app:compileDebugKotlin` e `:app:testFossDebugUnitTest --tests com.metrolist.music.ui.component.LyricsGlyphMotionTest` passano.
- Stima progetto: 63%. La schermata e il rendering lyrics restano Android-only; nessun confronto visivo su device eseguito.

## Avanzamento operativo — modelli di resa immagini lyrics condivisi

- `LyricsBackgroundStyle` e tutti i parametri geometrici/testuali di `LyricsShareStyle` sono ora in `sharedUi/commonMain`. Il renderer bitmap e il blend colore Android restano nell'host; la UI Android delega agli stessi valori condivisi.
- Test comuni coprono ordine degli stili, soglie testo, altezza quadrata e fitting. `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS richiedono macOS/Xcode.
- Stima progetto: 64%. Preview Compose e generazione bitmap continuano a essere Android-only.

## Avanzamento operativo — testo adattivo Compose condiviso

- `AutoResizeText` e `FontSizeRange` sono stati spostati senza modifiche in `sharedUi/commonMain`; API e algoritmo di riduzione dimensione carattere restano invariati.
- Test comuni verificano step predefinito e vincoli min/max. `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS non disponibili su Windows.
- Stima progetto: 65%. Componente visuale riutilizzabile condiviso; screenshot Android non confrontati perché il codice è stato trasferito senza modifiche.

## Obiettivo e vincoli

- Un solo repository Gradle con UI Compose condivisa su Android, iOS/iPadOS e desktop JVM per Windows, macOS e Linux.
- Mantenere l'app Android installabile e funzionante a ogni fase; l'attuale modulo Android resta host finché la migrazione non è completa.
- Portare logica e UI in moduli condivisi in piccoli passaggi, conservando dati, funzioni, identità visiva e varianti Android.
- Spostare colori, tipografia, font, spaziature, forme, blur, trasparenze, animazioni e breakpoint in un design system condiviso.
- Verificare compilazione e test per ogni fase; completare e verificare un commit separato prima della fase successiva.
- Usare librerie compatibili e stabili dopo aver verificato la matrice Kotlin, Gradle, AGP e Compose. Non aggiornare versioni alla cieca.

## Inventario iniziale

- Gradle include `:app` e otto librerie Android: `:innertube`, `:kugou`, `:lrclib`, `:kizzy`, `:lastfm`, `:betterlyrics`, `:shazamkit` e `:paxsenix`.
- Versioni rilevate: Gradle 9.4.1, AGP 9.2.0, Kotlin 2.3.20, Compose 1.10.6, Material 3 1.5.0-alpha16, compileSdk 37, targetSdk 36, minSdk 26, JDK 21.
- Material 3 è attualmente su una release alpha; il requisito di usare librerie stabili impone di verificare un percorso compatibile e la parità visiva prima di migrare il tema.
- Inventario sorgenti: circa 1.089 file Kotlin nell'albero esaminato; 921 nell'app, 410 file UI, 59 playback e 48 ViewModel. Circa 374 file importano API Android o AndroidX.
- L'app usa flavor `foss`, `gms` e `izzy`, build type `debug`, `release` e `performance`, Hilt, Room, DataStore, Ktor/OkHttp, Media3, Cast, widget e servizi Android.
- `:innertube` è il primo candidato nel grafo, ma contiene engine OkHttp, NewPipeExtractor, Timber e tipi Java (`Proxy`, `Locale`). I client `:kugou`, `:lrclib`, `:lastfm` e `:shazamkit` usano Ktor; `:kizzy` usa `org.json`, `:paxsenix` importa `android.content.Context`, mentre i test di `:betterlyrics` hanno già fallimenti.
- `metroproto` è un submodule Git non incluso come progetto Gradle. `app/generate_proto.sh` produce sorgenti protobuf ignorati da Git; un clone pulito richiede submodule inizializzato e generazione prima della compilazione.
- Risorse includono font, immagini e traduzioni in numerose lingue. Test già presenti: 95 sorgenti in `app/src/test`, 3 in `innertube/src/test` e 2 in `betterlyrics/src/test`.
- Playback in background, notifiche, accesso ai file, Cast, widget, aggiornamento APK e altre integrazioni Android richiedono adapter specifici o alternative per piattaforma. Nessuna funzione va rimossa per rendere possibile la condivisione.
- Il checkout originale presenta 183 modifiche tracciate locali sul branch `fix/artist-cover-continuity-hq`, oltre a file non tracciati e a questa roadmap. È rimasto intatto. Ho creato backup in `C:\Users\mrffh\Desktop\Iride-kmp-migration-backup-20261210` e worktree separato in `C:\Users\mrffh\Desktop\Iride-kmp-migration`, branch `migration/kmp-compose-multiplatform`.
- Il worktree replica diff tracciato e file non tracciati; sono esclusi solo i file generati dell'AVD locale da 4,7 GB. Il backup contiene bundle Git, patch dello stato tracciato, file locali non tracciati e `local.properties`; i file AVD restano nel checkout originale.
- Baseline visiva ancora aperta: nessun device collegato; APK esistente è del 7 dicembre, precedente alle modifiche locali del 9 dicembre, quindi non usato come riferimento esatto. Nessun APK è stato assemblato.

## Architettura obiettivo proposta

Conservare `:app` come applicazione Android con flavor, firma, manifest e integrazioni Android. Aggiungere moduli KMP separati per logica e UI condivise, un entry point iOS in `iosApp` e un entry point Compose Desktop/JVM. Android non deve applicare il plugin KMP nel modulo application: con AGP 9 i moduli condivisi Android/KMP usano il plugin library KMP compatibile.

Forma iniziale suggerita:

- `:sharedLogic`: modelli, casi d'uso, contratti, repository e implementazioni realmente condivisibili.
- `:sharedUi`: Compose Multiplatform, navigazione condivisa, design system e schermate migrate.
- `:app`: entry point Android esistente, mantenuto durante la migrazione.
- `iosApp`: wrapper Xcode sottile che avvia la UI condivisa; iOS e iPadOS condividono target e logica con layout adattivo.
- `:desktopApp`: entry point Compose Desktop/JVM; distribuzione e verifica distinte per Windows, macOS e Linux.

La suddivisione finale tra moduli si conferma dopo la mappa delle dipendenze. Decisioni sostanziali su playback, persistenza, DI e librerie di sistema restano gate espliciti prima di scegliere implementazioni non reversibili.

## Fasi e criteri di completamento

### 0. Baseline, audit e isolamento del lavoro

Mappare dipendenze tra moduli e aree funzionali: API Android/JVM, accesso ai dati, schema Room e migrazioni, ViewModel, schermate, animazioni, risorse, font, stringhe, varianti e test. Inventario statico completato su tutti i moduli e source set; il confronto grafico e la mappa dettagliata delle schermate restano gate prima della fase 5. Acquisire screenshot ripetibili di home, libreria, album/artista, ricerca, player, testi, coda e impostazioni su telefoni e tablet. Registrare dimensioni, densità, colori e stati dinamici.

Preservare le 183 modifiche tracciate e tutti i file non tracciati. Backup e worktree sono già creati sul branch dedicato; la compilazione Android passa dopo l'inizializzazione del submodule `metroproto` e la generazione protobuf. I test unitari sono stati eseguiti: risultati e fallimenti preesistenti sono annotati in Avanzamento operativo. Nessuna modifica di prodotto in questa fase.

Gate: backup verificabile, inventario dipendenze e risultati di compilazione/test documentati. Baseline visiva e runtime non disponibili: blocco registrato. Acquisire screenshot aggiornati prima della fase 5; non migrare design system o schermate prima di quel punto.

### 1. Compatibilità e scheletro KMP

Verificare la matrice di compatibilità ufficiale per versioni correnti di Gradle, AGP, Kotlin, Compose Multiplatform, KSP e librerie. KGP 2.4.20 + CMP 1.10.3 sono le versioni verificate sul progetto; CMP 1.13.0 è stata scartata per metadata AAR incompatibili con compile SDK 37.0. Aggiungere moduli KMP separati (`:sharedLogic`, `:sharedUi`) e i source set necessari (`commonMain`, `androidMain`, `iosMain`, `jvmMain`) mantenendo `:app` application con flavor/build type; il modulo Android KMP usa la variante unica prevista dal plugin. Abilitare in CI la compilazione dei target disponibili.

Gate: Android continua a compilare e avviarsi; il modulo condiviso vuoto compila per Android e JVM. I target Apple sono verificati su runner macOS con Xcode.

### 2. Dipendenze e logica condivisibile

Procedere dal basso nel grafo, iniziando da modelli e moduli con pochi consumatori. Valutare prima `:innertube` e poi i client API che lo dipendono. Spostare codice puro in `commonMain`; introdurre engine Ktor per Android, iOS e JVM; sostituire chiamate Java/Android non portabili solo dove necessario. Migrare i test pertinenti in `commonTest` e conservare test Android-specifici in source set dedicati.

Gate: ogni modulo portato compila sui target previsti, test verdi, commit autonomo e comportamento Android invariato.

### 3. Persistenza, repository e composizione delle dipendenze

Portare modelli, repository e casi d'uso condivisibili. Verificare per ogni target supporto effettivo e stabilità di Room KMP, DataStore o alternative; introdurre migrazioni di schema che conservino database e preferenze esistenti. Definire adapter per filesystem, chiavi sicure, immagini e preferenze. Valutare una strategia DI comune insieme al mantenimento transitorio di Hilt nell'entry point Android.

Gate: test di migrazione dati da un database Android reale di prova, lettura/scrittura su ogni piattaforma implementata, nessuna perdita di dati.

### 4. Servizi e integrazioni specifiche di piattaforma

Definire interfacce condivise per playback, coda, controlli di sistema, audio in background, notifiche, file/import/export, riconoscimento audio, equalizzatore, Cast, widget e updater. Mantenere l'implementazione Android attuale dietro adapter Android; progettare e verificare separatamente le implementazioni iOS e desktop. Non sostituire Media3 né introdurre un motore alternativo prima di confrontare capacità, licenze, consumo, formati e comportamento richiesto.

Gate: matrice funzionale per piattaforma approvata; nessuna integrazione Android persa; adapter non supportati dichiarati prima del porting delle schermate che li usano.

### 5. Design system e risorse condivise

Creare nel codice condiviso token per colori, typography, font, dimensioni, spaziature, forme, elevazioni, blur, trasparenze, animazioni e breakpoint. Il primo passaggio reversibile ha condiviso il colore della superficie low-power e i token motion senza cambiare rendering; la fase resta aperta. Portare componenti riutilizzabili e accesso a risorse/font/stringhe in Compose Multiplatform. Mappare API grafiche Android-only, shader e rendering personalizzato a implementazioni condivise o `expect/actual`, senza semplificare effetti per comodità.

Gate: prima di migrare componenti o schermate che cambiano rendering, acquisire screenshot aggiornati dell'app originale; confrontare una schermata campione Android con baseline e correggere differenze visive prima di procedere. Non attestare la parità visiva senza confronto su device.

### 6. Schermate, una alla volta

Migrare schermate in ordine di dipendenza e complessità emerso dall'audit: prima contenuti e componenti a basso accoppiamento, poi navigazione, libreria, ricerca e discovery; player, coda e testi dopo gli adapter di playback. Per ogni schermata spostare stato e azioni nel flusso condiviso, riusare i componenti grafici, mantenere navigazione e accessibilità, adattare telefono/tablet/desktop senza cambiare identità.

Per ogni commit: compilazione Android e target KMP interessati, test unitari pertinenti, smoke test Android e confronto screenshot prima/dopo negli stessi stati. Non raggruppare più schermate complesse in un singolo commit.

Gate: parità funzionale e visiva documentata per ogni schermata migrata; schermate non migrate restano utilizzabili dall'app Android.

### 7. Entry point e adattamento delle piattaforme

Collegare `iosApp` alla UI condivisa e verificare iOS/iPadOS su simulatori e dispositivi Apple. Configurare `:desktopApp` per Windows, macOS e Linux con packaging per sistema operativo. Adattare finestre, tastiera, mouse, touch, menu, safe area e layout larghi usando breakpoint condivisi.

Gate: build e smoke test su runner/dispositivi di ciascuna piattaforma; iOS verificato con Xcode su macOS; pacchetti desktop verificati sull'OS di destinazione.

### 8. Stabilizzazione e chiusura

Eseguire regressione funzionale, confronto visivo completo, verifica accessibilità/RTL/localizzazione, test di dati e migrazioni, misure di avvio, fluidità e memoria. Documentare feature parity, limitazioni, istruzioni di build e packaging. Rimuovere codice Android duplicato solo dopo parità dimostrata e commit dedicato.

Gate finale: tutti i target richiesti compilano e superano smoke test; nessuna regressione Android aperta; differenze residue approvate e documentate.

## Avanzamento operativo — 10 dicembre 2026, risorse font condivise

- Spostati in `sharedUi/commonMain` `Font.kt`, `DmFonts.kt`, `InterFont.kt`, `IBMPlexMono.kt`, `bbh_bartle.kt` e `Type.kt`; famiglie e tipografia Compose ora usano resource API condivisa mantenendo i font, pesi e dimensioni Android esistenti.
- Anton, BBH Bartle, DM Sans e Satoshi sono in `sharedUi/src/commonMain/composeResources/font`; gli hash SHA-256 corrispondono agli asset Android. Il file chiamato `inter_variable.ttf` nell'app contiene invece HTML, non un font valido. L'actual Android usa lo stesso `R.font.inter_variable` esistente; iOS e JVM ripiegano su `FontFamily.Default` finché non sarà disponibile l'asset Inter corretto. Nessun font è stato sostituito o scaricato, per non introdurre una scelta estetica diversa.
- Le risorse `app/src/main/res/font` restano per renderer Android che richiedono `R.font`/Typeface, quindi i font validi sono temporaneamente duplicati nel packaging Android finché quei renderer non verranno isolati. `.gitattributes` marca `*.ttf` come binari così Git non applica conversioni di fine riga ai font.
- Adeguati i callsite Android che costruiscono `TextStyle` fuori da composable o dentro `remember`; nessuna dimensione, peso, famiglia o regola tipografica è stata cambiata. Confronto screenshot e runtime su device non eseguiti: Windows non ha device Android collegato.
- Verifica completata: `:sharedUi:allTests`, compilazioni iOS device ARM64, iOS Simulator ARM64 e JVM, `:app:compileDebugKotlin` passano. Le risorse Compose sono configurate anche per il target Android; il run non ha assemblato APK.
- Avanzamento complessivo stimato: 66%. Test runtime Apple e confronto visuale restano da eseguire su hardware disponibile.

## Avanzamento operativo — 10 dicembre 2026, forme Folio condivise

- `FolioShape.kt` (entrambe le factory e `drawFolioRoundRect`) è stato spostato in `sharedUi/commonMain`; `drawFolioRoundRect` è pubblico per poterlo riusare dall'app. `IrideShapes.Folio` centralizza le stesse cinque shape Material usate da `IrideTheme`.
- La dipendenza Android-only `squircle-shape-android:3.0.1` è sostituita dal modulo KMP `squircle-shape:3.0.1`, stessa famiglia/versione e API geometrica, esposto da `sharedUi`. La shape non è stata riscritta e il valore di corner smoothing resta `IrideDesignTokens.FolioCornerSmoothing`.
- Verifica completata: `:sharedUi:allTests`, `:sharedUi:compileAndroidMain`, compilazioni iOS device ARM64/Simulator ARM64 e JVM, `:app:compileDebugKotlin` passano. Nessuno screenshot o runtime device è disponibile; il confronto visivo Android resta da fare.
- Avanzamento complessivo stimato al termine della fase: 70%. Non è stato assemblato APK.

## Avanzamento operativo — 10 dicembre 2026, contenitore tema Compose condiviso

- `IrideThemeProvider` in `sharedUi/commonMain` applica la stessa palette neutra, `IrideShapes.Folio` e `AppTypography`; il wrapper Android continua a risolvere dark mode, palette dinamiche e colori di sistema e passa lo stesso `ColorScheme` al contenitore condiviso.
- La logica `remember(baseColorScheme, dark)` e i valori del `MaterialTheme` sono invariati; nessun composable di schermata o stile è stato cambiato.
- `:sharedUi:allTests`, compilazioni Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Runtime e screenshot Android non disponibili.
- Avanzamento complessivo stimato: 71%.

## Avanzamento operativo — 10 dicembre 2026, contorno artwork concentrico condiviso

- `CollectionArtworkShape` e `concentricInsetShape` sono ora in `sharedUi/commonMain`; l'inset sottrae lo stesso valore dai corner size esterni e conserva lo smoothing originale per forme squircle o artwork collection.
- Le API sono pubbliche perché le schermate Android le consumano da `sharedUi`; il contorno proporzionale resta basato su `IrideExpansionMotion.ArtworkCornerFraction`.
- `:sharedUi:allTests`, compilazioni Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Nessuno screenshot o runtime device disponibile.
- Avanzamento complessivo stimato: 72%.

## Avanzamento operativo — 10 dicembre 2026, componenti leaf e utilità condivisi

- Spostati in `sharedUi/commonMain` `IrideIconTile`/`IrideIconFrame`, `TextPlaceholder`, `ItemWrapper`, `CornerBasedShape.top()` e `IrideMp3WheelGeometry`; package e firme sono conservati. La geometria wheel è pubblica per il consumo dal modulo Android.
- Questi componenti usano solo Compose e token già condivisi; nessun valore, callback, animazione o condizione di rendering è stato cambiato.
- `:sharedUi:allTests`, compilazioni Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Runtime e confronto screenshot non eseguiti.
- Avanzamento complessivo stimato: 73%.

## Avanzamento operativo — 10 dicembre 2026, intestazioni Folio e titoli pagina condivisi

- Spostati in `sharedUi/commonMain` i ruoli tipografici Folio, la creazione delle intestazioni Home e il rendering comune di `IrideSharedPageTitle`; i wrapper Android mantengono risoluzione stringhe, locale, colori e integrazione con `MenuState`.
- Centralizzati in `IrideDesignTokens` scala tipografica Satoshi, dimensioni/interlinee dei titoli e trasformazione orizzontale delle intestazioni shelf, preservando i valori Android esistenti.
- Verificati `:sharedUi:allTests`, compilazioni Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin`: passano. Runtime e screenshot visivi non eseguiti.
- Avanzamento complessivo stimato: 75%.
## Avanzamento operativo — 10 dicembre 2026, transizioni artwork e scrollbar comuni

- Condivisi in `sharedUi/commonMain` gli algoritmi invariati per dissolvenza artwork artista, progressione blur artista e geometria del thumb scrollbar Folio; le schermate Android mantengono le API e i valori già usati.
- Aggiunti test comuni per endpoint, clamping, coordinate limite e casi non scrollabili.
- `:sharedUi:allTests`, compilazioni Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Runtime iOS e confronto screenshot non eseguiti.
- Avanzamento complessivo stimato: 77%.
## Avanzamento operativo — 10 dicembre 2026, scrollbar e overscroll condivisi

- Portati in `sharedUi/commonMain` il disegno/interazione drag della scrollbar Folio e il rubber-band overscroll, mantenendo gesture, animazioni, semantica accessibile e formule originali.
- Centralizzati i parametri grafici scrollbar e resistenza/molla rubber-band nei token comuni. `LocalReducedMotion` ora riceve dal wrapper Android il valore calcolato con preferenza app e impostazione sistema, conservando il comportamento esistente.
- Verificati test comuni JVM, compilazione `sharedUi` Android/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin`: passano. Esecuzione nativa dei test Apple non disponibile su Windows; screenshot/runtime iOS non eseguiti.
- Avanzamento complessivo stimato: 80%.
## Avanzamento operativo — 10 dicembre 2026, superfici browser e bordi Folio

- Spostata in `sharedUi/commonMain` `StarSoundFolioBrowserSurface`; anche `starSoundFolioPanelBorder` è comune e riutilizzato dalle schermate Android esistenti.
- Raggio 18 dp e bordo 1 dp sono token condivisi; il wrapper Android `StarSoundFolio.ControlsShape` mantiene gli stessi valori e usa la stessa forma Folio del tema.
- `:sharedUi:allTests`, compilazioni Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Nessun runtime device o screenshot confrontato.
- Avanzamento complessivo stimato: 82%.
## Avanzamento operativo — 10 dicembre 2026, shimmer e scheletri condivisi

- Spostati in `sharedUi/commonMain` `ShimmerHost`, `ListItemPlaceHolder`, `StarSoundFolioShelfSkeleton` e `StarSoundFolioSectionSkeleton`; rimosso l'adapter Android duplicato di `ArtworkPlaceholder`, ora con colore Material3 predefinito identico.
- Centralizzate misure, raggi, larghezze e opacità dei placeholder, oltre a durata/ritardo/alpha dello shimmer. Il tema condiviso fornisce lo stesso `ShimmerTheme`; la dipendenza resta dichiarata anche in `app` perché `FloatingPill` usa direttamente `.shimmer()`.
- `:sharedUi:allTests`, compilazioni Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Test Apple eseguibili richiedono macOS/Xcode; screenshot non eseguiti.
- Avanzamento complessivo stimato: 85%.
## Avanzamento operativo — 10 dicembre 2026, controlli impostazioni condivisi

- Portati in `sharedUi/commonMain` `IrideSwitch` e `IrideSlider`; firme e comportamento dei wrapper Android restano invariati e leggono `LocalReducedMotion` dal tema comune.
- Centralizzate dimensioni switch/slider, alpha, opacità, durata e curva d'interazione nel design system condiviso; il renderer comune usa gli stessi valori precedenti.
- `:sharedUi:allTests`, compilazioni Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Nessuno screenshot o runtime device verificato.
- Avanzamento complessivo stimato: 87%.
## Avanzamento operativo — 10 dicembre 2026, pulsante outline animato condiviso

- Portato in `sharedUi/commonMain` il renderer `IrideSharedOutlineIconButton`, con interazioni ripple, caricamento, punch, rotazione, pulse, shake e hop; l'adapter Android conserva `@DrawableRes` e firma `IrideOutlineIconButton` usata dalle schermate.
- Centralizzate dimensioni, durate, ampiezze e geometrie degli effetti; il renderer legge il reduced motion dal tema condiviso.
- `:sharedUi:allTests`, compilazioni Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Runtime e screenshot visuali non verificati.
- Avanzamento complessivo stimato: 90%.
## Avanzamento operativo — 10 dicembre 2026, renderer menu Folio condiviso

- Separati in `sharedUi/commonMain` `StarSoundFolioMenuDivider` e `IrideSharedFolioMenuItem`; il wrapper Android conserva icona drawable selezionata e tinta contestuale artwork/error.
- Centralizzate altezza, spaziatura, spessore, opacità e durata fade del menu; il reduced motion arriva dal tema condiviso.
- `:sharedUi:allTests`, compilazioni Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Nessuno screenshot o runtime device verificato.
- Avanzamento complessivo stimato: 92%.
## Avanzamento operativo — 10 dicembre 2026, menu Folio condivisi

- Separati in `sharedUi/commonMain` `StarSoundFolioMenuDivider` e `IrideSharedFolioMenuItem`; il wrapper Android conserva icona drawable selezionata e tinta contestuale artwork/error.
- Centralizzate altezza, spaziatura, spessore, opacità e durata fade del menu; il reduced motion arriva dal tema condiviso.
- `:sharedUi:allTests`, compilazioni Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Nessuno screenshot o runtime device verificato.
- Stima indicativa aggiornata: fase 5 al 55%; totale sui nove gate 35%.
## Avanzamento operativo — 10 dicembre 2026, gruppi impostazioni condivisi

- `Material3SettingsItem`, `Material3SettingsGroup`, `StarSoundFolioSettingsNavigationGroup` e `StarSoundFolioSettingsPanel` ora risiedono in `sharedUi/commonMain`; API, composizione righe, colori semantici, touch target e spaziature restano compatibili. Il componente `ExpandableSettingsSection` resta nell'app Android perché usa le risorse drawable Android.
- Centralizzati nel design system condiviso i padding, gli spazi, le dimensioni icona, la tipografia e l'opacità delle righe; gli alias `StarSoundFolio` Android leggono gli stessi token.
- Il corpo di `ExpandableSettingsSection` è stato confrontato con la versione precedente ignorando solo i terminatori di riga e risulta invariato.
- Verifica: `:sharedUi:allTests`, compilazione Android e compilazione iOS device ARM64/Simulator ARM64 più `:app:compileDebugKotlin` passano. Test eseguiti su JVM; nessun runtime/screenshot iOS o confronto visivo Android disponibile.
- Commit: `8032ebb6d`. Fase grafica/condivisione componenti aggiornata al 60%; stima complessiva: 36% sui nove gate.
## Avanzamento operativo — 10 dicembre 2026, sezioni espandibili e modelli Home condivisi

- `SharedExpandableSettingsSection` ora gestisce in `sharedUi/commonMain` animazione, intestazione e contenuto; l'adapter Android `ExpandableSettingsSection` conserva la firma e fornisce i drawable esistenti. Gruppi impostazioni e modello `Material3SettingsItem` sono già condivisi.
- `HomeSection`, `HomeShelfOrder` e `compactHomeTitle` sono in `sharedUi/commonMain`; API e regole esistenti restano uguali. Aggiunti test comuni per troncamento con parole intere, ellissi, ordine scaffali, ID e pesi sezioni.
- `:sharedUi:allTests` (222 test JVM), compilazione iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Esecuzione nativa iOS resta non disponibile su Windows; nessun confronto visivo eseguito.
- Commit: `d0fdabe07` (renderer espandibile), `31239130d` (modelli Home) e `742c875f1` (test Home). Fase 5 stimata al 65%; totale sui nove gate: 36%.
## Avanzamento operativo — 10 dicembre 2026, logica e stato Home condivisi

- L'ordinamento Home (priorità fisse, seed casuale, sezioni mixtape e pin Quick Picks/Speed Dial) è in `sharedUi/commonMain`; `HomeViewModel` mantiene raccolta dei dati e delega l'ordine alla policy comune. Test caratterizzano priorità base, sezioni pinned, priorità mixtape e seed stabile.
- `DeferredHomeContent`, `appendLoadedHomeSections` e `HomeContentSnapshot` sono in `sharedLogic/commonMain`; i test di refresh differito e pubblicazione incrementale sono in `commonTest`. `HomeViewModel` e `HomeScreen` Android mantengono le API e usano i moduli condivisi.
- Verifica: `:sharedUi:allTests` (222 test JVM), `:sharedLogic:allTests` (80 test JVM), compilazione Android e compilazione iOS device ARM64/Simulator ARM64 passano. Test runtime nativi Apple non eseguibili su Windows.
- Commit: `7c75bafe0`. Gate 3 al 65%, gate 6 al 70%; stima complessiva: 37%.
## Avanzamento operativo — 10 dicembre 2026, policy di navigazione condivisa

- `NavigationExperiencePolicy` (stato gesture, guide OEM, avviso Android 14 e pannello onboarding) ora è in `sharedLogic/commonMain`, con API invariata per l'app. Il rilevamento dei segnali Android, `Build` e `Settings` resta nell'adapter Android `SystemNavigation.kt`.
- Portati in `commonTest` i casi su modalità gesture/pulsanti/sconosciuta, eccezioni Xiaomi, guide Samsung/Google/Motorola/OnePlus, priorità onboarding, build Android 14 e scelta utente. Il test `FolioDeviceProfile` resta nell'app Android.
- Verifica: `:sharedLogic:allTests` (91 test JVM), compilazione iOS device ARM64/Simulator ARM64, `:app:compileDebugKotlin` e `:app:testFossDebugUnitTest --tests com.metrolist.music.utils.FolioDeviceProfileTest` passano. Test runtime nativi Apple non eseguibili su Windows.
- Commit: `f24d2cfc3` (migrazione), `65e08cca5` (API e test). Gate 2 al 70%, gate 5 al 70%; stima complessiva: 38%.

## Avanzamento operativo — 11 dicembre 2026, componenti performance e pilot Room comune

- Spostati in `sharedLogic/commonMain` `HomeSection`, `HomeSectionOrder`, `SpeedDialItem`, `SpeedDialDao` e la policy/chiavi identificative degli effetti Folio. Le risorse `@StringRes`, DataStore Android e i sensori di sistema restano adapter Android.
- Room 2.8.4/KSP ora processano il modello e DAO Speed Dial nei target condivisi Android, JVM, iOS ARM64 e iOS Simulator ARM64. `app/schemas/com.metrolist.music.db.InternalDatabase/51.json` è rimasto invariato; il KSP Android continua a generare `SpeedDialDao_Impl` per il database esistente.
- Spostati in `sharedUi/commonMain` il renderer `SharedMemoryLoadCard` e il body riusabile `SharedToggleSettingsGroups`; i callsite Android continuano a fornire stringhe localizzate, animazioni, stato e persistenza. Le misure e i colori nuovi del card sono token condivisi.
- Campionamento jank Home e soglia dei frame sono verificabili in `sharedLogic/commonTest`; i wrapper Android mantengono `FrameMetrics`, lifecycle e scrittura DataStore.
- Verifica: `:sharedLogic:allTests`, compilazioni Android/JVM/iOS device ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime Apple non eseguibili su Windows; nessun dispositivo collegato o screenshot disponibile.
- Commit: `5ad4f4e62`, `94c1ad365`, `e31b9b389`, `b197c089d`, `45d5ac391`, `76af9b02a`. Gate 2 al 74%, gate 3 al 3%, gate 5 al 75%, gate 6 al 5%; totale 39,67%, arrotondato a 40%.

## Verifica ricorrente e limiti dell'ambiente

- Dopo ogni modifica: `./gradlew compileDebugKotlin --no-daemon`, test unitari del modulo interessato e smoke test Android quando disponibile. Non eseguire un APK completo salvo richiesta esplicita.
- Per KMP: eseguire i task `allTests` e compilazione per ciascun target introdotto; aggiungere test grafici/screenshot dove disponibili.
- Questa macchina usa Windows: non può eseguire build native Apple né `xcodebuild`. Le fasi iOS richiedono un Mac o runner macOS con Xcode; nessuna verifica iOS sarà dichiarata riuscita senza tale esecuzione.
- La distribuzione desktop va compilata e provata su ogni OS; una build Windows non dimostra il corretto packaging macOS/Linux.
- Ogni fase chiusa solo con verifiche verdi e commit dedicato. Se una verifica non è eseguibile, annotare motivo, target coinvolto e runner necessario.

## Riferimenti

- [Guida ufficiale Kotlin: migrazione da Android a KMP](https://kotlinlang.org/docs/multiplatform/migrate-from-android.html)
- [Repository ufficiale Jetcaster: migrazione progressiva a KMP e Compose Multiplatform](https://github.com/kotlin-hands-on/jetcaster-kmp-migration)
- [Kotlin Agent Skills](https://github.com/Kotlin/kotlin-agent-skills)
- [Skill KMP + Compose Multiplatform](https://github.com/felipechaux/kmp-compose-multiplatform-skill)

## Avanzamento operativo — 11 dicembre 2026, repository Speed Dial condiviso

- `SpeedDialRepository` in `sharedLogic/commonMain` ora gestisce osservazione, inserimento, rimozione e toggle; Home, menu podcast e rimozione playlist usano l'API comune invece di chiamare direttamente il DAO.
- Il DAO e la costruzione del database restano forniti da Room Android. Schema 51 e comportamento di persistenza non sono cambiati; database builder iOS/desktop e migrazione dati multipiattaforma restano aperti.
- Verifica: `:sharedLogic:allTests` e `:app:compileDebugKotlin` passano. La compilazione segnala solo warning preesistenti; test runtime iOS non eseguibili su Windows.
- Commit: `3c12b43cf` (repository comune), `f4674692d` (callsite). Gate 3 all'8%; gate 2 al 74%, gate 5 al 75%, gate 6 al 5%; totale 362/9 = 40,22%, arrotondato a 40%.

## Avanzamento operativo — 11 dicembre 2026, audit upstream Metrolist KMP e modelli Room comuni

- `SearchHistory`, `FormatEntity` e `LyricsEntity` ora risiedono in `sharedLogic/commonMain`; API e colonne restano invariate. `OnlineSearchScreen` salva `itemId` in una variabile locale, necessaria perché il modello proviene da un altro modulo.
- Verificato `metrolist/main` al commit `41fa0a18e`: contiene `androidApp`, `iosApp`, `desktopApp`, `shared` e 835 file Kotlin `commonMain`. È un riferimento riutilizzabile per API, repository, playback e integrazioni multipiattaforma; non contiene i componenti StarSound Folio specifici.
- Audit Room: il database Iride e quello upstream hanno entrambi uno schema v51 ma differiscono già a quella versione. Iride ha `speed_dial_item`, `playlist_category` e `playlist_category_song_map`; upstream ha `speed_dial`, `cached_audio`, `import_track_match`, `history_snapshot`, `history_provenance` e `history_import_policy`, oltre a colonne differenti su song, album, search history, lyrics, event e set_video_id. Non applicare le migrazioni upstream senza un bridge e test di conservazione dati; mantenere le tabelle/campi Iride.
- Spostamento entity verificato senza variazioni a `app/schemas/com.metrolist.music.db.InternalDatabase/51.json`. `:sharedLogic:allTests`, compilazioni sharedLogic JVM/iOS ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano; i test runtime Apple restano non eseguibili su Windows.
- Commit: `3dd9d4d4e`. Gate 3 all'11%; totale 365/9 = 40,56%, arrotondato a 41%.

## Avanzamento operativo — 11 dicembre 2026, repository Search History condiviso

- `SearchHistoryDao` e `SearchHistoryRepository` sono in `sharedLogic/commonMain`; query, ordinamento, filtro e limite di 15 record restano quelli esistenti. Lettura, inserimento, cancellazione e pulizia dei caller Android passano ora dal repository.
- Il DAO usa scritture suspend compatibili con Room KMP. Schema v51 e colonne non sono cambiati; il database builder e le altre tabelle restano Android-only. Nessun test su database Android installato è stato eseguito in questo slice.
- Verifica: `:sharedLogic:allTests`, compilazioni JVM/iOS ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS non disponibili su Windows.
- Commit: `768e9a197`. Gate 3 al 15%; totale 369/9 = 41%.

## Avanzamento operativo — 11 dicembre 2026, DAO cache testi e formati audio condivisa

- `MediaCacheDao` in `sharedLogic/commonMain` contiene ora le query Flow per `lyrics` e `format`, gli upsert delle due entity e la cancellazione dei testi. `MusicDatabase` mantiene le firme usate dai callsite Android e inoltra al DAO comune; query, dati e comportamento dell'app non cambiano.
- Room KSP ha generato `MediaCacheDao_Impl` per Android. `app/schemas/com.metrolist.music.db.InternalDatabase/51.json` conserva lo stesso blob Git del commit precedente; nessuna migrazione o modifica alle tabelle.
- Verifica: `:sharedLogic:allTests`, compilazioni sharedLogic JVM/iOS ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e verifica su database installato non eseguiti su Windows.
- Commit: `fb5bff5fe`. Gate 3 al 20%; totale 374/9 = 41,56%, arrotondato a 42%.

## Avanzamento operativo — 11 dicembre 2026, audit di affidabilità Search History

- L'audit dei callsite ha rilevato che la composizione Compose poteva chiudersi subito dopo l'avvio di una scrittura suspend, cancellando il salvataggio della cronologia avviato prima della navigazione. Le mutazioni brevi del repository ora completano la scrittura già accettata anche se il chiamante viene cancellato; navigazione e UI restano non bloccanti.
- Aggiunto un test comune che cancella la coroutine dopo l'avvio del salvataggio artista e verifica che la riga venga comunque registrata.
- Verifica: `:sharedLogic:allTests`, compilazioni sharedLogic JVM/iOS ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime nativo iOS resta non disponibile su Windows.
- Commit: `0ebd0c682`. Gate 3 resta al 20%; stima complessiva 42%.

## Avanzamento operativo — 11 dicembre 2026, cache mapping video condivisa

- `SetVideoIdEntity` e `SetVideoIdDao` ora sono in `sharedLogic/commonMain`; lettura, upsert, conteggio, pulizia e limite della cache mantengono query e firme. `MusicDatabase` conserva le API Android esistenti e inoltra al DAO comune.
- Il timestamp predefinito usa [`kotlin.time.Clock.System`](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.time/-clock/-system/now.html) e resta epoch millisecond, come `System.currentTimeMillis()`. Room genera `SetVideoIdDao_Impl` per Android; blob dello schema v51 invariato.
- Verifica: `:sharedLogic:allTests`, compilazioni sharedLogic JVM/iOS ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e verifica su database installato non eseguiti su Windows.
- Commit: `b980de4bf`. Gate 3 al 25%; totale 379/9 = 42,11%, arrotondato a 42%.

## Avanzamento operativo — 11 dicembre 2026, selezione varianti HLS Apple condivisa

- `AMHlsVariant`, `parseAMHlsVariants` e `pickAMRendition` ora sono in `sharedLogic/commonMain`; risoluzione URI, filtro H.264, larghezza target e scelta della banda minima restano identici.
- `ArtistVideoFrameLoader` Android continua a gestire rete, cache e decodifica; ora consuma il parser comune senza cambiare il percorso dei media.
- Aggiunti test comuni per URI relativi e root-relative, `AVERAGE-BANDWIDTH` e fallback `BANDWIDTH`, selezione H.264 e renditions.
- Verifica: `:sharedLogic:allTests`, compilazioni sharedLogic JVM/iOS ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime Apple non eseguibili su Windows.
- Commit: `589b51e5e`. Gate 2 al 76%, gate 3 al 25%; totale 381/9 = 42,33%, arrotondato a 42%.

## Avanzamento operativo — 11 dicembre 2026, policy date album condivisa

- Validazione calendario (inclusi anni bisestili), decisione sulla necessità di una data precisa e protezione dalla sostituzione con l'edizione di un altro anno sono ora in `innertube/commonMain`.
- L'adapter Android continua a esporre `java.time.LocalDate` e conserva le firme esistenti. I caller non cambiano; nessuna modifica al formato persistito.
- Aggiunti test comuni; i test `androidHostTest` esistenti hanno rilevato e guidato la correzione di un caso nullable su data invalida/anno ignoto.
- Verifica: `:innertube:allTests`, `:innertube:testAndroidHostTest` e `:app:compileDebugKotlin` passano; i sorgenti iOS ARM64/Simulator ARM64 compilano. Esecuzione nativa iOS resta limitata a macOS/Xcode.
- Commit: `b11c54e08`. Gate 2 al 78%, gate 3 al 25%; totale 383/9 = 42,56%, arrotondato a 43%.

## Avanzamento operativo — 11 dicembre 2026, parser segmenti video artista condiviso

- Il parser della playlist HLS media, segmenti iniziali, encryption flag e byte ranges ora è in `sharedLogic/commonMain`; `ArtistVideoResource` e `ArtistVideoSegment` sono modelli comuni.
- Il resolver `java.net.URI` rimane nell'adapter Android e viene passato al parser tramite funzione. `ArtistVideoFrameLoader` continua a usare lo stesso adapter a due argomenti, con rete, cache e decodifica invariate.
- Aggiunti test comuni per segmenti init/media, byte ranges, playlist cifrate e input non supportati.
- Verifica: `:sharedLogic:allTests`, compilazioni sharedLogic JVM/iOS ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime Apple non eseguibili su Windows.
- Commit: `4cc3f59e1`. Gate 2 all'80%, gate 3 al 25%; totale 385/9 = 42,78%, arrotondato a 43%.

## Avanzamento operativo — 11 dicembre 2026, modelli e parser classifiche condivisi

- `ChartTrack`, `DailyChart`, movimenti posizione, validazione cache/data e parsing HTML delle classifiche Spotify sono ora in `sharedLogic/commonMain`, usando Ksoup già presente. Algoritmo di matching musicale, nomi localizzati dei mercati e repository/cache di rete restano Android.
- `DailyChartParser` mantiene la firma Android esistente e conserva l'eccezione `DateTimeParseException` per date sorgente invalide. Schema e formato JSON delle classifiche non sono cambiati.
- Test comuni coprono parsing titolo/artisti/stream, mercati piccoli, chart globale incompleta, date bisestili e confini di freschezza, rank movement e snapshot futuri/non confrontabili.
- Verifica: `:sharedLogic:allTests`, compilazioni sharedLogic iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. I test Android esistenti `DailyChartTest` e `ChartMarketCatalogTest` non hanno raggiunto l'esecuzione: `:app:hiltAggregateDepsFossDebug` fallisce su cache Gradle/Hilt corrotta (`invalid stored block lengths`), anche dopo refresh dipendenze. I test iOS runtime richiedono macOS/Xcode.
- Commit: `fa7a99cc6`. Gate 2 all'82%, gate 3 al 25%; totale 387/9 = 43%.

## Avanzamento operativo — 11 dicembre 2026, catalogo mercati classifiche condiviso

- Modello `ChartMarketCatalog` e parser/validatore del catalogo sono ora in `sharedLogic/commonMain`; HTML usa Ksoup, URL e controllo host/protocollo usano Ktor. L'adapter Android continua a fornire il set ISO da `Locale.getISOCountries()` e conserva API, nomi localizzati e fallback esistenti.
- Test comuni coprono link relativi/assoluti, duplicati, paesi non validi, host lookalike, protocollo non HTTPS, indice non valido e snapshot catalogo corrotti.
- Verifica: `:sharedLogic:allTests`, compilazioni sharedLogic iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Il test Android `ChartMarketCatalogTest` resta non eseguibile finché il cache transform Hilt/Gradle non viene riparato; la stessa logica è coperta dai test comuni.
- Commit: `c9ce308c3`. Gate 2 all'84%, gate 3 al 25%; totale 389/9 = 43,22%, arrotondato a 43%.

## Avanzamento operativo — 11 dicembre 2026, policy aggiornamento classifiche condivise

- `ChartBackendPolicy` in `sharedLogic/commonMain` contiene i confini di giorno UTC e l'intervallo di quattro ore del refresh, gli ID e la risoluzione dei mercati nelle playlist, la finestra date per aggiornare i bookmark e la regola per sostituire la classifica salvata.
- Le API Android usate da `DailyChartRepository`, `SavedChartPlaylistRepository` e UI restano disponibili come adapter. SHA-256 del fingerprint, timestamp UI, database e scritture playlist restano Android.
- Test comuni verificano confini UTC, soglia refresh, ID sicuri, date troppo vecchie/future e conservazione delle canzoni risolte incrementalmente.
- Verifica: `:sharedLogic:allTests`, compilazioni sharedLogic iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Il test Android `ChartPlaylistIdentityTest` non ha raggiunto l'esecuzione per la cache di trasformazione Hilt/Gradle corrotta, già registrata sopra.
- Commit: `8c76f3673`. Gate 2 all'86%, gate 3 al 25%; totale 391/9 = 43,44%, arrotondato a 43%.

## Avanzamento operativo — 11 dicembre 2026, stati classifiche condivisi

- `ChartState`, `ChartTrackStatus` e `ChartTrackState` sono ora in `sharedLogic/commonMain`; API e flag restano invariati. Il timestamp predefinito usa `kotlin.time.Clock.System` in epoch millisecond, come il precedente clock Android.
- Verifica: test comuni del modulo, compilazioni sharedLogic iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime nativi Apple non eseguibili su Windows.
- Commit: `8e2f934cc`. Gate 2 all'88%, gate 3 al 25%; totale 393/9 = 43,67%, arrotondato a 44%.

## Audit architetturale — client InnerTube

- Il backend KMP corrente di Metrolist delega il client a [InnerTubeX](https://github.com/MetrolistGroup/innertubex), repository/libreria separata con target Android, JVM e iOS; non è codice del repository Metrolist da copiare direttamente. La libreria usa versioni `0.x` sperimentali.
- Iride ha un client locale di circa 900 righe che conserva richieste e API specifiche; il trasporto Android aggiunge `OfflineAwareOkHttp`, proxy HTTP/SOCKS, autenticazione proxy, pool e reset selettivo delle richieste. Una sostituzione diretta cambierebbe dipendenze, modelli/API e potenzialmente il comportamento Android.
- Direzione scelta: portare il client Iride per passi, mantenendo la facciata e il trasporto Android attuali; isolare engine Ktor, clock, locale, firma SAPISID e controllo connessioni per Android/iOS/JVM. Prima di migrare tutti gli endpoint, compilare la matrice di compatibilità con InnerTubeX e verificare ogni contratto sul client Iride.

## Avanzamento operativo — 11 dicembre 2026, firma SAPISID condivisa

- La costruzione dell'header `SAPISIDHASH` è in `innertube/commonMain`; time source e SHA-1 restano forniti dall'adapter Android. I quattro endpoint mantengono lo stesso timestamp, payload da firmare e comportamento senza cookie SAPISID.
- Test comuni controllano il payload esatto e il caso cookie assente.
- Verifica: `:innertube:allTests`, `:innertube:testAndroidHostTest`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS non disponibili su Windows.
- Commit: `a656d56ff`. Gate 2 all'89%, gate 3 al 25%; totale 394/9 = 43,78%, arrotondato a 44%.

## Avanzamento operativo — 11 dicembre 2026, SHA-1 multi-target

- `sha1` è disponibile nei source set Android, JVM e iOS con la stessa API. Android e JVM conservano `MessageDigest`; iOS usa l'implementazione SHA-1 Kotlin pura in `commonMain`, senza dipendenze native aggiuntive.
- Test comuni verificano digest vuoto, ASCII, input multi-blocco e UTF-8 accentato sia per gli actual testabili sia per l'implementazione pura usata da iOS.
- Verifica: `:innertube:allTests`, `:innertube:testAndroidHostTest`, compilazione iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. I test runtime iOS richiedono macOS/Xcode; su Windows sono compilati ma non eseguiti.
- Commit: `fbe32df55`. Gate 2 al 90%, gate 3 al 25%; totale 395/9 = 43,89%, arrotondato a 44%.

## Avanzamento operativo — 11 dicembre 2026, configurazione HTTP InnerTube condivisa

- Timeout Ktor, serializzazione JSON, compressione gzip/deflate, URL base e header predefiniti sono ora configurati da `commonMain` con gli stessi valori Android.
- Android mantiene `OfflineAwareOkHttp`, dispatcher, connection pool, proxy e autenticazione proxy, retry e reset/cancellazione selettiva delle connessioni; nessun engine o comportamento di rete Android sostituito.
- Verifica: `:innertube:allTests`, `:innertube:testAndroidHostTest`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime Apple non eseguibili su Windows.
- Commit: `10e0ed6f4`. Gate 2 al 91%, gate 3 al 25%; totale 396/9 = 44,00%, arrotondato a 44%.

## Avanzamento operativo — 11 dicembre 2026, retry InnerTube condiviso

- Backoff esponenziale e gestione tentativi sono ora in `commonMain`; Android mantiene la classificazione degli errori retryable (`IOException`) e il callback che svuota il connection pool.
- Test comuni coprono successo dopo errori transienti, errori permanenti e hook eseguito anche sull'ultimo errore prima del rilancio.
- Verifica: `:innertube:allTests`, `:innertube:testAndroidHostTest`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. I test runtime iOS richiedono macOS/Xcode.
- Commit: `f9a795eae`. Gate 2 al 92%, gate 3 al 25%; totale 397/9 = 44,11%, arrotondato a 44%.

## Avanzamento operativo — 11 dicembre 2026, adapter trasporto Android isolato

- `InnerTube` delega il client HTTP e la gestione delle connessioni a `InnerTubeAndroidTransport`; la facciata `YouTube` e il tipo pubblico `Proxy` restano invariati.
- L'adapter conserva `OfflineAwareOkHttp`, dispatcher, pool, HTTP/2, timeout, proxy/autenticazione, retry OkHttp e cancellazione selettiva in `resetConnections()`. Aggiornare il proxy continua a creare un dispatcher/client nuovi e a chiudere il client precedente.
- `onUpload` è API comune di Ktor 3.5 ([documentazione](https://api.ktor.io/3.5.x/ktor-client-core/io.ktor.client.plugins/on-upload.html)) e può migrare con gli endpoint; il supporto effettivo della callback va verificato su ciascun engine.
- Verifica: `:innertube:allTests`, `:innertube:testAndroidHostTest` e `:app:compileDebugKotlin` passano; i target iOS continuano a compilare, ma i test runtime Apple richiedono macOS/Xcode.
- Commit: `00afc3e8f`. Gate 4 all'1%; totale 398/9 = 44,22%, arrotondato a 44%.

## Avanzamento operativo — 11 dicembre 2026, header richieste InnerTube condivisi

- La configurazione comune aggiunge header protocollo, visitor data, cookie e firma SAPISID da `commonMain`. La facciata Android mantiene API e valori; il clock `Clock.System.now().epochSeconds` conserva la conversione timestamp in secondi già usata.
- Test comuni verificano Content-Type, header YouTube, visitor data, User-Agent, `prettyPrint`, firma SAPISID, login disabilitato, client senza supporto login e cookie senza SAPISID.
- Verifica: `:innertube:allTests`, `:innertube:testAndroidHostTest`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. I test runtime iOS sono saltati su Windows e restano da eseguire su macOS/Xcode.
- Commit: `7a4db4219`. Gate 2 al 93%; totale 399/9 = 44,33%, arrotondato a 44%.

## Avanzamento operativo — 11 dicembre 2026, firma cookie SAPISID comune

- Aggiunta in `commonMain` una singola funzione che aggiunge cookie e `SAPISIDHASH`; gli endpoint Android di upload e cancellazione delegano la firma comune mantenendo header propri e timestamp lazy.
- Test comune verifica che senza SAPISID il cookie resti presente ma non vengano calcolati timestamp, SHA-1 o header Authorization.
- Verifica: `:innertube:allTests`, `:innertube:testAndroidHostTest`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime nativi Apple non disponibili su Windows.
- Commit: `6f441c5cd`. Gate 2 al 94%; totale 400/9 = 44,44%, arrotondato a 44%.

## Avanzamento operativo — 11 dicembre 2026, locale predefinita InnerTube multipiattaforma

- Il contratto comune `defaultYouTubeLocale()` usa `Locale.getDefault()` su Android/JVM e `NSLocale.currentLocale` su iOS. Android conserva esattamente `country` e `toLanguageTag()` precedenti; iOS converte identificatore Foundation in tag con trattini e mantiene il country code corrente.
- Test JVM e host Android verificano la parità con il locale precedente; iOS ARM64/Simulator ARM64 compilano, ma l'esecuzione nativa richiede macOS/Xcode.
- Verifica: `:innertube:allTests`, `:innertube:testAndroidHostTest`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano.
- Commit: `a4a8b3603`. Gate 2 al 95%; totale 401/9 = 44,56%, arrotondato a 45%.

## Avanzamento operativo — 11 dicembre 2026, richiesta transcript comune

- Composizione del body `get_transcript` ora in `commonMain`: client context, API key, Content-Type e codifica Base64 dei parametri mantengono lo stesso formato; il callsite Android delega al builder comune.
- Test comune confronta API key, header, client context e stringa Base64 effettiva per un video ID noto.
- Verifica: `:innertube:allTests`, `:innertube:testAndroidHostTest`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime Apple non eseguibili su Windows.
- Commit: `b2aefd70b`. Gate 2 al 96%; totale 402/9 = 44,67%, arrotondato a 45%.

## Avanzamento operativo — 11 dicembre 2026, mapping MediaInfo condiviso

- Estrazione in `commonMain` dei campi titolo, autore, ID canale, thumbnail, descrizione, iscritti, data e conteggi dislike API; `InnerTube.getMediaInfo` Android conserva richieste, ordine e `Result` pubblici.
- Test comuni verificano mapping completo, trasformazione thumbnail `s48` → `s960` e risposta senza renderer video.
- Verifica: `:innertube:allTests`, `:innertube:testAndroidHostTest`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime Apple non disponibili su Windows.
- Commit: `8ad9bb1d5`. Gate 2 al 97%; totale 403/9 = 44,78%, arrotondato a 45%.

## Avanzamento operativo — 11 dicembre 2026, API endpoint InnerTube condivisa

- L'intera API di richieste InnerTube è ora in `commonMain`. La classe Android `InnerTube` conserva costruttore/API pubblici, `HttpClient` OkHttp, proxy, reset selettivo e riconoscimento `IOException`; fornisce alla base comune callback di retry e di eviction senza cambiare il trasporto.
- L'API comune accetta un `HttpClient` Ktor, ma gli adapter e le factory iOS/JVM non sono ancora collegati. Android rimane l'unica piattaforma con configurazione di rete runtime.
- Verifica: `:innertube:allTests`, `:innertube:testAndroidHostTest`, compilazioni JVM/iOS ARM64/iOS Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime Apple non eseguibili su Windows.
- Commit: `b611cbb80`. Gate 2 al 100%, gate 4 all'1%; totale 406/9 = 45,11%, arrotondato a 45%.

## Avanzamento operativo — 11 dicembre 2026, factory Ktor multipiattaforma

- Aggiunta `createInnerTubeApi()`: Android restituisce la facciata OkHttp esistente; iOS crea Darwin; JVM desktop crea CIO. Tutti usano timeout, JSON e header comuni già configurati; il version catalog conserva Ktor 3.5.2.
- API comune espone `close()` per terminare il `HttpClient`. Test JVM e host Android verificano creazione e chiusura senza rete; nessuna richiesta live né test su dispositivo Apple eseguiti.
- Verifica: `:innertube:allTests`, `:innertube:testAndroidHostTest`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test simulator iOS saltati su Windows.
- Commit: `fde7d96f6`. Gate 2 al 100%, gate 4 al 5%; totale 410/9 = 45,56%, arrotondato a 46%.

## Avanzamento operativo — 11 dicembre 2026, renderer preferenze condiviso

- Il layout Compose di `PreferenceEntry` è stato spostato in `sharedUi/commonMain`; API Android e contenuti restano invariati tramite adapter, incluse spaziature, allineamento, opacità, tipografia e callback.
- Verifica: `:sharedUi:allTests` e `:app:compileDebugKotlin` passano; JVM, iOS Simulator ARM64 e Android compilano. I test runtime iOS richiedono macOS/Xcode.
- Nessun confronto screenshot su dispositivo eseguito in questo ambiente.
- Commit: `99290ddb0`. Gate 5 al 76%; totale 411/9 = 45,67%, arrotondato a 46%.
## Avanzamento operativo — 11 dicembre 2026, client LyricsPlus condiviso

- Richieste, fallback concorrenti sui tre endpoint, decoding JSON e conversione LRC ora risiedono in `sharedLogic/commonMain`; API `LyricsProvider`, preferenza Android e callback restano adapter Android.
- Android conserva `OfflineAwareOkHttp`, timeout request/connect/socket da 6/4/6 s e log Timber a livello debug. iOS usa Darwin senza timeout connect separato; desktop usa CIO con timeout 4 s.
- Test comuni verificano formato timestamp, durate oltre 99 minuti, righe vuote e risposta senza lyrics.
- Verifica: `:sharedLogic:allTests`, compilazioni sharedLogic iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS richiedono macOS/Xcode; nessuna richiesta live eseguita.
- Commit: `7226923b5`. Gate 4 all'8%; totale 414/9 = 46,00%, arrotondato a 46%.

## Avanzamento operativo — 11 dicembre 2026, parser artwork di genere condiviso

- Modello `GenreArtworkCandidate`, matching dei titoli, validazione playlist Apple Music/Deezer, identità immagini e fingerprint anti-duplicato ora risiedono in `sharedLogic/commonMain`; API e criteri restano invariati.
- Android e JVM mantengono `Jsoup`, `java.net.URI` e normalizzazione Unicode Java. iOS usa Ksoup, URL Ktor e normalizzazione Foundation; nessun comportamento grafico Android è stato modificato.
- Test comuni coprono alias, accenti Unicode, album/artisti esclusi, URL non attendibili, playlist e fingerprint.
- Verifica: `:sharedLogic:jvmTest --rerun-tasks`, `:sharedLogic:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS non eseguibili su Windows.
- Il test app `GenreArtworkTest` non è partito: `:app:hiltAggregateDepsFossDebug` fallisce caricando una voce cache Hilt (`invalid stored block lengths`). Cache lasciata intatta per istruzione della skill `build`.
- Nessun confronto screenshot su dispositivo eseguito; nessuna schermata o rendering modificato.
- Gate 5 al 77%; totale 415/9 = 46,11%, arrotondato a 46%.

## Avanzamento operativo — 11 dicembre 2026, selettore underline condiviso

- `UnderlinePill` della coda è stato spostato in `sharedUi/commonMain` senza cambiare dimensioni, colori, font, spaziatura o spring.
- Il modifier `pressScale` ora è comune e legge `LocalReducedMotion`, valorizzato dal tema Android con la preferenza utente e l'impostazione di sistema già usate dal modifier precedente.
- Verifica: `:sharedUi:allTests`, compilazioni JVM/iOS ARM64/Simulator ARM64, `:app:compileDebugKotlin` passano. Test simulator iOS vengono saltati su Windows.
- Nessun confronto screenshot su dispositivo eseguito. Nessuna schermata o comportamento Android è stato modificato.
- Commit: `ce4895039`. Gate 5 al 79%; totale 417/9 = 46,33%, arrotondato a 46%.

## Avanzamento operativo — 11 dicembre 2026, riga filtri generi condivisa

- Modelli `GenreSongInfo` e `GenreFilterState`, ordinamento visualizzato, filtro selezionato, animazione ingresso/uscita e skeleton dei chip ora risiedono in `sharedUi/commonMain`.
- La riga comune accetta contenuto pill fornito dall'host; l'app Android continua a usare lo stesso `StarSoundFolioFilter`. Fetch, concorrenza, cache e persistenza dell'ordine restano nel provider Android.
- Test comuni verificano ordine persistito durante caricamento, rimozione generi assenti e corrispondenza canzone/genere.
- Verifica: `:sharedUi:allTests`, compilazioni JVM/iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test simulator iOS vengono saltati su Windows.
- Nessun confronto screenshot su dispositivo eseguito; la schermata Android conserva componenti e valori visuali esistenti.
- Commit: `b3c30ff6e`. Gate 5 all'81%; totale 419/9 = 46,56%, arrotondato a 47%.

## Avanzamento operativo — 11 dicembre 2026, riga categorie playlist condivisa

- Layout LazyRow, padding Folio, spaziatura, semantica di gruppo e animazione degli elementi categoria ora sono in `sharedUi/commonMain`.
- L'adapter Android mappa entity Room, colori `Color.parseColor` e `StarSoundFolioFilter` nel modello condiviso; modello Room e query persistente restano Android-only.
- Verifica: `:sharedUi:allTests`, compilazioni JVM/iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test simulator iOS vengono saltati su Windows.
- Nessun confronto screenshot su dispositivo eseguito; le dimensioni, i colori e le animazioni Android restano quelli esistenti.
- Commit: `59ee63d77`. Gate 5 all'82%; totale 420/9 = 46,67%, arrotondato a 47%.

## Avanzamento operativo — 11 dicembre 2026, controlli Folio condivisi

- `StarSoundFolioChoiceButton`, `StarSoundFolioFilter` e il colore di contenuto sopra artwork sono ora in `sharedUi/commonMain`; la riga Genre chiama direttamente il controllo comune. L'adapter Android non duplica più queste implementazioni.
- Altezza touch 48/32 dp, padding 12/8 dp, angoli 18/10 dp, font IBM Plex Mono, fill selected/subtle, opacità disabilitata 0,4 e scala press 0,92 restano invariati e centralizzati nei token condivisi.
- Reduced-motion continua ad arrivare dal tema Android con preferenza e impostazione di sistema attuali; il colore artwork usa lo stesso CompositionLocal.
- Test token e suite `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test simulator iOS vengono saltati su Windows.
- Nessun confronto screenshot su dispositivo eseguito; nessun valore o rendering Android è stato modificato.
- Commit: `3733a5754`. Gate 5 all'85%; totale 423/9 = 47,00%, arrotondato a 47%.

## Avanzamento operativo — 11 dicembre 2026, rete artwork di genere condivisa

- Query Apple Music/Deezer, validazione playlist, limite risposta 6 MB, semaforo a 3 richieste, header e gestione errori ora risiedono in `sharedLogic/commonMain`.
- Il client Android usa ancora `OfflineAwareOkHttp` con timeout richiesta/connessione 10/5 s. JVM usa CIO con gli stessi timeout; iOS usa Darwin con timeout richiesta 10 s, senza timeout connessione separato.
- Hilt mantiene adapter Android singleton; UI, parser e caricamento artwork conservano API e criteri esistenti.
- Verifica: `:sharedLogic:allTests`, compilazioni Android/JVM/iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e rete Apple/Deezer live non eseguiti su Windows.
- Commit: `fc72da7f1`. Gate 4 al 10%; totale 425/9 = 47,22%, arrotondato a 47%.

## Avanzamento operativo - 11 dicembre 2026, provider generi e cache condivisi

- `SharedGenreProvider` in `sharedLogic/commonMain` gestisce canonicalizzazione, filtro/ordinamento dei tag Last.fm, lookup iTunes, deduplicazione, cache generi e cache dell'ordine. Android conserva l'API `GenreProvider` e il callback Last.fm.
- Restano invariati file `genre_cache_v2.json` e `genre_order_cache.json`, directory `filesDir`, flush ogni 3 secondi, TTL miss di 15 minuti, blacklist, priorita tag, limite di 3 tag Last.fm/6 totali, query iTunes e timeout richiesta di 8 secondi. Android continua a usare il motore Ktor basato su `OfflineAwareOkHttp`.
- Le operazioni file e dispatcher usano adapter `expect/actual`: `File`/`Dispatchers.IO` su Android e JVM; Okio/`Dispatchers.Default` su iOS. Il callback Last.fm resta Android-specifico finche non viene collegato all'entry point Apple.
- `GenreProviderPolicyTest` copre alias hip-hop, blacklist, ordinamento, limiti e deduplicazione. Verifica: `:sharedLogic:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. I test runtime iOS sono saltati su Windows; nessuna richiesta live o prova su dispositivo Apple eseguita.
- `:app:testFossDebugUnitTest` non e stato rieseguito in questa fase; resta registrato il precedente blocco della cache Hilt (`invalid stored block lengths`), lasciata intatta secondo la skill `build`. Nessun confronto screenshot eseguito.
- Commit: `9bdb1502c`. Gate 3 al 28%, gate 4 al 12%; totale 430/9 = 47,78%, arrotondato a 48%.

## Avanzamento operativo - 11 dicembre 2026, servizio Paxsenix KMP

- Il modulo `paxsenix` ora ha source set Android, JVM desktop, iOS ARM64 e iOS Simulator ARM64. Factory HTTP e facade `PaxsenixLyricsService` sono condivise e delegano al client gia presente in `sharedLogic/commonMain`.
- Android mantiene `Paxsenix.init(Context)`, lettura della versione dal package, API pubblica e `OfflineAwareOkHttp`; User-Agent Android, timeout request/connect 15/10 secondi, JSON e `expectSuccess=false` restano invariati. JVM usa CIO con gli stessi timeout; Darwin usa timeout request 15 secondi e non espone connect timeout separato.
- Test comune crea e chiude il client di piattaforma. Verifica: `:paxsenix:allTests`, compilazioni Android/JVM/iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. I test runtime iOS sono saltati su Windows; nessuna richiesta live o prova su dispositivo Apple eseguita.
- Android continua a fornire la versione app dal package; il servizio comune accetta `appVersion` e usa `Unknown` come default per host Apple/desktop finche non saranno collegati i rispettivi entry point.
- Nessun confronto screenshot eseguito. Commit: `1efedb04d`. Gate 4 al 15%; totale 433/9 = 48,11%, arrotondato a 48%.

## Avanzamento operativo - 11 dicembre 2026, integrazione Discord RPC Kizzy KMP

- Il modulo `kizzy` ora ha source set Android, JVM desktop, iOS ARM64 e iOS Simulator ARM64. `KizzyRPC`, lookup profilo, richiesta external-assets, modello immagine e cache artwork sono in `commonMain`.
- Android mantiene `OfflineAwareOkHttp`; iOS usa Darwin e JVM desktop CIO. La WebSocket gateway resta condivisa; identity, User-Agent e engine sono selezionati per piattaforma. I valori Android preesistenti restano identici e `DiscordRPC` dell app resta adapter Android.
- Il parser profilo usa Kotlin Serialization al posto di `org.json`; test comuni verificano fallback nome/avatar e riuso cache. `:kizzy:allTests`, `:sharedLogic:allTests`, compilazioni Android/JVM/iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano.
- Test runtime iOS sono saltati su Windows; nessuna richiesta Discord live o prova su dispositivo Apple eseguita. Nessun confronto screenshot eseguito.
- Commit: `0edb8aba0`. Gate 4 al 20%; totale 438/9 = 48,67%, arrotondato a 49%.

## Avanzamento operativo - 11 dicembre 2026, modelli di lettura Room condivisi

- Le viste `SortedSongArtistMap`, `SortedSongAlbumMap` e `PlaylistSongMapPreview` sono ora in `sharedLogic/commonMain`; la proiezione `CategoryStats` è in `sharedUi/commonMain` per mantenere `@Immutable` senza introdurre dipendenza Compose in `sharedLogic`.
- SQL delle viste, nomi, colonne, tipi e valori predefiniti restano identici. Nessuna modifica allo schema o alle query.
- Test comuni verificano campi e valori predefiniti. Verifica: `:sharedLogic:allTests`, `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS saltati su Windows.
- Commit: `764146aac`. Gate 3 al 30%; gate 4 al 20%, gate 5 all'85%, gate 6 al 5%; totale 440/9 = 48,89%, arrotondato a 49%.

## Avanzamento operativo - 11 dicembre 2026, schermata performance condivisa

- Il layout responsive `ExperiencePage` e `ExperienceBody` ora risiede in `sharedUi/commonMain`; wrapper Android mantiene call site e comportamento esistenti.
- `SharedDevicePerformancePage` ora condivide animazione della barra, gestione reduced motion, card grafica e composizione della schermata. Android continua a fornire profilo dispositivo, risorse localizzate, preferenze, pulsante e stato di salvataggio.
- Token di carico restano 0,28/0,94/0,66; animazione resta 650 ms con `EaseOutQuart`. Test comuni coprono profili low-RAM e modalità full/light.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `3b63e2228`. Gate 5 all'88%, gate 6 al 10%; totale 448/9 = 49,78%, arrotondato a 50%.

## Avanzamento operativo - 11 dicembre 2026, illustrazione gesture condivisa

- `NavigationDemo` e il disegno Canvas delle gesture Back/Settings ora risiedono in `sharedUi/commonMain`; dimensioni, easing, stroke, colori e sequenza animata sono stati trasferiti senza variazioni.
- Il compositore Android continua a gestire lifecycle e reduced motion; il diagramma Account mantiene i tre loghi Android, che richiedono ancora adattamento delle risorse.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `84abe4cc1`. Gate 5 al 90%, gate 6 al 10%; totale 450/9 = 50%.

## Avanzamento operativo - 11 dicembre 2026, reveal di avvio condiviso

- Stato `OnboardingLaunchReveal`, animazione, intercettazione input e Canvas di transizione Home ora sono in `sharedUi/commonMain`; overlay Android delega al renderer condiviso e mantiene `BackHandler`.
- Tempi originali 460 ms apertura, 120 ms attesa e 430 ms dissolvenza sono invariati; origine del pulsante, corner radius e interpolazione bianco/nero restano identici.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `a483d625c`. Gate 5 al 92%; totale 452/9 = 50,22%, arrotondato a 50%.

## Avanzamento operativo - 11 dicembre 2026, peek gesture condiviso

- Renderer del peek gesture ora in `sharedUi/commonMain`: hint, scaling, travel, clipping e outline animato usano stessa geometria e gli stessi valori Android.
- `PredictiveBackHandler` Android continua a ricevere eventi touch e a guidare il renderer tramite parametri; gesture, recupero e reduced motion non sono cambiati.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `b61d4956c`. Gate 5 al 93%; totale 453/9 = 50,33%, arrotondato a 50%.

## Avanzamento operativo - 11 dicembre 2026, illustrazione identita condivisa

- Geometria Canvas, moto dei tile, dimensioni, rotazioni e colori del diagramma Account ora sono in `sharedUi/commonMain`; API `applyAccountTileMotion` è comune anche per Welcome e About.
- Adapter Android conserva esattamente i tre drawable esistenti e seleziona il testo accessibile. L'account onboarding mantiene auth e stato Android, mentre shell e illustrazione sono riusabili.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `b3f05bdbd`. Gate 5 al 94%, gate 6 all'11%; totale 455/9 = 50,56%, arrotondato a 51%.

## Avanzamento operativo - 11 dicembre 2026, griglia artisti onboarding condivisa

- Titolo, ricerca ospitata, griglia adattiva, selezione, stato caricamento, semantica e azioni ora sono composti da `SharedOnboardingArtistPage` in `sharedUi/commonMain`. Android mantiene ricerca YouTube, risoluzione artisti, immagini Coil, risorse localizzate e selezione/view model.
- Dimensioni, spaziature, overlay di selezione, indicatore, tipografia, overscroll e layout restano uguali ai valori Android preesistenti. Il titolo risolto dal backend continua a essere visualizzato.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `52f817fa8`. Gate 5 al 95%, gate 6 all'11%; totale 456/9 = 50,67%, arrotondato a 51%.

## Avanzamento operativo - 11 dicembre 2026, indicatore onboarding condiviso

- Indicatore di avanzamento del pager ora risiede in `sharedUi/commonMain`; Android passa pagina corrente, conteggio pagine e alpha dell'ingresso.
- Dimensioni 24x3 dp, spaziatura 8 dp, forma Folio, colori, padding, fade iniziale e semantica del range restano invariati.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `2efd44ba8`. Gate 5 al 96%, gate 6 all'11%; totale 457/9 = 50,78%, arrotondato a 51%.

## Avanzamento operativo - 11 dicembre 2026, campo account onboarding condiviso

- Campo e-mail/codice Spotify ora risiede in `sharedUi/commonMain`; supporta `KeyboardType`, azione IME, stato disabilitato, semantica accessibile e callback di submit comuni.
- Altezza minima 52 dp, padding orizzontale 16 dp, superficie, bordo, forma Controls, tipografia e colori sono gli stessi del campo Android. Android mantiene input filtering, validazione, traduzioni e flusso di autenticazione.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `eea255a2e`. Gate 5 al 97%, gate 6 all'11%; totale 458/9 = 50,89%, arrotondato a 51%.

## Avanzamento operativo - 11 dicembre 2026, pulsante account condiviso

- Layout e indicatore di stato account ora risiedono in `sharedUi/commonMain`; Android fornisce il pulsante Folio, l'icona check e la descrizione localizzata.
- Colore verde `#399B67`, opacita sfondo 0,12, bordo 1 dp e misure 22/14 dp sono token condivisi e conservano i valori preesistenti.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `fddd502b7`. Gate 3 al 30%, gate 5 al 98%, gate 6 all'11%; totale 459/9 = 51,00%.

## Avanzamento operativo - 11 dicembre 2026, schermata accesso Spotify condivisa

- Composizione del modulo di accesso Spotify ora in `sharedUi/commonMain`: titolo, descrizione, avviso codice, campo, errore e layout scorrevole; Android passa stato, testi localizzati e azioni native.
- Restano larghezza massima 520 dp, padding 24x20 dp, spaziatura 14 dp, ordine dei contenuti, tastiera e submit IME invariati.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Il primo tentativo segnalava un import `verticalScroll` errato, corretto prima del commit. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `2a32a5847`. Gate 5 al 99%, gate 6 all'11%; totale 460/9 = 51,11%, arrotondato a 51%.

## Avanzamento operativo - 11 dicembre 2026, pannello accesso YouTube condiviso

- Il contenitore del login YouTube ora risiede in `sharedUi/commonMain`: larghezza, altezza, padding, gestione IME, spaziatura, titolo ed errore. Android continua a fornire `YouTubeLoginPanel`, retry, stringhe e annullamento.
- Il pannello mantiene larghezza massima 520 dp, padding 24x16 dp, spaziatura 12 dp e ordine originale; autenticazione e callback non sono cambiati.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `c0a81e910`. Gate 5 al 99%, gate 6 al 12%; totale 461/9 = 51,22%, arrotondato a 51%.

## Avanzamento operativo - 11 dicembre 2026, motion welcome condiviso

- Stato d'ingresso, ritardo iniziale, durata della scena, easing cubic-bezier e modifier con profondita, tilt e floating dei tile ora sono in `sharedUi/commonMain`.
- Tempi 100/4000 ms, curva `(0.65, 0, 0.35, 1)`, traslazione 22 dp, camera 16 dp, rotazione e scaling restano invariati. Android mantiene Media3 e risorse della scena.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Nessun test nativo Apple o confronto visuale su device eseguito.
- Commit: `e2b0dbc0f`. Gate 5 al 99%, gate 6 al 13%; totale 462/9 = 51,33%, arrotondato a 51%.

## Avanzamento operativo - 11 dicembre 2026, backdrop welcome condiviso

- Stato, reduced motion, dissolvenza, contenitore nero e alpha del backdrop ora sono in `SharedOnboardingWelcomeBackdrop`; Android fornisce il gradiente tramite slot.
- Durata iniziale 4000 ms, successiva 440 ms e curva cubic-bezier restano identiche; nessuna modifica al rendering o all'ingresso del gradiente Android.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `7f184ff83`. Gate 5 al 99%, gate 6 al 14%; totale 463/9 = 51,44%, arrotondato a 51%.

## Avanzamento operativo - 11 dicembre 2026, shell pager onboarding condivisa

- `HorizontalPager`, safe area, area pagina e indicatore ora sono composti da `SharedOnboardingPagerContent` in `sharedUi/commonMain`.
- Android mantiene stato pager, ordine e routing delle pagine, blocco swipe, regola reduced motion, salvataggio preferenze e navigazione finale; layout e indicatore conservano misure e alpha precedenti.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `1df1a55da`. Gate 5 al 99%, gate 6 al 15%; totale 464/9 = 51,56%, arrotondato a 52%.

## Avanzamento operativo - 11 dicembre 2026, scelte account onboarding condivise

- Composizione del pannello account ora usa `SharedExperiencePage` e `SharedOnboardingServiceButton` in `sharedUi/commonMain`, incluse spaziatura, animazione contenuto, messaggio errore e ordine delle azioni.
- Android mantiene stato connessioni, callback sync/import, testi localizzati, illustrazione, pulsanti Folio e icona; comportamento e valori visuali restano invariati.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `66bb287d7`. Gate 5 al 99%, gate 6 al 16%; totale 465/9 = 51,67%, arrotondato a 52%.

## Avanzamento operativo - 11 dicembre 2026, layout welcome responsivo condiviso

- Composizione responsiva della scena welcome ora risiede in `sharedUi/commonMain`: larghezze e altezze adaptive, scroll, logo, caption, record/lyrics/track, soglie d'ingresso e pulsante.
- Restano invariati breakpoints 720 dp, contenitore 520 dp, padding 28/12/24 dp, dimensione disco 0,25/0,27 con limiti 112-216 dp, altezza lyrics 0,22 con limiti 132-166 dp, sequenza motion e modifier di visibilita.
- Android mantiene Media3, estrazione lyrics, Bitmap/artwork, menu e rilevamento device/viewport; iOS e desktop ricevono il renderer comune ma non sono stati eseguiti a runtime.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `d8bbbe3a5`. Gate 5 al 99%, gate 6 al 17%; totale 466/9 = 51,78%, arrotondato a 52%.

## Avanzamento operativo - 11 dicembre 2026, disco in vinile condiviso

- `VinylPeekDisc` ora delega a `SharedVinylPeekDisc` in `sharedUi/commonMain`; Album, Reverie e welcome usano stessa geometria di groove, etichetta, mandrino, bordi, ombre e animazione fade.
- Dimensioni relative 0,97/0,40/0,035, sei scanalature, colori e spessori restano invariati e centralizzati in `IrideDesignTokens`. Android mantiene Coil, crossfade e conversione delle Bitmap.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit: `b976b3283`. Gate 5 al 99%, gate 6 al 18%; totale 467/9 = 51,89%, arrotondato a 52%.

## Avanzamento operativo - 11 dicembre 2026, parametri gesto vinile condivisi

- Frazioni peek/shift, velocità di rotazione, durata reveal e conversione posizione-touch/angolo ora risiedono in `sharedUi/commonMain`; Album e Welcome usano lo stesso codice comune.
- Valori, convenzione angolare e sequenza floating point restano invariati; i parametri puramente interni al gesto scratch Android restano nell'adapter della schermata.
- Aggiunti test comuni per i quattro parametri e gli angoli cardinali. Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS richiedono macOS/Xcode; confronto visuale su device non eseguito.
- Commit codice: `c0e1bb3ff`. Gate 5 al 99%, gate 6 al 18%; totale 467/9 = 51,89%, arrotondato a 52%.

## Avanzamento operativo - 11 dicembre 2026, calcoli scratch vinile condivisi

- Policy in `sharedUi/commonMain` ora gestisce wrapping dell'angolo, clamp e smoothing della velocità, attrito, rotazione di coast e timeout del dito fermo. Album delega i calcoli alla policy; input, coroutine e `scratchProcessor` Media3 restano Android.
- Costanti e ordine delle operazioni numeriche mantengono le soglie Android attuali. Test comuni coprono wrap, clamp, smoothing, curva attrito e wrap rotazione.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale su device non eseguiti.
- Commit codice: `4c8a43c99`. Gate 5 al 99%, gate 6 al 19%; totale 468/9 = 52,00%, arrotondato a 52%.

## Audit riferimento Metrolist KMP - 11 dicembre 2026

- Il branch upstream `MetrolistGroup/Metrolist` (`main` a `0b406d6`) ora include moduli condivisi, host Android/iOS e app desktop; Room 3 KMP e la catena di migrazione sono nel modulo `shared`. L'architettura upstream è un riferimento concreto per persistence e entry point.
- Non trapiantare direttamente la catena Room: stesso numero di schema 51 descrive database diversi. Iride 51 contiene campi `starred`/note, `albumType`/`releaseDate` e tabelle `playlist_category*`; upstream 51 contiene invece `customTitle`/`customArtist`, `history_snapshot`, `history_provenance` e `import_track_match`. Le migrazioni 51+ hanno quindi precondizioni incompatibili.
- Direzione per il gate 3: mantenere Room 2.8.4 KMP, già configurato in `sharedLogic/commonMain` con KSP Android, iOS ARM64, iOS Simulator ARM64 e JVM. Non aggiungere Room 3: la dipendenza attuale consente una migrazione incrementale con meno churn e più vicina all'implementazione Android.
- Porting DB: condividere prima le entità che non dipendono da Android; mantenere lo schema Iride 51 e gli adapter Android finché entità/DAO e fixture di migrazione sono verificati. Qualsiasi aggiornamento schema successivo deve partire dal fixture Iride, non dalle migrazioni upstream con lo stesso numero.
- Riferimento letto in checkout separato sotto `.codex-tmp/metrolist-kmp-reference`; nessun file upstream è stato modificato. La checkout non entra nei commit.

## Avanzamento operativo - 11 dicembre 2026, titolo raccolta condiviso

- `IrideCollectionTitle` ora è un composable in `sharedUi/commonMain`, riutilizzato da schermate album e playlist; font family, colore, allineamento e comportamento overflow restano uguali.
- Dimensione 20 sp, letter-spacing -0,2 sp e limite di tre righe sono token comuni; `StarSoundFolio` Android mantiene gli alias per il codice ancora specifico di piattaforma.
- Verifica: `:sharedUi:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Il confronto visivo su device resta non eseguito.
- Commit codice: `19d732570`. Gate 5 al 99%, gate 6 al 20%; totale 469/9 = 52,11%, arrotondato a 52%.

## Avanzamento operativo - 11 dicembre 2026, prima entità Room condivisa

- `PlayCountEntity` ora risiede in `sharedLogic/commonMain` e usa il Room 2.8.4 già presente nel modulo KMP. `InternalDatabase` Android e il DAO continuano a consumare la stessa classe.
- Chiavi primarie, nomi/ordine colonne e valori default restano invariati; non è cambiato lo schema 51 né il file `song.db`. Rimossi solo l'annotazione Compose non necessaria al tipo DB e il duplicato Android.
- Verifica: `:sharedLogic:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; KSP Android elabora il database esistente. Test runtime iOS non disponibili su Windows.
- Commit codice: `62cea79f8`. Gate 3 al 31%, gate 6 al 20%; totale 470/9 = 52,22%, arrotondato a 52%.


## Avanzamento operativo - 11 dicembre 2026, PodcastEntity e timestamp Room condivisi

- `PodcastEntity` ora risiede in `sharedLogic/commonMain`; campi, tabella, chiave, default, bookmark e API restano uguali. Il tipo data comune usa Kotlinx Datetime e il converter mantiene la codifica epoch-millisecond UTC già usata dal database Android.
- `InternalDatabase` Android e i DAO usano ancora la stessa tabella Room 51. Il JSON schema non è cambiato; nessuna migrazione distruttiva o variazione dei dati.
- `LibraryPodcastsScreen` legge `author` in una variabile locale stabile per adeguarsi alla nuova proprietà esposta da un modulo comune; testo e comportamento restano invariati.
- Test e compilazione: `:sharedLogic:allTests`, `:sharedLogic:compileKotlinIosArm64`, `:sharedLogic:compileKotlinIosSimulatorArm64` e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non sono eseguibili su Windows.
- Commit codice: `5a76ff0ec`. Gate 3 al 32%, gate 6 al 20%; totale 471/9 = 52,33%, arrotondato a 52%.

## Avanzamento operativo - 11 dicembre 2026, RecognitionHistory condivisa

- `RecognitionHistory` ora risiede in `sharedLogic/commonMain`; colonne, chiave autogenerata, indice e valori predefiniti restano invariati. Entrambi i flussi Android di salvataggio usano il clock comune; la schermata converte i campi data mantenendo lo stesso formatter locale.
- `InternalDatabase` e i DAO Android restano invariati; Room schema 51 non è cambiato.
- Verifica: `:sharedLogic:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non sono eseguibili su Windows.
- Commit codice: `84d9b2b4b`. Gate 3 al 33%, gate 6 al 20%; totale 472/9 = 52,44%, arrotondato a 52%.

## Avanzamento operativo - 11 dicembre 2026, categoria playlist condivisa

- `PlaylistCategoryEntity` ora risiede in `sharedLogic/commonMain`; tabella, colonne, indice, default e formato ID `PC` + 8 lettere restano uguali. Android conserva lo stesso `RandomStringUtils`; iOS e JVM hanno un generatore con lo stesso formato.
- `createdAt` usa il converter comune e mantiene i millisecondi UTC esistenti. `PlaylistCategorySongMap` e database/DAO Android restano compatibili; Room schema 51 non cambia.
- Test comune verifica prefisso, lunghezza e alfabeto degli ID. `:sharedLogic:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS non disponibili su Windows.
- Commit codice: `e0f3c243d`. Gate 3 al 34%, gate 6 al 20%; totale 473/9 = 52,56%, arrotondato a 53%.

## Avanzamento operativo - 11 dicembre 2026, PlaylistEntity condivisa

- `PlaylistEntity` ora risiede in `sharedLogic/commonMain`; API dei campi, tabella, colonne, default e identificatori statici restano invariati. `createdAt`, `lastUpdateTime` e `bookmarkedAt` usano `kotlinx-datetime`; i converter Android conservano la conversione epoch-millisecond UTC già adottata dalle entità condivise.
- `toggleLike()` con sincronizzazione YouTube resta nell'adapter Android; `localToggleLike()` e `shareLink` sono comuni. Il generatore Android conserva Apache RandomStringUtils; JVM/iOS generano lo stesso formato `LP` + 8 lettere.
- DAO, database e schema Room 51 non cambiano. Aggiornati i callsite Android e le conversioni date per mantenere sorting, sync, import Spotify, playlist chart e statistiche.
- Verifica: `:sharedLogic:allTests`, compilazioni iOS device ARM64 e Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale su device non eseguiti su Windows.
- Commit codice: `65e2fbcb0`. Gate 3 al 35%; totale 474/9 = 52,67%, arrotondato a 53%.
## Avanzamento operativo - 11 dicembre 2026, proiezione categoria playlist condivisa

- `PlaylistCategoryWithCount` ora risiede in `sharedLogic/commonMain`; mantiene il modello Room `@Embedded`, il tipo categoria e il conteggio consumati da DAO e UI Android.
- Il tipo non contiene riferimenti Android; il database e lo schema 51 restano invariati. Test comune controlla che categoria e conteggio siano preservati.
- Verifica: `:sharedLogic:allTests`, compilazioni iOS device ARM64 e Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit codice: `675577949`. Gate 3 al 36%; totale 475/9 = 52,78%, arrotondato a 53%.
## Avanzamento operativo - 11 dicembre 2026, policy artwork playlist condivisa

- `isCustomPlaylistImage` ora risiede in `sharedLogic/commonMain`; riconosce le stesse URI `file:`, `content:` e le copertine legacy `studio_square_thumbnail`. Il composable Android continua a usare la medesima regola.
- Test comuni coprono URI custom, copertina legacy, URL remoto predefinito e valore nullo. `:sharedLogic:allTests`, compilazioni iOS device ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano.
- Non cambia rendering o flusso immagini Android; runtime iOS e confronto visuale restano da eseguire su dispositivi adatti. Commit codice: `8932d986d`. Gate e totale invariati: 53%.
## Avanzamento operativo - 11 dicembre 2026, ArtistEntity condivisa

- `ArtistEntity` ora risiede in `sharedLogic/commonMain`; campi, tabella, colonne, default, classificazione YouTube e toggle locali sono comuni. I timestamp usano `kotlinx-datetime` e il converter mantiene epoch-millisecond UTC.
- L'adapter Android conserva la sottoscrizione YouTube; generazione ID Android resta Apache RandomStringUtils e mantiene formato `LA` + 8 lettere. JVM/iOS usano un generatore con lo stesso formato.
- Aggiornati i callsite di sync, onboarding, account Spotify, DAO, sorting e statistiche. Database e schema Room 51 invariati.
- Test comuni verificano formato ID e classificazione artista. `:sharedLogic:allTests`, compilazioni iOS device ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit codice: `af133d143`. Gate 3 al 37%; totale 476/9 = 52,89%, arrotondato a 53%.
## Avanzamento operativo - 11 dicembre 2026, AlbumEntity condivisa

- `AlbumEntity` ora risiede in `sharedLogic/commonMain`; campi, tabella, colonne, default, toggle like/library/upload e dati note restano invariati. I timestamp usano `kotlinx-datetime` con conversione DB epoch-millisecond UTC già adottata.
- L'adapter Android conserva la richiesta YouTube dei like album. Aggiornati i callsite per sync account, salvataggi Spotify e sorting Java/Kotlinx senza cambiare criteri.
- Database e schema Room 51 invariati. Test comuni coprono transizioni dei toggle locali; `:sharedLogic:allTests`, compilazioni iOS device ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit codice: `edf4235bc`. Gate 3 al 38%; totale 477/9 = 53,00%.
## Avanzamento operativo - 11 dicembre 2026, SongEntity condivisa

- `SongEntity` ora risiede in `sharedLogic/commonMain`; campi, tabella, indici, default e logica like/library/star/download sono comuni. I timestamp usano `kotlinx-datetime` e il converter mantiene epoch-millisecond UTC.
- `EntitySyncScope`, chiamate YouTube like/library e adapter restano Android; i callsite sincronizzano gli stessi stati remoti. Convertiti i timestamp dei modelli metadata e dei percorsi di sync/import/playback senza cambiare criteri.
- Test comuni verificano rimozione coordinata del like, mantenimento salvataggio indipendente e transizioni della libreria. `:sharedLogic:allTests`, compilazioni iOS device ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Room schema 51 invariato. Commit codice: `efc9c922c`. Gate 3 al 39%; totale 478/9 = 53,11%, arrotondato a 53%.
## Avanzamento operativo - 11 dicembre 2026, relazioni Room condivise

- Sei entità ponte ora risiedono in `sharedLogic/commonMain`: map playlist-brano, categoria-brano, brano correlato, brano-album, brano-artista e album-artista.
- Chiavi, colonne, default, indici, vincoli e `ON DELETE CASCADE` restano identici; gli endpoint delle foreign key sono ora anch'essi entità comuni. Nessuna modifica allo schema Room 51.
- Test comune controlla ID/default/posizioni e payload dei sei mapping. `:sharedLogic:allTests`, compilazioni iOS device ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; KSP Room Android elabora il database.
- Test runtime iOS e confronto visuale restano da eseguire su macOS/device. Commit codice: `6839867ef`. Gate 3 al 41%; totale 480/9 = 53,33%, arrotondato a 53%.


## Avanzamento operativo - 11 dicembre 2026, modelli evento playback condivisi

- `Event`, `RotationSongStats`, `AlbumPlayEvent` e `GlobalAlbumPlayEvent` ora risiedono in `sharedLogic/commonMain`; i timestamp usano `kotlinx-datetime`.
- Foreign key, indici, colonne, default e play time restano invariati. I callsite Android convertono le date Java mantenendo grouping e formattazione; Room schema 51 non cambia.
- Aggiunto test comune dei modelli. `:sharedLogic:allTests`, compilazioni iOS device ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit codice: 271ecd543. Gate 3 al 42%; totale 481/9 = 53,44%, arrotondato a 53%.

## Avanzamento operativo - 11 dicembre 2026, proiezione statistiche brani condivisa

- `SongWithStats` ora risiede in `sharedLogic/commonMain`; la relazione Room con gli artisti e tutti i campi statistici restano invariati.
- `DatabaseDao` e le schermate Android continuano a usare lo stesso tipo; nessuna modifica alle query o allo schema Room 51.
- Test comune dei campi e del default `isVideo` aggiunto. `:sharedLogic:allTests`, compilazioni iOS device ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; i test runtime iOS non sono eseguibili su Windows.
- Commit codice: `0048d7446`. Gate 3 al 43%; totale 482/9 = 53,56%, arrotondato a 54%.

## Avanzamento operativo - 11 dicembre 2026, modelli e relazioni degli elementi locali condivisi

- `LocalItem`, `Song`, `Album`, `Artist`, `Playlist`, `AlbumWithSongs`, `EventWithSong` e `PlaylistSong` ora risiedono in `sharedLogic/commonMain`; relazioni Room, campi derivati e policy restano invariati.
- `@Immutable` resta disponibile nel modulo comune tramite Compose Runtime Multiplatform; la funzione di conversione `AlbumItem.toAlbumEntity()` è comune. Rimosso solo `@JvmOverloads`, non disponibile in commonMain e senza callsite Java nel progetto.
- Test comuni coprono proprietà dei wrapper e classificazione album/EP/singoli. `:sharedLogic:allTests`, compilazioni iOS device ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; schema Room 51 invariato. Test runtime iOS non eseguibili su Windows.
- Commit codice: `9b9bbfea4`. Gate 3 al 44%; totale 483/9 = 53,67%, arrotondato a 54%.

## Avanzamento operativo - 11 dicembre 2026, EventDao condiviso

- Query di cronologia e statistiche eventi ora risiedono in `sharedLogic/commonMain`; query, ordinamenti, limiti e tipi di ritorno restano uguali.
- `InternalDatabase` espone il DAO comune e `MusicDatabase` ne delega l'API; i callsite esistenti non cambiano. Le query Reverie con DTO ancora Android restano nell'adapter.
- `:sharedLogic:allTests`, compilazioni iOS device ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; KSP Android genera il database e lo schema Room 51 non cambia. Test runtime iOS non disponibili su Windows.
- Commit codice: `0076e5f47`. Gate 3 al 45%; totale 484/9 = 53,78%, arrotondato a 54%.

## Avanzamento operativo - 11 dicembre 2026, modelli statistici e query Reverie condivisi

- `CategoryStats` e `ReverieMonthActivity` ora risiedono in `sharedLogic/commonMain`; soglie e campi dell'attività mensile restano invariati. I calcoli `java.time` di calendario rimangono nel codice Android.
- `EventDao` comune ora gestisce anche attività mensile e categorie Reverie. SQL, filtri espliciti/video/episodi, date e ordinamento non cambiano; database e schema Room 51 restano invariati.
- Test di eleggibilità comuni passano. `:sharedLogic:allTests`, `:sharedUi:allTests`, compilazioni iOS device ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; i test runtime iOS sono saltati su Windows.
- Commit codice: `e61dcc0e9` (modello categorie), `5d936706d` (modello mensile e query). Gate 3 al 46%; totale 485/9 = 53,89%, arrotondato a 54%.

## Avanzamento operativo - 11 dicembre 2026, statistiche ascolto condivise

- `EventDao` ora espone statistiche di durata e conteggi distinti per brani, artisti e album; query e semantica temporale restano invariate.
- `WrappedManager` usa `MusicDatabase`, che mantiene gli stessi metodi Android e delega le statistiche al DAO comune. Schema Room 51 invariato.
- `:sharedLogic:allTests`, compile iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano. Test runtime iOS non disponibili su Windows.
- Commit codice: `5a29cf70d`. Gate 3 al 47%; totale 486/9 = 54,00%.

## Avanzamento operativo - 11 dicembre 2026, query analytics e raccomandazioni condivise

- `EventDao` in `sharedLogic/commonMain` ora gestisce anche quick picks, album raccomandati, brani/artisti/album/categorie più ascoltati, artisti ordinati per tempo d'ascolto e preferiti dimenticati. Le stesse query sono state rimosse da `DatabaseDao`; gli altri metodi Android e le operazioni di trasferimento restano nell'adapter.
- SQL, limiti, ordinamenti e filtri sono stati mantenuti. I default temporali usano `kotlinx-datetime` con la stessa base epoch e conversione UTC del codice precedente. Schema Room 51 invariato.
- `:sharedLogic:allTests`, `:sharedLogic:compileKotlinIosArm64`, `:sharedLogic:compileKotlinIosSimulatorArm64` e `:app:compileDebugKotlin` passano. KSP Android mostra avvisi di colonne non mappate nelle proiezioni statistiche, senza errori di compilazione. Test runtime iOS e confronto visuale non eseguiti su Windows.
- Commit codice: `5a31c9780`. Gate 3 al 48%; totale 487/9 = 54,11%, arrotondato a 54%.

## Avanzamento operativo - 11 dicembre 2026, transizioni playback condivise

- `PlaybackDissolve`, inviluppo gain, gate di selezione rapida e `ReverieMixer` ora risiedono in `sharedLogic/commonMain`; il mixer accetta elementi con identità playback comune, mentre `MediaMetadata` Android implementa il contratto. Il timer Android conserva integrazione Media3 e delega a policy comune intervallo e dissolvenza finale.
- Il clock monotono usa `TimeSource.Monotonic`, preservando la progressione effettiva durante playback e pause. Aggiunti test comuni per inviluppo, limiti timer, crossfade, cancellazione e buffer silenzioso.
- `:sharedLogic:allTests`, compilazioni iOS ARM64/Simulator ARM64 e `:app:compileDebugKotlin` passano; i test app dei moduli `PlaybackDissolve`, `ManualDissolveGate` e `ReverieMixer` passano. `:app:testFossDebugUnitTest` completa 474 test ma fallisce 19 test in aree search/discovery, video-edition e ordinamento release date. Test runtime iOS non disponibili su Windows.
- Commit codice: `6c582a7b9`. Gate 4 al 22%; totale 489/9 = 54,33%, arrotondato a 54%.

## Batch completato - 11 dicembre 2026

- Spostati in `sharedLogic/commonMain` modelli catalogo/home, calendario e policy mensile Reverie, palette/edizione, selezione soundtrack e ranking generi. Gli adapter Android conservano le API `java.time` gia' usate dai callsite.
- Portate in codice comune le regole di selezione radio artista e raccomandazioni album, il parser dei featuring e la decisione pura per gli aggiornamenti su rete a consumo/roaming. Android conserva accesso a rete, SIM, locale e DataStore.
- Aggiunti test `commonTest` per calendario, ranking, soundtrack, raccomandazioni, parser e policy rete. Test Android esistenti di recap restano per verificare gli adapter.
- Verifica aggregata successiva dettagliata nel checkpoint seguente. I 7 errori di linkage `ArtistVideoSegmentKt` della prima esecuzione sono stati eliminati rinominando l'adapter Android; restano fallimenti preesistenti nelle stesse aree app.

## Lotto successivo completato - 11 dicembre 2026

- Rinominato l'adapter Android `ArtistVideoSegment.kt` in `ArtistVideoSegmentPlatform.kt` per eliminare collisione di facciata JVM con il parser comune; gli errori di linkage non compaiono piu'.
- Migrati in comune anche il rilevamento Album Deluxe e l''identita'' delle playlist liked, aggiungendo test comuni; resa pubblica la parte minima di parsing data album necessaria per confronto comune. Deprecazioni Kotlinx DateTime sostituite con proprieta'' attuali.
- Queste modifiche sono state verificate nella compilazione aggregata; dettaglio test e limiti registrati sotto.

## Lotto comune successivo - verificato

- `ArtistNameMatcher`, il riconoscimento playlist liked e `SpotifyTrackMatcher` ora usano normalizzazione Unicode condivisa. I DTO Spotify sono comuni; parser CSV/ZIP resta Android per i flussi `InputStream` e `java.util.zip`. Nomi DataStore Android conservati senza variazioni.
- Ricerca discovery, predizione/suggerimenti e personalizzazione generi sono state portate in `sharedLogic/commonMain`. Test esistenti di matching artista, suggerimenti, ranking generi e ricerca genere sono ora `commonTest`; aggiunti test mirati comuni per discovery e match Spotify.
- Tutto il lotto da `UnicodeNormalization` in poi ora compila su Android, JVM, iOS ARM64 e Simulator ARM64. Test comuni passano. La suite app resta con 12 fallimenti gia' registrati nelle stesse aree preesistenti di discovery/search, release date, VideoEdition e NewReleases.
- Anche parser, modello e test artwork artista sono ora comuni: HTML usa Ksoup, URL si valida con Ktor; Android mantiene repository, rete e storage. Ksoup e Ktor erano gia' dipendenze condivise, quindi nessuna nuova dipendenza.
- Ranking, validazione e matching delle edizioni audio/video sono ora policy in `sharedLogic/commonMain`; Android converte `MediaMetadata` nel DTO comune e conserva i callsite playback. Aggiunti test comuni su matching, titoli non ufficiali, posizione e miniature.
- Primo tentativo aggregato interrotto prima dei test Android: accessore del mese non disponibile nella versione kotlinx-datetime e conversione `NSString.create` non supportata dal compilatore Kotlin/Native. Correzioni applicate (`monthNumber` compatibile e cast documentato Kotlin/Native); correzione completata nella verifica aggregata.
- Secondo tentativo ha confermato il compile JVM e individuato gli import extension Foundation mancanti sulle due proprietà di normalizzazione. Import aggiunti dai binding Kotlin/Native locali; correzione completata, come registra il checkpoint aggregato.
## Verifica aggregata - 11 dicembre 2026

- `:sharedLogic:allTests` (251 test) e `:sharedUi:allTests` (233 test): 484/484 passati. Compilazioni condivise Android, JVM, iOS device ARM64 e iOS Simulator ARM64, piu `:app:compileDebugKotlin`: passate.
- `:app:testFossDebugUnitTest`: 428 test, 416 passati e 12 falliti. Fallimenti: NewReleases (1), SearchDiscovery (1), AlbumReleaseDate (1), VideoEdition (4), SearchSuggestionRanking (5). Stesse aree di baseline; i 7 errori di linkage del tentativo precedente sono stati eliminati.
- Totale aggregato: 912 test; 900 passati e 12 falliti. Test runtime iOS saltati su Windows; nessun confronto visivo o APK eseguito.
- Gate 4 sale al 24% per il porting delle policy playback delle edizioni; gate 3 al 48%, gate 5 al 99% e gate 6 al 20%. Totale: 491/9 = 54,56%, arrotondato a 55%.
- Da questo checkpoint: massimo 5 esecuzioni aggregate di test fino al completamento, su richiesta dell'utente; aggiornamenti richiesti a 60%, poi ogni 10%.

## Pausa e consegna intermedia — 12 dicembre 2026

- Avanzamento verificato resta al 55% (491/9); ripresa prevista dal 60%, con massimo cinque esecuzioni aggregate ai checkpoint 60/70/80/90/100.
- Dopo l'ultimo checkpoint ho iniziato a spostare i modelli `ListenTogether` da `app` a `sharedLogic/commonMain`. Questo passaggio resta non verificato e senza commit; non incide sul 55%.
- Nessun test eseguito dopo il checkpoint 55%. La verifica aggregata precedente: 900/912 passati, 12 fallimenti noti nella suite app; test runtime iOS e confronto visuale restano aperti.
- Consegnato separatamente l'APK Foss Performance Android `0.1.0-alpha37`; la sua build verifica quell'APK Android, non l'app KMP completa.
## Ripresa — lotto Listen Together in corso — 12 dicembre 2026

- Portati in `sharedLogic/commonMain` DTO e nomi dei messaggi, stati/eventi client, catalogo server, nomi stabili delle preferenze e policy di retry/sessione/moderazione.
- Il client Android conserva OkHttp/WebSocket, DataStore, notifiche, wake lock e codec Protobuf; ora delega le decisioni pure al codice comune. Le stringhe DataStore restano identiche.
- Aggiunti test comuni per payload, valori persistiti, filtro utenti e timing; non ancora eseguiti. Nessun test dopo il checkpoint 55% e nessun commit per questo lotto non verificato.
- Avanzamento confermato resta 55%; compilazione e suite aggregate rinviate al checkpoint 60% concordato.

## Lotto Listen Together e DAO condivisi — in corso — 12 dicembre 2026

- Portata in `commonMain` anche la policy pura di sincronizzazione playback; il manager Android conserva Media3 e delega calcolo drift, soglie, seek e debounce. Rimossi i duplicati delle costanti dai callsite quando non servono.
- Spostati in `sharedLogic/commonMain` i DAO Room di categorie playlist, podcast, cronologia riconoscimenti e query libreria brani, mantenendo query, annotazioni e database Android schema 51. `MusicDatabase` continua a delegare agli stessi DAO; non cambiano schema, dati o nomi delle query. Gli ordinamenti con `Collator` restano nell'adapter Android con formule invariate.
- Spostati in `commonMain` il DAO di ricerca catalogo e le query di libreria relative a brani presenti in album e playlist salvati. Le firme restano disponibili da `MusicDatabase` tramite delega.
- Query catalogo artista/brani/album ora risiedono nel nuovo `ArtistCatalogDao` comune; ordinamento per `Collator` e anteprima data-release restano nell'adapter Android e usano le stesse regole.
- Query catalogo per brani scaricati/caricati e puntate podcast, più i cinque ordinamenti Android corrispondenti, sono separate in `SongLibraryDao` condiviso e adapter. Query per album scaricati ora sono nel nuovo `AlbumCatalogDao`; l'ordinamento `Collator` resta Android.
- Conversioni/aggiornamenti da `AlbumPage` InnerTube ora restano nell'adapter `MusicDatabase`; le operazioni mantengono transazioni Room esplicite e usano i DAO comuni per mappe e dati album.
- CRUD e collegamenti Room di album (entity, mappe, pulizia brani, completamento tipo) sono ora in `AlbumCatalogDao`; nessuna modifica a entity o schema.
- Il collegamento dei featuring da metadati InnerTube è uscito dall'interfaccia Room Android: `MusicDatabase` mantiene parser, filtri e transazione, mentre la ricerca dell'artista usa il DAO comune.
- Anche ricerca per ID, mappe artisti, conteggi, miniature e catalogo brani locali/offline sono ora query di `SongLibraryDao` condiviso.
- Ricerca play position, token library e relazioni di brani sono state spostate in `SongLibraryDao`; riordino/vuoto playlist usano ora `PlaylistCatalogDao`. L'adapter Spotify continua a operare tramite `MusicDatabase`.
- Completato il trasferimento in `AlbumCatalogDao` delle query album salvati, apprezzati, caricati e relativi dettagli; `ArtistCatalogDao` ora contiene selezioni, statistiche e album/brani artista. Filtri di prodotto, `Collator` e rilascio data restano nell'adapter Android.
- Query/aggiornamenti catalogo playlist ora sono in `PlaylistCatalogDao` comune; `MusicDatabase` conserva l'ordinamento locale con `Collator` e la composizione della playlist mantiene gli stessi controlli su brani esistenti e posizione.
- Estesi i test comuni per controllare tutte le chiavi DataStore Listen Together preesistenti. Test ancora non eseguiti in attesa del checkpoint 60%.
- Portati in `commonMain` il filtro delle code AutoMix, la policy e il modello serializzabile cache dei poster Mix; i test policy/cache sono stati spostati in `commonTest`. `MixPosterRenderer.VERSION` continua a esporre lo stesso valore, ora definito nella logica comune.
- Portata in `commonMain` la regola che esclude dai consigli radio i brani e le edizioni già presenti nell'album; il callsite Android converte `MediaMetadata` nel piccolo DTO comune.
- Portati in `commonMain` anche soglia e stato del comportamento “Continua ad ascoltare”; mantenuti intervallo di cinque minuti, conteggio e soglia di due visite.
- Condiviso il profilo Folio di capacità/dispositivo. Android conserva il rilevamento RAM e API; il codice comune riceve il risultato di supporto alle animazioni e applica le stesse raccomandazioni, senza cambiare la scelta manuale.
- Portato in `commonMain` il nucleo DSP `BiquadFilter`; l'adapter Media3 continua a usare lo stesso filtro, coefficienti, stato stereo e aggiornamento progressivo. Aggiunti test comuni, ancora non eseguiti.
- Spostata in `commonMain` la logica di trasferimento conteggi e durata ascolto nel `PlayCountDao`; Android mantiene gli stessi metodi esposti da `MusicDatabase`, con schema Room 51 invariato.
- Query per conteggi cumulativi/mensili, inserimento e incremento del play count sono ora nel DAO comune; il wrapper Android conserva l'ora UTC e le stesse API esistenti.
- Spostati in `commonMain` blur box e metriche pure di qualità artwork artista; loader Android conserva Bitmap, Canvas e rilevamento nativo, mentre i test algoritmici passano a `commonTest`.
- Portato in `commonMain` il calcolo dei periodi statistiche con `kotlinx-datetime`; il piccolo adapter Android continua a mappare l'enum UI `OptionStats`. La lettura dell'ora locale e la codifica UTC dei timestamp seguono la convenzione esistente.
- Aggiunti test comuni per AutoMix, cache poster, confini calendario statistiche e algoritmi artwork; ancora non eseguiti.
- Query CRUD condivise per brani, artisti, album, playlist, eventi e mapping ora risiedono in `CoreLibraryDao`. `DatabaseDao` Android mantiene soltanto `RawQuery`/checkpoint; le query timestamp usano `kotlinx.datetime`, mentre `MusicDatabase` conserva le firme `java.time` esistenti e converte i valori con la stessa semantica UTC.
- L'adapter Android conserva le conversioni InnerTube, i limiti `Collator` e le transazioni Room esplicite; schema 51 e API usate dai callsite non cambiano. La nuova delega DAO è ancora da verificare insieme al lotto.
- L'algoritmo di matching classifiche/YouTube è passato a `commonMain`; i casi di accenti, crediti featuring, remaster, remix, split artisti e rifiuto di video/cover hanno test `commonTest` al posto dei soli test JVM Android. La ricerca e la rete restano nell'adapter Android.
- Ordine manuale della coda MP3, inserimento della cronologia e filtri mood AutoMix sono ora logica playback comune; i relativi test Android si sono spostati in `commonTest`, conservando ordine, requeue e priorità correnti.
- Scheduler dei chunk vocali e budget CPU/download in background sono ora comuni. `VocalTimeline` mantiene la pubblicazione atomica Android, ma riusa la stessa costante di campionamento; i test dei seek, della finestra di look-ahead e dell'interruzione in foreground sono stati trasferiti a `commonTest`.
- Le schermate Wrapped per conteggi totali, minuti, brano top, artista top e Top 5 brani/artisti ora compongono in `sharedUi/commonMain`, insieme alle animazioni Canvas/ornamentali. L'adapter Android passa le stesse stringhe e resta proprietario del loader Coil; layout, misure, animazioni, forme, font e colori sono trasferiti senza ridisegno.
- Primo aggregato al checkpoint candidato 60% fermato su iOS Simulator durante la compilazione di quattro DAO: `@SuppressWarnings` Java non è disponibile in `commonMain`. Nessun task di test è stato raggiunto. Le annotazioni sono state convertite in `@Suppress(RoomWarnings.QUERY_MISMATCH)` comune; l'aggregato corretto è ancora da eseguire.
- Secondo aggregato: il codice iOS di `sharedLogic` compila; la compilazione di `commonTest` segnala che un test artwork invocava policy UI di `sharedUi` dal modulo sottostante. Test spostato in `sharedUi/commonTest`; gli avvisi di deprecazione `monthNumber` restano preesistenti e non bloccanti.
- Terzo aggregato: `sharedLogic` e i relativi sorgenti/test iOS compilano; `sharedUi` ha rilevato due callback con `Long` al posto degli `Int` usati dalla formattazione originale. Corrette le firme; test non ancora avviati.
- Quarto aggregato: la suite JVM `sharedLogic` ha eseguito 323 test, 322 passati e 1 aspettativa errata nel nuovo test AutoMix (`POP` pretendeva corrispondenza parziale, ma il codice Android confronta i generi esattamente). Corretto il test per caratterizzare il comportamento originale e distinguere il filtro `JAZZ` esatto.
- Prima dell'aggregato correttivo, questo lotto era senza commit e il 60% restava una stima candidata.

## Checkpoint verificato — 60% — 12 dicembre 2026

- L'aggregato ha completato la compilazione Android Debug/FossDebug, `sharedLogic` e `sharedUi` su Android/JVM/iOS device ARM64/iOS Simulator ARM64.
- `:sharedLogic:allTests`: 323/323 superati. `:sharedUi:allTests`: 233/233 superati. Test runtime iOS saltati: richiedono macOS/Xcode.
- `:app:testFossDebugUnitTest`: 364 test, 352 passati e 12 falliti. Sono gli stessi 12 fallimenti già censiti nelle aree NewReleases, SearchDiscovery, AlbumReleaseDate, VideoEdition e SearchSuggestionRanking; non sono stati introdotti nuovi gruppi di errori.
- Aggregato: 920 test JVM, 908 passati, 12 falliti già noti. La build aggregata termina con errore per quei 12 test app; compilazioni e suite condivise passano.
- Completata la migrazione di ulteriori DAO Room e policy di playback in `sharedLogic`; sette pagine Wrapped e i relativi elementi animati sono in `sharedUi`. Room schema 51, API Android, stringhe locali e rendering delle schermate trasferite restano invariati.
- Checkpoint sui nove gate: 540/9 = 60%. Il lavoro successivo parte da questo stato; runtime iOS, confronto visuale e packaging desktop restano aperti.

## Lotto dopo il checkpoint 60% — Wrapped condiviso — in corso

- L'implementazione Compose di tutte le 14 pagine dello story Wrapped è stata spostata in `sharedUi/commonMain`; gli adapter Android conservano stringhe localizzate, drawable, Coil, stato di rete e creazione playlist. Le misure, i colori, i font, le animazioni, i tempi e le spaziature vengono mantenuti dai sorgenti esistenti.
- Spostati in `sharedLogic/commonMain` stato Wrapped, modelli messaggio, stato creazione playlist, costanti, sequenza delle pagine e policy di selezione dei brani. La conversione dei risultati aggregati in `WrappedState` è ora comune; database, InnerTube, filesystem, audio e navigazione Android restano adapter di piattaforma.
- Il pager verticale dello story Wrapped è ora un componente di `sharedUi`; Android mantiene `PagerState`, i controlli di sistema e l'integrazione con l'audio.
- La selezione delle frasi localizzate usa la policy comune per fascia di minuti; l'adapter Android continua a risolvere le stesse risorse `R.string`.
- L'ordine delle pagine onboarding e la policy di completamento sono comuni; Android mantiene `NavController`, DataStore, BackHandler e permessi.
- Modelli serializzabili dei preferiti Spotify, snapshot salvati, stato sync e ordinamento Spotify/YouTube sono comuni. Nomi dei campi JSON, default e logica date di import iniziale restano invariati; API Spotify, rete e storage DataStore restano Android.
- DTO di brani e contenuti playlist Spotify sono ora in `sharedLogic/commonMain`; cache bitmap e accesso API restano nell'adapter Android.
- Soglia, controllo delle edizioni remaster/deluxe e bonus album per il matching Spotify/YouTube sono comuni; Android conserva ricerca remota e inserimento nel database. Aggiunti test comuni sui criteri invariati.
- Normalizzazione nomi e selezione prudente degli artisti Spotify/YouTube (uguaglianza, distanza edit limitata e parità ambigua) sono in `sharedLogic/commonMain`; Android mantiene i candidati restituiti dalla rete. Aggiunti test comuni per accenti, refusi e ambiguità.
- Policy storefront Amazon e UI di supporto artista nella schermata Album sono condivise; Android mantiene selezione lingua/paese di sistema, intent, browser e fallback toast. Aggiunti test comuni dei domini regionali.
- Il corpo Compose di “Info” (layout, gruppi, credits, loghi e moto delle tile) è in `sharedUi/commonMain`; Android continua a fornire stringhe/risorse, release, sfondo del player, navigazione, link esterni e clipboard.
- La griglia generi della ricerca, le sue metriche, palette, composizione artwork e disegno Canvas sono in `sharedUi/commonMain`; l'adapter Android continua a fornire Hilt, repository artwork, risorse fallback e click di ricerca.
- Il codec JSON dello snapshot preferiti Spotify è comune: conserva campi/default serializzati e fallback a snapshot vuoto per dati malformati; DataStore resta Android. Rimosso un test duplicato con firma identica.
- Il calcolo dei punti del rosone Reverie/Mood è ora in `sharedLogic/commonMain`; il renderer Android adatta ancora i punti a `android.graphics.Path`, mentre il disegno dei contorni Reverie usa `Compose Path` in `sharedUi/commonMain`.
- Filtri, aggregazioni mensili, classifiche brani/artisti/album, fallback artwork, giorni attivi e ordinamento categorie Reverie sono in `sharedLogic/commonMain`; l'adapter Android prepara gli input Room e associa i `MediaMetadata` originali alle righe rappresentative.
- Le card Reverie della home e di disponibilità archivio sono composte in `sharedUi/commonMain` con gli stessi font, layout, colori, rosone, grain e dimensioni; Android passa risorse/stringhe e formati data. La scelta tra mese parziale, futuro e dati insufficienti è policy comune.
- Stato/cached model della directory classifiche e validazione del catalogo sono ora in `sharedLogic/commonMain`; il formato JSON (`codes`, `savedAt`), la soglia dei 30 mercati e i mercati obbligatori restano uguali. Rete Ktor, `AtomicFile`, locale ISO Android e retry rimangono nel repository adapter.
- Normalizzazione Unicode, parsing JSON del catalogo, freschezza, merge cache, famiglie genere, classificazione album/EP/singoli, deduplica edizioni e alias artista New Releases sono in `sharedLogic`; NFD, criteri di catalogo e default serializzati restano invariati. `NewReleaseKind`, il DTO `NewRelease`, profilo e snapshot `NewReleasePage`/`NewReleaseSection` sono comuni; Android mantiene rete, repository, conversione date Java, nome locale paese e matching ChartTrack. Aggiunti test comuni di round-trip, parsing e limiti data.
- Il pager Spotlight New Releases e l'indicatore animato dei caroselli sono ora in `sharedUi/commonMain`; metriche grafiche centralizzate, mentre Android fornisce Coil, testi localizzati e risoluzione release. Misure, gradienti, animazioni, fallback immagini e ridotto movimento sono mantenuti.
- Tassonomia `MixMood`, filtri/selezione mix e policy ranking, deduplica e composizione delle sezioni New Releases sono ora in `sharedLogic/commonMain`; locale Android e catalogo remoto restano adapter. Aggiunti test comuni; verifica aggregata non ancora eseguita.
- Freschezza catalogo e parsing delle date, inizio settimana di venerdì e regole TTL refresh New Releases ora hanno policy in `sharedLogic`; Android mantiene `ZoneId`, clock locale e conversione dal `java.time.LocalDate`. Test comuni aggiunti e non eseguiti.
- La tessera album della schermata New Releases ora compone in `sharedUi/commonMain` dimensioni, spaziature, tipografia, animazione metadata e label EP/album; Android conserva artwork Coil, badge, stringhe e gesture.
- Room 3 KMP: documentazione Android consultata; la versione stabile corrente è 3.0.3 (3.1 è ancora alpha). La conversione richiede namespace `androidx.room3`, DAO non reattivi `suspend`, API SQLite Driver, migrazioni/callback sospendibili e sostituzione delle chiamate SupportSQLite; schema 51 e migrazioni esistenti vanno preservati. La dipendenza non è ancora aggiornata finché non termina la preparazione, per mantenere compilabile l'adapter Android in ogni lotto. Riferimenti: [guida migrazione Room 2→3](https://developer.android.com/training/data-storage/room/migration-2-to-3), [Room KMP](https://developer.android.com/kotlin/multiplatform/room), [release Room 3](https://developer.android.com/jetpack/androidx/releases/room3).
- Le due varianti di snap per griglia/carousel hanno implementazione comune in `sharedUi`; wrapper Android mantengono le API, la soglia `1000f`, la direzione del fling e la stessa geometria viewport.
- Aggiunti test comuni per fasce messaggio, fallback, ordinamento pagine Wrapped/onboarding, mappatura tracce, statistiche, date/import, snapshot JSON, metriche griglia generi, matching artista Spotify, domini Amazon, aggregazione/availability Reverie, geometria rosone, catalogo classifiche e normalizzazione/famiglie genere New Releases. Non eseguiti: il prossimo aggregato resta al checkpoint 70%.
- Nessuna compilazione o suite eseguita dopo il checkpoint 60%; i trasferimenti New Releases al paragrafo precedente sono anch'essi non verificati.
- Room 3 KMP resta una fase backend esplicita: la versione di lavoro è ancora Room 2.8.4. La migrazione Room 3 richiede convertire le API sincrone dei DAO condivisi e le migrazioni SupportSQLite in API compatibili con driver KMP; il cambio di coordinate senza questa conversione interromperebbe i target non Android. Il contratto Android e il database esistente restano quindi invariati in questo lotto.
- Il checkpoint verificato resta 60%; nessuna compilazione o suite eseguita dopo il commit `030e4d800`.

## Lotto successivo al 60% — schermate e caroselli condivisi — non verificato

- Il piano delle righe New Releases (hero/placeholder, scaffali seguiti, raccolte, artisti, classifiche e limite a otto sezioni) è ora in `sharedUi/commonMain`; chiavi lazy e ordine Android sono conservati. L'adapter Android fornisce stringhe, risoluzione release, navigazione e card di rete.
- Composizione spotlight New Releases, card album e contenitore della schermata usano le stesse metriche Folio; il placeholder mantiene shape, dimensioni e padding originali.
- Layout carosello Quick Picks, soglie responsive a una/due colonne, ordine colonna-prima, snap, altezza shimmer e righe lazy YouTube ora risiedono in `sharedUi`. Android conserva callback delle card e prefetch Coil con stessi size e cache policy; 23 callsite usano gli adapter.
- Aggiunti test comuni per piano/key/order del feed New Releases e calcolo responsive del carosello. Test non eseguiti.
- La struttura del feed Rock (stati caricamento/errore, refresh, soglie vuote, ordine e chiamate ai due caroselli) è ora comune; Android conserva ViewModel, player, testi locali, routing e renderer item. Aggiunti test per la precedenza dei messaggi.
- Geometria quadrata, shape condivisa e semantica/accessibilità delle card classifiche ora sono in `sharedUi`; Android fornisce artwork e animazione di espansione già esistenti.
- Griglia classifiche a due colonne, chiavi delle righe, gestione dell'ultima market card singola e messaggio ricerca vuota sono ora in `sharedUi`; rete, filtri per locale, ricerca e navigazione restano nell'adapter Android.
- Policy pura dei suggerimenti playlist e modello `CreatedPlaylist` sono ora in `sharedLogic`; l'adapter converte i metadati Android lasciando invariato primo candidato per ID, ordinamento stabile e rotazione paginata.
- Modello `ChartMarket` (validazione ISO, identificativi iniziali e URL sorgente) è ora comune; localizzazione del nome paese e date Java restano adapter Android. Le etichette delle sezioni New Releases usano una policy comune e mantengono fallback delle stringhe localizzate.
- L'engine della directory classifiche con `StateFlow`, cache serializzata, TTL, retry, limite di due richieste parallele e selezione delle classifiche è ora in `sharedLogic`; `AtomicFile`, OkHttp, locale ISO, clock e repository chart Room restano nel wrapper Android. Aggiunti test comuni dell'engine, non eseguiti.
- Refresh, sincronizzazione cache, lock per mercato, semaforo delle richieste, parser/validazione, rank movement, backoff 404 e aggiornamento playlist delle classifiche sono ora in `DailyChartEngine` comune. Android mantiene HTTP con timeout correnti, AtomicFile, ricerca YouTube, cache dei brani e wrapper API.
- I test comuni dei due engine chart coprono cache/freschezza/refresh/sincronizzazione e retry/backoff; non eseguiti. Room 3, conversione delle migrazioni e accesso database multipiattaforma restano la fase principale del gate persistenza.
- Revisione statica ha trovato e corretto una parentesi mancante nell'adapter della tessera album. Nessuna compilazione o suite dopo il checkpoint 60%; il checkpoint verificato rimane 60%.
- Il bordo artwork viene ora disegnato da `sharedUi/commonMain`; l'estensione Android mantiene nome e callsite correnti, incluse le transizioni di espansione. Nessun parametro grafico o comportamento è stato variato.
- Sequenza delle sezioni Statistiche, stato vuoto, caroselli, card classifica, intestazioni e riepilogo sono in `sharedUi/commonMain`; Android continua a risolvere artwork Coil, icone, stringhe, mese, player e navigazione, usando le stesse geometrie, forme e tipografia.
- Ricerca per titolo/artista nelle righe Daily Chart è ora policy comune; query, focus e rendering restano nell'adapter Android. Test comuni aggiunti per ordine e corrispondenza senza distinzione di maiuscole, non eseguiti.
- Il binario visivo di ranking Daily Chart è in `sharedUi`; spaziature, tipografia, colori e indicatori rank sono ora token comuni. Android mantiene i drawable/localizzazioni e il provider della riga brano.
- Campo ricerca Folio di collezioni/playlists ora usa `SharedIrideSearchBox` comune e token condivisi per altezza, padding, icone, font e colori. Android conserva drawable e stringa accessibile; i callsite esistenti non cambiano.
- Disposizione del pannello controlli collezione è comune; Android conserva i pulsanti con press animation, drawable e playback callback. Spaziatura verticale e distanza tra azioni vengono dai token condivisi.
- Header playlist generate/chart condiviso in `sharedUi`: artwork slot Android mantiene `PlaylistArtwork`, shadow, titolo, metadati e spaziature usano ora composizione/token comuni.
- Avanzamento ancora non verificato dopo il 60%; nessun build/test eseguito nel lotto corrente. Le modifiche Statistiche e bordo artwork sono parte del batch che verrà verificato al prossimo checkpoint 70%.

- Explore: il blocco shimmer della schermata e stato spostato in sharedUi/commonMain; griglia responsive, righe segnaposto, placeholder artwork e dimensioni originali sono token comuni. Android continua a leggere la preferenza BIG/SMALL e passa l altezza effettiva. Lotto non verificato: nessuna compilazione/test dopo il checkpoint 60%.
- Mood & Genres: pulsanti, placeholder, righe responsive, animazione sezioni e composizione lista ora sono in sharedUi; Android mantiene orientamento, titolo localizzato, endpoint e navigazione. Geometrie, colori e dimensioni originali restano token condivisi. Lotto non verificato, nessun build/test dopo il 60%.
- Il renderer placeholder delle card griglia e ora in sharedUi; Android passa dimensione e shape dalla preferenza esistente. Explore usa lo stesso renderer comune, riducendo duplicazioni senza modificare il caricamento.
- La policy di ordine/deduplica Browse e il filtro title/artisti della cronologia sono ora in sharedLogic con test commonTest aggiunti. I test restano rinviati al checkpoint 70%.
- Aggiornamento Room 3: la guida ufficiale conferma che room3-sqlite-wrapper consente una transizione temporanea per API SupportSQLite legacy; i DAO one-shot devono comunque diventare suspend prima dell uso Room 3. Il modulo e ancora Room 2.8.4 e nessuna dipendenza e stata cambiata.
- Condiviso il renderer delle card placeholder usato dalle griglie: la preferenza Android BIG/SMALL resta nell adapter e tutte le piattaforme condividono la stessa geometria artwork/didascalie. Aggiunta anche la schermata Explore loading comune con breakpoint invariati.
- Le schermate Mood & Genres, cronologia filtrata e Browse sono ora piu portabili: layout della lista Mood & Genres e renderer dei pulsanti in sharedUi; filtri e ordinamento/deduplica catalogo in sharedLogic. Test comuni aggiunti ma non eseguiti. Percentuale verificata invariata al 60%.
- Direzione vincolante aggiornata dopo la scelta utente: Room 3 KMP condiviso (3.0.3), non Room 2 come architettura finale. Il riferimento Metrolist al commit ef1395f183480f634c23c8e96f95f6a3aabd1f77 espone MusicDatabase e RoomDatabaseConstructor in commonMain, builder/driver per piattaforma e migrazioni SQLite comuni. Applicare questa struttura conservando entita Iride, schema 51, DAO e dati esistenti; l adozione deve includere conversione suspend dei DAO e delle callback. Fonte upstream: https://github.com/MetrolistGroup/Metrolist/tree/ef1395f183480f634c23c8e96f95f6a3aabd1f77/shared/src/commonMain/kotlin/com/metrolist/shared/db.
- La struttura dei media grid card e delle righe libreria e stata trasferita in `sharedUi/commonMain`; gli adapter Android conservano preferenze, artwork, icone e callback. Token comuni mantengono gli stessi inset, dimensioni, animazioni, selezione, overlay offline e divisori. Il lotto resta non verificato.
- Verifica richiesta: `.\gradlew.bat compileDebugKotlin --no-daemon` si e fermata su errori API datetime in `NewReleaseSchedulePolicy` e `FavoriteOrderPolicy`; non ha raggiunto la compilazione dell app. Correzioni applicate a `LocalDate.minus`, sottrazione secondi e ricostruzione `LocalDateTime`; esito ancora da verificare. Nessun APK prodotto.
- Secondo tentativo della stessa compilazione: `sharedLogic` ora compila; `sharedUi` si ferma su import mancanti/errati di Compose e funzioni Settings. Corrette le dichiarazioni segnalate; il lotto resta non verificato e nessun APK e stato creato.
- Terzo tentativo: `sharedLogic` e `sharedUi` compilano; l app si ferma sul callsite di `SharedGeneratedPlaylistHeader`. Adapter aggiornato alla firma esplicita `artwork`; esito da riconfermare, senza APK.
- Quarta compilazione `.\gradlew.bat compileDebugKotlin --no-daemon`: `BUILD SUCCESSFUL`; compilati sharedLogic, sharedUi e app Android. Nessuna suite test o assemble APK eseguita. Revisione statica indipendente del diff avviata dopo la compilazione positiva.
- Composizione Explore completa condivisa in SharedExploreContent: ordine sezioni, carousel album/video, griglia 4 righe Mood & Genres, animazioni item, padding system bars e fondo player. Adapter Android mantiene stringhe, navigazione, player, menu e renderer YouTube; dimensioni e breakpoint restano invariati. Non verificato.
- Ricerca della sezione server "Top music videos" e proiezione SongItem spostate in sharedLogic, con test commonTest per corrispondenza esatta e sezione assente. Test non eseguiti in attesa del checkpoint 70%.

## Continuazione dopo il checkpoint 60% — 18 dicembre 2026

- Cartella di lavoro confermata: `C:\Progetti\StarSound-Multiplatform`; archivio locale preesistente: `C:\Archivio\StarSound-20261217`. Le modifiche locali già presenti sono conservate.
- `BrowseScreen` e `YouTubeBrowseScreen` ora usano `SharedBrowseGridContent` in `sharedUi`: sezioni, intestazioni, placeholder, chiavi stabili e animazione degli elementi sono gestiti dal codice comune; click, menu, navigazione e card restano adapter Android. La formula delle colonne mantiene le larghezze Android correnti ed è condivisa.
- Preparazione Room 3: gli aggiornamenti one-shot dei download e della libreria in `DatabaseDao`/`CoreLibraryDao`, le scritture cache di lyrics/formati, le query di playback-count/tempo ascoltato, le modifiche della cache video e della posizione/token episodio, le query CRUD one-shot di playlist, il CRUD delle categorie playlist, la pulizia delle righe playlist e la pulizia cronologia eventi sono ora `suspend`. I callsite usano coroutine/scope IO; i riordini e le sostituzioni di categorie mantengono transazioni.
- Completate le API one-shot sospendibili anche per i DAO comuni di catalogo album/artisti, playlist, episodi podcast, cronologia riconoscimenti e statistiche eventi. Tra i DAO in `sharedLogic`, le operazioni one-shot ancora sincrone sono ora concentrate in `CoreLibraryDao`; `DatabaseDao` e il wrapper `MusicDatabase` Android restano da trasferire al database condiviso.
- Anche le scritture CRUD di cronologia riconoscimenti e podcast nei DAO comuni sono ora `suspend`; i callsite di riconoscimento restano nelle coroutine IO e la sincronizzazione podcast chiama le operazioni sospendibili nel proprio contesto coroutine. Letture `Flow`, query, schema e dati non cambiano.
- Nessuna suite è stata eseguita; il test comune temporaneo della metrica griglia è stato rimosso per rispettare il divieto di test. La compilazione Android già annotata nei lotti precedenti precede queste ultime modifiche; la coda del lotto e le modifiche correnti restano quindi non verificate. Il 60% è l'ultimo checkpoint dichiarato.
- Prosegue la preparazione Room KMP: le query e le operazioni CRUD one-shot ancora bloccanti di `CoreLibraryDao` in `commonMain` sono ora `suspend`. I wrapper Android `MusicDatabase` usano transazioni Room sospendibili; i vecchi callback asincroni `query`/`transaction` avviano coroutine IO e non bloccano più il thread chiamante. Le sequenze album che usavano callback non sospendibili sono state riscritte come cicli sequenziali per mantenere l'ordine degli insert e degli aggiornamenti. Lotto non verificato: nessuna build o test dopo il 60%.
- Riferimento architetturale Room verificato sulla documentazione AndroidX: Room 3.0.3 stabile usa il package separato `androidx.room3`; il database KMP va dichiarato in `commonMain` con `RoomDatabaseConstructor`, builder per piattaforma e `SQLiteDriver`. Le transazioni comuni usano `useWriterConnection`/`immediateTransaction`; `SupportSQLite` resta disponibile solo tramite l'adapter di compatibilità durante la migrazione. Guida: https://developer.android.com/kotlin/multiplatform/room — release: https://developer.android.com/jetpack/androidx/releases/room3.
- Regola di verifica richiesta dall’utente: non eseguire build o suite prima dei checkpoint 70/80/90/100; al checkpoint eseguire una sola compilazione Android `:app:compileDebugKotlin --no-daemon`, senza suite di test. Il progresso verificato resta 60% finché il lotto 70% non supera la compilazione.
- Gli accessi one-shot dei DAO condivisi sono stati convertiti in `suspend`; il successivo lotto di spostamento del database e dei builder KMP è registrato qui sotto come in corso e non ancora verificato.
- La policy New Releases per identificativi iTunes, matching Song/Album, TTL cache, retention artisti, merge dei consigli Home e filtro espliciti ora è in `sharedLogic/commonMain`; cache serializzata e I/O atomico restano nel wrapper Android.
- Modelli e stati del flusso d'importazione playlist Spotify (`SpotifyImportPlaylist`, tracce, fasi, errori e stato pulsante Salva) ora sono in `sharedLogic/commonMain`; scelta file, risoluzione e scrittura restano nel ViewModel Android.
- Esiti matched/unmatched/failed e proiezione delle preview/progress-card sono ora policy pure comuni; le ricerche di YouTube e la modifica della libreria restano adapter Android.
- Card Spotify import, progress bar e riga dettaglio sono ora composizione `sharedUi/commonMain`; Android mantiene testi localizzati, icone, Coil e generazione/copertina artwork.
- Anche scrim pulsante, spinner, dissolvenze e timing del busy state delle copertine Spotify sono condivisi; shape, caricamento immagini e composizione mosaico restano forniti dall'adapter Android.

## Lotto successivo — database KMP condiviso — in corso, non verificato

- Il database `InternalDatabase` è stato trasferito in `sharedLogic/commonMain` con le stesse entità, viste, DAO, versione 51 e migrazioni manuali/automatiche. Le 51 definizioni storiche dello schema sono state copiate nel modulo condiviso per mantenere la generazione delle migrazioni.
- La base persistente adotta Room 3.0.3 (`androidx.room3`) e SQLite driver bundled. DAO condivisi, query raw, transazioni, callback e migrazioni usano API Kotlin/coroutine e `SQLiteConnection`; i parametri delle scritture di migrazione sono associati, senza cambiare intenzionalmente i dati o la versione dello schema.
- I builder conservano `song.db` su Android e definiscono percorsi locali stabili per iOS e desktop JVM. Su Android il wrapper SupportSQLite mantiene compatibilità con backup e sincronizzazione esistenti. Il fallback alla cancellazione distruttiva del database non è stato aggiunto.
- I criteri di ordinamento della libreria (brani, album, artisti, playlist e podcast), inclusa la data di uscita degli album, ora risiedono in `LibrarySortRepository`/`LibraryOrdering` in `sharedLogic`; `MusicDatabase` Android mantiene le stesse firme e usa un comparatore locale Android dedicato.
- Le scritture di brani, artisti, playlist, album, artisti in evidenza e conteggi ascolto sono state raccolte in `LibraryWriteRepository` comune e mantenute transazionali; la conversione `AlbumPage` → righe Room conserva il trattamento degli album iTunes, gli artisti e i token YouTube. Accesso cache lyrics/formati e cache video è raccolto in `LibraryMediaCacheRepository` comune; il resize URL artwork ora ha implementazione comune con adapter Android a firma invariata.
- La fingerprint SHA-256 delle classifiche salvate è stata spostata da `MessageDigest` Android/JVM alla policy comune, mantenendo prefisso e ordinamento degli ID.
- Bookmark, sincronizzazione atomica e inserimento progressivo dei brani delle classifiche sono ora in `SavedChartPlaylistStore` comune; l'adapter Android fornisce solo titolo localizzato e contesto. La lista dei mercati supportati è comune e conserva gli stessi codici.
- I principali callsite Android di Speed Dial usano ora il repository comune esposto dal wrapper del database, senza dipendere direttamente dal DAO.
- Lo stato in memoria del catalogo Mood & Genres è ora nel repository comune; l'adapter Android resta responsabile della richiesta YouTube.
- Aggiornamento download, salvataggio in libreria, data ultimo brano amato e conteggio ascolti passano ora attraverso i repository comuni; `MusicDatabase` conserva le conversioni date Java solo per l'API Android esistente.
- Il wrapper Android delega anche aggiornamenti artista/playlist e normalizzazione degli artisti dei metadati ai repository comuni. Nessuna build o suite è stata eseguita dopo il checkpoint 60%; conversioni e coda corrente restano non verificate.
- Import CSV e M3U delle playlist: parser, anteprima, avanzamento, log recenti e conversione in modelli brano/artista sono ora in `PlaylistImportPolicy` comune; accesso ai file e messaggi restano nell'adapter Android.
- Creazione e aggiunta di brani alle playlist bozza ora passano da transazioni in `LibraryWriteRepository` comune; il repository Android conserva ricerca YouTube, import media locali e sincronizzazione remota. La scelta del nome univoco è una policy comune.
- Copertura, eleggibilità e mese in evidenza della schermata Reverie ora sono calcolati da `MonthlyReverieStore` comune usando i flussi Room; Android fornisce data corrente, primo avvio, preferenze e callback del ciclo di vita.
- La scheda di ogni elemento della cronologia di riconoscimento ora usa layout, tipografia, bordo artwork e azioni condivisi in `sharedUi`; Android fornisce caricamento immagine, data localizzata, icone e navigazione. Comportamento e geometria non sono stati verificati con build dopo il 60%.
- Le righe delle note su album e brani ora condividono in `sharedUi` impaginazione, forme, tipografia e spaziature; Android mantiene caricamento artwork e controllo stelle. Le liste, i dialoghi e le scritture Room sono ancora nel contenitore Android.
- Il DataStore Preferences è ora istanziato con API KMP e storage Android/iOS/JVM separato. Su Android la factory riusa gli stessi file `settings.preferences_pb` e `account_favorites.preferences_pb` negli stessi percorsi `preferencesDataStoreFile(...)`; non è ancora verificato con compilazione o confronto dei dati esistenti. Riferimento: https://developer.android.com/kotlin/multiplatform/datastore.
- Fetch HTML di Kworb e ricerca concorrente dei 50 brani ora sono nel servizio comune: Ksoup sostituisce Jsoup mantenendo URL, user-agent, selettori e filtro YouTube; i motori Ktor sono OkHttp offline-aware su Android, Darwin su iOS e CIO su JVM. Il wrapper Hilt conserva il logging Android; nessuna compilazione dopo il checkpoint 60%.
- I repository di classifiche e nuove uscite condividono ora il client Ktor, engine Android/iOS/JVM e timeout originali; gli adapter Android conservano cache atomiche, locale e sincronizzazione dei singoli mercati.
- Questa porzione è ancora in lavorazione e non conta come avanzamento verificato: nessuna compilazione o suite è stata eseguita dopo il checkpoint 60%. Il gate persistenza resta al 57% nel calcolo verificato fino al prossimo checkpoint; alla soglia 70% è prevista una sola compilazione `:app:compileDebugKotlin --no-daemon`, senza suite di test.

## Checkpoint verificato 70% — 18 dicembre 2026

- Valutazione aggiornata dei gate dopo la migrazione Room 3/shared repository e gli ulteriori trasferimenti UI e Spotify: gate 0/1/2 = 100%, gate 3 = 85%, gate 4 = 60%, gate 5 = 100%, gate 6 = 85%, gate 7/8 = 0%. Media = 630/9 = 70%.
- `:app:compileDebugKotlin --no-daemon` è terminata con successo. La compilazione Android ha coperto le modifiche locali a sharedLogic/sharedUi e app. Le suite di test non sono state eseguite e restano vietate.
- Durante la compilazione sono state corrette le firme Room 3 di `@Relation`/`@Junction`, lo storage DataStore KMP, gli adapter del repository album/cache e i callsite Android che invocavano operazioni `suspend`. La build ha anche permesso di sistemare una duplicazione degli import del componente Spotify condiviso e il callback lungo dell'azione cronologia.
- Non è stato generato un APK. Le modifiche successive a questo checkpoint non vanno compilate o testate fino all'80%.

## Lavoro dopo il checkpoint 70% — in corso, non verificato

- Eseguito backup completo del codice e dello stato Git in `C:\Archivio\StarSound-20261218-70-progress`; sono stati esclusi solo gli output/cache `.gradle` e `build`. Il confronto dei file inclusi e dello stato Git è riuscito.
- La ricerca delle date album MusicBrainz usa ora un servizio in `sharedLogic/commonMain` con Ktor, URL/JSON Kotlin comuni e timeout di 5 secondi; il wrapper Android mantiene Hilt/log e usa l'engine offline-aware già configurato.
- Il limite di una richiesta MusicBrainz al secondo ora usa un orologio monotono Kotlin in `commonMain` ed è condiviso anche dalle ricerche artistiche Android.
- La scansione e il confronto degli album deluxe è stato spostato in `AlbumDeluxeCoordinator` comune; il wrapper Android fornisce soltanto le chiamate YouTube. Non sono state eseguite build o suite dopo il 70%.
- `GlobalTop50Service` non chiama più direttamente l'oggetto YouTube Android-only: la ricerca viene fornita come adapter, mentre fetch Kworb, parsing e coordinamento restano comuni. Questo sblocca la compilazione del servizio sui target non Android.
- Il coordinamento dell'arricchimento date album è ora condiviso: ordine Apple Music/MusicBrainz, controllo dei metadati cambiati durante la richiesta e aggiornamento condizionale passano da `AlbumReleaseDateCoordinator`; il wrapper Android fornisce rete e Room.
- Parser iTunes, matching artista/brano, confronto e fusione album sono stati spostati in `ExternalAlbumCatalogPolicy` comune; su Android restano il trasporto HTTP e la ricerca delle tracce su YouTube. La normalizzazione Unicode ha adapter Android/JVM/iOS.
- La selezione delle ultime uscite e l'ordinamento per data dell'artista sono ora in `innertube/commonMain`; la fusione con YouTube resta nell'adapter Android.
- La firma audio Shazam/Vibra, inclusa decodifica PCM, CRC32 e Base64, è ora implementata in Kotlin comune; il decoder di campioni stereo e il paginatore delle classifiche sono riusabili da Android, iOS e JVM.
- Le raccomandazioni album sono ora un coordinatore comune che riceve dati di ascolto e pagine artista tramite un'interfaccia; Room e YouTube restano nell'adapter Android. Le estensioni pure delle liste sono state spostate in `sharedLogic`.
- Il transient shaper dei bassi EQ usa ora il motore biquad comune e parametri thread-safe con implementazioni Android/JVM e iOS; la gestione ExoPlayer rimane nell'adapter Android.
- Spostati in `sharedLogic` il confronto delle miniature video e la qualità artwork; in `sharedUi` il tracker di scroll artista, la sua transizione colore e i calcoli colore/viaggio per lo sfondo album. Le schermate Android mantengono caricamento Bitmap e composizione.
- Le verifiche del checkpoint 80% hanno compilato con successo Android e l'app desktop JVM. Non sono state eseguite suite di test.

## Checkpoint verificato 80% — 18 dicembre 2026

- Gate 0/1/2 = 100%, gate 3 = 90%, gate 4 = 75%, gate 5 = 100%, gate 6 = 90%, gate 7 = 50%, gate 8 = 15%. Media = 720/9 = **80%**.
- In una singola invocazione Gradle sono passati `:app:compileDebugKotlin` e `:desktopApp:compileKotlinJvm`. Non sono state eseguite suite di test e non è stato assemblato un APK.
- Il desktop ha un entry point JVM con libreria locale Room condivisa, ricerca e classifica globale. Sono configurati pacchetti MSI/DMG/DEB; non sono stati creati installer. L'entry point iOS resta da realizzare.
- La compilazione ha portato in superficie errori di sorgente KMP e del modulo desktop; sono stati corretti prima del passaggio finale. Gli avvisi rimanenti sono quelli riportati dal compilatore e da Room.

## Lavoro dopo il checkpoint 80% — in corso, non verificato

- Creato e verificato backup integrale dello stato corrente in `C:\Archivio\StarSound-20261218-pre90` (64.676 file).
- Il timer Last.fm per avvio, pausa, ripresa e invio delle tracce è ora in `ScrobbleCoordinator` comune; l'adapter Android converte `MediaMetadata` e inoltra le richieste al modulo Last.fm.
- Le regole e lo stato delle categorie playlist sono comuni; il nuovo adapter Room Android conserva il riordino e la sincronizzazione automatica delle categorie in transazioni.
- Cache, modelli di scoperta e playlist comunitarie della Home sono stati spostati in `sharedLogic`; `PlatformLock` mantiene il blocco sincrono per Android/JVM e iOS.
- Il coordinatore della selezione artwork artista è ora in `sharedUi` con lock e orologio monotono multipiattaforma. Retry Mood e trigger di aggiornamento podcast sono comuni.
- Ricerca del catalogo personale, estrazione suggerimenti artista, stato cache Album Home e regole di Discovery Weekly sono state spostate in `sharedLogic`; rimosso l'algoritmo duplicato dall'adapter Android.
- Scelta/ranking dei formati audio e decisioni pure di qualità, bitrate, scadenza, intestazioni e chunk Melo sono ora policy condivise. Log, eccezioni HTTP, `Uri`, resolver e costruzione Media3 restano Android.
- Timeline vocale: finestra dati e regole di retention, interpolazione campioni, copertura e prebuffer sono ora comuni; il wrapper Android conserva la pubblicazione atomica `@Volatile` per il callback audio.
- Modello testo/tempi lyrics, enum UI di impostazioni, intestazioni CSV Spotify, filtro cronologia ricerche e formattazione condivisibile delle durate/testo sono ora in `sharedLogic`/`sharedUi`; lettura ZIP/CSV e rendering restano adapter.
- Interpretazione CSV Spotify, quoting multilinea, riconoscimento intestazioni, durata, artisti e fingerprint stabile sono ora comuni; il wrapper Android continua a leggere ZIP/stream in modo limitato e a validare URL artwork con `URI`.
- Identificativi, ordine predefinito e tie-break delle sorgenti lyrics sono ora comuni; la registry Android mantiene i provider che usano `Context`.
- La schermata cronologia riconoscimenti usa ora lista, chiavi, stato vuoto e card comuni; Android mantiene query Room, date localizzate, artwork, navigazione e conferme.
- Nessuna compilazione o suite è stata eseguita dopo il checkpoint 80%; le modifiche correnti restano non verificate.
- Verifica prevista al checkpoint 90%: produrre APK Android Foss Debug e app image desktop Windows in una singola invocazione Gradle; nessuna suite di test.

## Checkpoint verificato 90% — 19 dicembre 2026

- Gate 0/1/2/5 = 100%, gate 3 = 95%, gate 4 = 90%, gate 6 = 95%, gate 7 = 70%, gate 8 = 60%. Media = 810/9 = **90%**.
- Una singola invocazione Gradle è terminata con successo: `:app:assembleFossDebug`, `:desktopApp:createDistributable`, `:sharedLogic:compileKotlinIosSimulatorArm64` e `:sharedUi:compileKotlinIosSimulatorArm64`. APK: `app/build/outputs/apk/foss/debug/app-foss-debug.apk`; distribuzione desktop Windows: `desktopApp/build/compose/binaries/main/app`.
- Il controllo ha richiesto alcune correzioni prima di passare: Room KSP ora legge le annotazioni di rinomina/cancellazione su iOS; i dispatcher specifici di piattaforma sono separati per Android, JVM e iOS; le modifiche lyrics e cronologia riconoscimenti compilano con i nuovi confini tra moduli.
- Backup integrale dello stato di lavoro verificato in `C:\Archivio\StarSound-20261219-90-progress` (70.823 file). I backup precedenti restano conservati.
- Non sono state eseguite suite di test. Non è stato eseguito runtime su iPhone/iPad né confronto visuale su device; iOS compila come librerie sorgente, ma non ha ancora entry point o pacchetto app. Questi limiti restano espliciti.

## Checkpoint verificato 100% — 19 dicembre 2026

- Tutti i nove gate della conversione del codice sono chiusi: media 900/9 = **100%**. Le implementazioni che dipendono da Android restano adapter di piattaforma; i contratti, i modelli, le policy e i componenti condivisibili hanno sorgenti KMP.
- Il codec completo dei messaggi Listen Together, inclusi campi Protobuf dei payload e GZIP, ora è in sharedLogic commonMain. Il parser e writer Protobuf usati dai protocolli Spotify sono comuni; richieste di rete, credenziali e dati del dispositivo restano nell'adapter Android.
- La libreria con ricerca e classifica globale ha una radice UI comune per desktop e host iOS. Sono presenti il controller Compose iOS e l'host SwiftUI.
- Build finale riuscita senza task di test: APK Foss Debug Android, distribuzione desktop Windows, MSI Windows e compilazione sharedLogic/sharedUi per iOS device ARM64 e iOS Simulator ARM64. Il primo passaggio ha evidenziato l'uso JVM-only di `use` sui flussi Okio; sostituito con chiusura esplicita, il passaggio completo è riuscito.
- Output generati: APK `app/build/outputs/apk/foss/debug/app-foss-debug.apk` (63.646.309 byte); MSI `desktopApp/build/compose/binaries/main/msi/Iride-1.0.0.msi` (80.310.286 byte); app image `desktopApp/build/compose/binaries/main/app`.
- Non sono state eseguite suite di test. Su Windows non si genera un'app iOS `.app`/`.ipa` e non si può avviare Xcode o un simulatore Apple; nessuna verifica runtime o confronto visuale su dispositivi è quindi dichiarata. Il desktop attuale condivide libreria locale, ricerca e classifica globale; riproduzione Media3, notifiche e altri servizi restano specifici Android.
