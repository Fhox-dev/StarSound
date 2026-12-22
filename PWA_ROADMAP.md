# Roadmap PWA — Iride / StarSound

Aggiornata il 19 dicembre 2026

## In breve

L'obiettivo è preparare una versione web installabile: su iPhone si apre in Safari e si sceglie **Condividi → Aggiungi alla schermata Home**. Compare un'icona che apre il sito come un'app. Questa tecnologia si chiama **PWA** (Progressive Web App).

La versione web usa Kotlin/Wasm nello stesso progetto dell'APK e riutilizza interfaccia e modelli condivisi. La roadmap descrive il pacchetto web e le funzioni che hanno un adattatore browser; non significa che tutte le funzioni Android siano già state portate. La pubblicazione richiede ancora un indirizzo HTTPS e una scelta separata.

Si può riusare parte del codice KMP, ma non basta pubblicare l'APK o il progetto attuale su GitHub. Serve aggiungere un target web e adattare le parti che dipendono da Android, iOS o desktop.

Una PWA ha bisogno di pagina web e manifest; un service worker può gestire cache e modalità offline. [PWA installabili (MDN)](https://developer.mozilla.org/en-US/docs/Web/Progressive_web_apps/Guides/Making_PWAs_installable) · [Aggiungere un sito alla Home su iPhone (Apple)](https://support.apple.com/en-az/guide/iphone/iphea86e5236/26/ios/26)

## Situazione tecnica trovata

- sharedLogic e sharedUi sono moduli KMP con Android, JVM e iOS ARM64.
- `webApp` dichiara il target `wasmJs`; `sharedLogic` e `sharedUi` non dichiarano ancora target web. Il componente puro della libreria è in `sharedUiCore`, riutilizzato da `sharedUi` e `webApp`.
- Compose Multiplatform nel browser usa Kotlin/Wasm; la compatibilità va controllata per ciascuna dipendenza e browser supportato. [Kotlin/Wasm](https://kotlinlang.org/docs/wasm-overview.html) · [Stato del supporto web Compose](https://kotlinlang.org/docs/multiplatform/faq.html)
- Database Room 3, DataStore, motori Ktor e librerie usate vanno controllati uno per uno per il browser. Android usa OkHttp, iOS Darwin e desktop CIO: il browser necessita di un motore e di regole di rete propri.
- Il player Android usa Media3. Nel browser i brani compatibili si aprono nel player YouTube incorporato; download e funzioni native non sono inclusi.
- GitHub Pages pubblica file statici come HTML, CSS e JavaScript: non esegue un server per proteggere chiavi segrete o fare da proxy API. [Cos'è GitHub Pages (GitHub Docs)](https://docs.github.com/en/pages/getting-started-with-github-pages/what-is-github-pages)

## Audit iniziale di compatibilità web

| Parte del progetto | Stato trovato | Lavoro necessario |
| --- | --- | --- |
| `webApp` / Compose | Un prototipo minimo con `wasmJs` compila e produce la distribuzione. | Ottimizzare il pacchetto: la prima build contiene circa 9,8 MB di WebAssembly, incluso Skiko. |
| `sharedLogic` / Room 3 | Room 3 supporta JS e Wasm; SQLite 2.7.1 include `sqlite-web` e `WebWorkerSQLiteDriver`. | Preparare un worker per SQLite e usare le API asincrone web; il driver worker non include un worker pronto all'uso. [Room 3](https://developer.android.com/jetpack/androidx/releases/room3) · [SQLite 2.7.1](https://developer.android.com/jetpack/androidx/releases/sqlite) |
| Preferenze / DataStore | L'APK usa il proprio storage nativo; la PWA non riusa quel DataStore. | Le preferenze web sono salvate nel database Room del browser, separato da quello Android. |
| Rete / Ktor | `sharedLogic` usa il core Ktor in comune; CIO e Darwin sono già separati per JVM/iOS. Ktor offre il motore JS basato su Fetch per il browser. | Aggiungere il motore web in un source set web e gestire CORS; mantenere CIO fuori dal bundle del browser. [Motori Ktor](https://ktor.io/docs/client-engines.html) |
| `innertube` | Ha già modelli e protocolli comuni, con motori di rete separati per piattaforma. | Aggiungere il target web e controllare gli `expect/actual` prima di riusare i servizi. |
| `sharedUi` | Ha codice UI comune ma dichiara solo Android, JVM e iOS; alcune librerie UI non sono ancora verificate su Wasm. | Aggiungere il browser dopo il controllo delle librerie e degli adattatori di piattaforma; mantenere il prototipo leggero finché non è pronto. |
| Altri adattatori | Il codice comune dichiara implementazioni specifiche per rete, storage, dispatcher, identificativi, log, Unicode, caratteri e tempi. | Scrivere implementazioni web dove la funzione ha senso; lasciare fuori dal browser le API esclusivamente native. |

Il target web resta nello stesso progetto. Si riusano modelli, protocolli e logica comune quando compilano per Wasm; player, storage e servizi di piattaforma ricevono implementazioni browser dedicate.

## Cosa deve fare la prima versione

- Aprirsi come sito su iPhone, Android e computer.
- Potersi aggiungere alla schermata Home dell'iPhone e aprirsi come app.
- Aprire la schermata principale anche senza rete, mostrando i dati già salvati sul dispositivo.
- Cercare nella libreria locale e usare le funzioni che non dipendono da un servizio online.
- Riprodurre musica nel browser dopo aver aggiunto un motore audio web. La riproduzione offline dei brani è una funzione separata.
- Lasciare intatti APK Android, MSI Windows e codice iOS esistenti.

## Roadmap per traguardi

Le percentuali sono quelle della roadmap PWA e non quelle della migrazione Android/KMP già in corso. A ogni 10% si fa una build del target web; non si eseguono suite di test automatici né prove manuali nel browser. Se la build non passa, si corregge quel blocco prima di procedere. Gli aggiornamenti di traguardo sono inviati solo su Telegram.

### 0–10% — Mappa delle funzioni — completato

- Elencare schermate e funzioni desiderate nel browser: libreria, ricerca, account, classifiche, lyrics, player, download, Listen Together e strumenti audio.
- Per ogni funzione segnare se è comune, solo Android, solo desktop/iOS o dipende da un servizio online.
- Definire cosa significa offline: aprire l'app e la libreria salvata oppure ascoltare anche brani scaricati.
- **Traguardo:** lista delle funzioni iniziali e di quelle escluse dalla prima versione.

Esito iniziale: modelli, protocolli e logica pura sono candidati al riuso da `sharedLogic`; il player Media3, Cast e i download Android richiedono implementazioni web dedicate; database e preferenze richiedono adapter web; le chiamate online vanno verificate per CORS e segreti.

### 10–20% — Prova web isolata — completato

- Aggiungere una piccola app dimostrativa separata, senza modificare la compilazione Android.
- Verificare che Kotlin/Wasm e Compose possano compilare la UI essenziale.
- Controllare compatibilità web di Room, DataStore, Ktor, Okio, risorse Compose e database SQLite.
- Se una dipendenza blocca la compilazione, scegliere un adapter web o una UI HTML/JavaScript prima di proseguire.
- **Traguardo:** una schermata di prova si apre nel browser e la scelta tecnica è documentata.

Esito iniziale: la build di distribuzione Kotlin/Wasm è riuscita e il controllo delle dipendenze ha individuato gli adattatori necessari. La schermata è compilata ma non è stata aperta manualmente nel browser.

### 20–30% — Struttura web e installazione — implementato localmente

- Creare un modulo dedicato, ad esempio webApp, con un punto d'ingresso browser.
- Aggiungere manifest, icone, nome e layout iniziale per telefono e computer.
- Preparare la pubblicazione sotto il percorso GitHub Pages, compresi i link relativi del progetto.
- **Traguardo:** la schermata iniziale si apre in Safari e Chrome e può essere aggiunta alla Home.

Esito del codice: `manifest.webmanifest`, icone Iride/StarSound e riferimenti relativi sono inclusi nella distribuzione locale. La build passa; apertura e installazione reali richiedono un indirizzo HTTPS e non sono state provate nel browser. Nessuna pubblicazione è stata avviata.

### 30–40% — Primo codice condiviso — completato

- Aggiungere il target `wasmJs` al modulo comune `innertube`.
- Usare il motore Ktor `Js` basato su Fetch e mantenere CIO/Darwin nelle rispettive piattaforme.
- Implementare le funzioni web per lingua, normalizzazione Unicode e log.
- Collegare `webApp` al modulo comune senza fare richieste di rete durante la schermata iniziale.
- **Traguardo:** il bundle web compila codice di protocollo già usato dagli altri target.

Esito: `:webApp:wasmJsBrowserDistribution` passa con `:innertube` incluso. Nessuna chiamata online o prova nel browser è stata eseguita.

### 40–50% — Interfaccia condivisa — completato

- Portare nel browser la libreria comune, le schede e la ricerca.
- Adattare dimensioni, menu, tastiera, scorrimento e aree sicure dell'iPhone.
- Riutilizzare `sharedUi` dove funziona sul web e separare i componenti che dipendono da API native.
- **Traguardo:** libreria e ricerca sono navigabili nel browser.

Esito: il componente comune di libreria, schede, ricerca e righe musicali è stato spostato in `sharedUiCore`; `sharedUi` e `webApp` lo riutilizzano. La schermata web è Compose condivisa e le schede scorrono su schermi stretti. La build Wasm di produzione passa. Il contenuto musicale resta vuoto finché non viene collegata la persistenza locale; non sono state eseguite prove nel browser.

### 50–60% — Dati sul dispositivo — implementato localmente

- Usare Room 3 e il driver SQLite WebWorker compatibile con Kotlin/Wasm; il worker conserva il database nell'Origin Private File System del browser.
- Tenere il database web versionato e separato da quello Android, senza sovrascrivere o convertire il file APK.
- Salvare le righe della libreria e preferenze essenziali, poi ricaricarle all'apertura.
- Definire il formato JSON portabile; collegare importazione/esportazione nella fase finale senza sovrascrivere il database Android.
- Gestire aggiornamenti del formato web e gli errori di spazio o permessi del browser.
- **Traguardo:** il database web persiste le righe musicali e le preferenze; la cache della pagina per l'apertura offline arriva all'80–90%.

Esito del codice: `webApp` contiene un database Room web versione 1, con righe musicali e preferenze; il driver SQLite usa un Web Worker e OPFS, separato da `song.db` dell'APK. L'interfaccia ricarica brani e preferenze dal database; il repository espone aggiornamenti di categoria atomici per la fase di rete. La build Wasm di produzione passa. Il comportamento in Safari/Chrome non è stato provato.

### 60–70% — Rete e accesso

- Usare il client `innertube` già configurato con Ktor Fetch per cercare brani, album, artisti e playlist in forma anonima.
- Convertire i risultati con i modelli comuni e salvarli in Room per categoria e ricerca.
- Mostrare i risultati salvati se la connessione non è disponibile e spiegare gli errori di rete/CORS.
- Non inserire nel codice web chiavi private presenti in local.properties o BuildConfig.
- Per GitHub Pages, spostare le operazioni che richiedono segreti su un backend separato.
- **Traguardo:** la ricerca online aggiorna i risultati locali senza esporre chiavi segrete. La compatibilità CORS finale resta da verificare su un sito HTTPS.

Esito del codice: `webApp` usa il client Ktor/InnerTube condiviso per convertire i risultati di brani, album, artisti e playlist in righe comuni; ogni ricerca viene salvata in Room e torna disponibile dall'archivio locale. `innertube` ora espone correttamente la dipendenza Ktor richiesta dal suo risultato HTTP pubblico. La build Wasm di produzione al traguardo del 70% è riuscita; CORS e risposte reali del servizio non sono stati provati.

### 70–80% — Riproduzione nel browser

- Usare il player YouTube ufficiale incorporato per evitare di estrarre o scaricare flussi audio dal browser.
- Collegare i risultati brano al player; i suoi controlli nativi gestiscono play, pausa, seek e volume, mentre la ricerca fornisce la coda.
- Tenere il player visibile e senza sovrapposizioni, rispettare la dimensione minima e lasciare invariato il player Android.
- Dichiarare i limiti: alcuni video non consentono l'incorporamento; disponibilità offline e riproduzione in background non sono garantite.
- **Traguardo:** i brani compatibili si aprono nel player incorporato con controlli e coda.

Esito del codice: toccare un brano apre il player incorporato con una coda formata dai risultati della ricerca; album e playlist usano il relativo elenco YouTube. Play, pausa, seek e volume restano nei controlli nativi del player. Il riquadro è separato dalla schermata, resta visibile e mantiene la dimensione minima richiesta; il caricamento non parte da solo. La build Wasm di produzione al traguardo dell'80% è riuscita; riproduzione, restrizioni dei singoli video e comportamento in background non sono stati provati nel browser.

### 80–90% — PWA e modalità offline

- Registrare un service worker: salva pagina, manifest e icone all'installazione e conserva le risorse locali man mano che vengono caricate.
- Limitare la cache a richieste GET dello stesso sito; rete di ricerca e player YouTube non vengono copiati nella cache offline.
- Aprire l'app offline, mostrare le ricerche salvate e segnalare quando la rete non è disponibile.
- Rendere disponibili offline libreria locale e impostazioni già salvate; la ricerca online riparte quando torna la rete.
- Trattare i brani scaricati separatamente: servono supporto legale della sorgente, gestione dello spazio e un flusso di download web.
- **Traguardo:** l'app si apre senza rete e mostra ciò che è stato salvato. La cache del sito non rende automaticamente disponibili i brani. [Offline PWA (MDN)](https://developer.mozilla.org/en-US/docs/Web/Progressive_web_apps/Guides/Offline_and_background_operation)

Esito del codice: il service worker salva pagina, manifest e icone all'installazione e mette in cache le risorse dello stesso sito mentre vengono caricate. La pagina aspetta l'attivazione del worker prima di caricare l'app; offline usa la pagina salvata, l'archivio Room/OPFS e segnala l'assenza di rete. La versione delle cache è esplicita e va aumentata a ogni rilascio. Il target web è stato compilato al traguardo del 90%; worker e pagina sono presenti nella distribuzione. L'apertura offline non è stata provata nel browser.

### 90–100% — Backup e consegna web

- Aggiungere importazione/esportazione JSON per le ricerche e le preferenze conservate nel browser.
- Rifinire manifest, icona iPhone, viewport mobile, messaggi offline e percorsi relativi.
- Preparare una guida con la cartella statica da ospitare e i limiti delle funzioni web.
- Lasciare la classifica globale e le integrazioni che dipendono da API native o da siti senza CORS documentato fuori da questa versione web.
- Generare la distribuzione Wasm pronta da ospitare; GitHub Pages o un altro hosting HTTPS si sceglierà separatamente.
- **Traguardo:** pacchetto PWA statico compilato, con backup locale e istruzioni di consegna. L'hosting HTTPS e la verifica su dispositivi restano passaggi di rilascio, non di compilazione.

Esito del codice: i dati locali del browser si possono scaricare come JSON e importare da file; il backup comprende ricerche salvate e preferenze web, senza toccare il database APK. La PWA mostra nome, icone, player e messaggi offline e include una guida per ospitare tutta la distribuzione. `:webApp:wasmJsBrowserDistribution` è riuscito al traguardo del 100%; la distribuzione contiene `index.html`, manifest, icone, service worker e bundle Wasm. Il pacchetto non è stato pubblicato né aperto nel browser.

## Rischi da affrontare presto

| Area | Perché conta | Decisione |
| --- | --- | --- |
| Compose/Wasm | Il supporto web è beta e alcune librerie potrebbero non compilare. | Prova isolata al 10–20%. |
| Room e DataStore | Richiedono driver e storage web. | La PWA usa Room 3 con SQLite WebWorker/OPFS per libreria e preferenze; il database Android resta separato. [Room 3 Web](https://developer.android.com/jetpack/androidx/releases/room3) |
| Riproduzione | Media3 è Android-specifico; alcuni video non consentono l'incorporamento e il browser gestisce autoplay e attività in background. | La PWA usa il player YouTube ufficiale, senza estrarre flussi; verificare i limiti nel browser quando autorizzato. |
| Offline musicale | Cache del sito e download dei brani sono cose diverse. | Definire i download al 80–90%. |
| Chiavi e API | Il codice web è visibile nel browser. | Nessun segreto client; backend se necessario. |
| GitHub Pages | Pubblica file statici, non endpoint privati. | Usarlo per il sito; backend separato se serve. |

## Criteri di completamento

- La distribuzione contiene la pagina, il manifest, le icone, il service worker e i bundle Wasm.
- La PWA usa un archivio web separato; ricerche e preferenze si possono esportare e importare.
- Ricerca e player web dichiarano quando richiedono internet; la cache non include l'audio.
- La classifica globale e le integrazioni native non disponibili sono indicate nella guida.
- Il pacchetto è pronto per hosting HTTPS; apertura offline, CORS e installazione su Safari/Chrome non sono state provate.
- APK Android, MSI Windows e database Android restano preservati.

## Regole di lavoro

- Procedere dal prototipo e non migrare molte schermate prima di conoscere i limiti del target web.
- Non eseguire suite di test automatici; una build del target web solo ai traguardi ogni 10%, come da istruzioni già date.
- Non pubblicare né collegare GitHub senza autorizzazione esplicita.
- Incrementare `CACHE_VERSION` in `service-worker.js` a ogni rilascio, così gli indirizzi stabili non servono file vecchi.
- Fermarsi sul singolo blocco che non compila, correggerlo e poi riprendere la fase.

## Riferimenti

- [Scegliere Kotlin/JS o Kotlin/Wasm](https://kotlinlang.org/docs/web-overview.html)
- [Kotlin/Wasm e Compose Multiplatform](https://kotlinlang.org/docs/wasm-overview.html)
- [PWA installabili](https://developer.mozilla.org/en-US/docs/Web/Progressive_web_apps/Guides/Making_PWAs_installable)
- [Offline e service worker](https://developer.mozilla.org/en-US/docs/Web/Progressive_web_apps/Guides/Offline_and_background_operation)
- [YouTube IFrame Player API](https://developers.google.com/youtube/iframe_api_reference)
- [Requisiti minimi per gli embedded player YouTube](https://developers.google.com/youtube/terms/required-minimum-functionality)
- [Parametri del player YouTube](https://developers.google.com/youtube/player_parameters)
- [Installare una web app su iPhone](https://support.apple.com/en-az/guide/iphone/iphea86e5236/26/ios/26)
- [GitHub Pages](https://docs.github.com/en/pages/getting-started-with-github-pages/what-is-github-pages)

## Stato lavori — 19 dicembre 2026

- **Avanzamento PWA: 100% dell'implementazione locale prevista da questa roadmap.** Il pacchetto comprende manifest, icone, protocollo condiviso, interfaccia comune, persistenza Room web, ricerca con cache, player YouTube, service worker e backup JSON.
- Il modulo `webApp` è nello stesso progetto e non sostituisce `:app`; l'APK mantiene il suo modulo Android.
- `webApp` riusa `SharedMusicLibraryScreen` attraverso `sharedUiCore`; Room web salva le ricerche in un archivio OPFS separato da Android. La ricerca usa Ktor/InnerTube e non introduce chiavi private. Brani, album e playlist aprono il player YouTube ufficiale con controlli e coda nativi.
- La build segnala circa 13 MiB di risorse non compresse, inclusi Kotlin/Wasm, Skiko e SQLite Wasm. L'ottimizzazione del caricamento resta da fare.
- La distribuzione locale è in `webApp/build/dist/wasmJs/productionExecutable`; include `service-worker.js`, manifest e icone con percorsi relativi compatibili con una sottocartella di GitHub Pages.
- Il backup JSON comprende le ricerche e le preferenze del browser; non importa la libreria APK. La classifica globale e le integrazioni Android non sono collegate.
- La build web Wasm al 100% è riuscita (prima build completa 2 min 58 s; ricompilazione finale 1 min 04 s). Ricerca, CORS, player, import/export e apertura offline non sono stati provati in Safari/Chrome. La PWA non è stata pubblicata; Webpack segnala bundle Wasm sopra la soglia raccomandata.
- Non sono stati eseguiti test automatici o prove manuali nel browser.

**Stato:** roadmap di implementazione PWA al 100%; pubblicazione HTTPS e verifica nel browser restano da fare. Questo non equivale alla portabilità di tutte le funzioni Android.
