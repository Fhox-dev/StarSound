# Roadmap: Iride StarSound completa su Web con Kotlin Multiplatform

**Data:** 19 dicembre 2026<br>
**Progetto:** Iride / StarSound<br>
**Stato:** checkpoint 40% completato il 19 dicembre 2026; parità Web completa ancora in corso.

## Obiettivo

Portare l’intera applicazione Iride StarSound su browser e dispositivi installabili, mantenendo tutte le funzioni che l’utente usa nell’app Android.

La versione Web deve usare Kotlin e Compose Multiplatform come codice dell’applicazione. Non si deve ricreare l’app come un sito fatto a mano in HTML/CSS. Il browser richiede comunque un piccolo contenitore tecnico per caricare il programma Kotlin/Wasm e, se si vuole l’installazione dalla schermata Home, i metadati PWA. Quel contenitore non deve contenere una seconda interfaccia dell’app.

Android continuerà a produrre la sua APK. Il Web avrà un artefatto e adattatori propri. Schermate, modelli, regole e protocolli saranno condivisi quando compatibili; le funzioni legate al sistema operativo avranno un adattatore Web con lo stesso risultato per l’utente.

## Correzione del punto di partenza

Le percentuali dei documenti precedenti misuravano attività diverse:

- Il 60% della vecchia roadmap KMP descriveva i passaggi pianificati, non il 60% del codice dell’app convertito.
- Il 100% della vecchia roadmap PWA descriveva un piccolo pacchetto Web: catalogo, ricerca limitata, archivio del browser e player incorporato. Non descriveva la parità con l’app completa.
- La schermata mostrata nel browser non carica la libreria e non è l’app completa. Il prototipo attuale quindi non è un punto di arrivo accettabile.

Per non confondere più questi numeri, questa roadmap parte da **0% di parità Web dell’app completa**. Il lavoro già utile — moduli KMP, protocolli comuni, icone, manifest o worker — verrà conservato solo dopo aver verificato che serva davvero alla nuova architettura.

## Architettura prevista

- **Android:** il modulo app e la produzione APK restano nel progetto.
- **Web:** il modulo Web diventa l’avvio della vera applicazione Compose Multiplatform compilata per Kotlin/Wasm.
- **Riuso prima di tutto:** la UI Compose, i temi, i token, gli asset, le animazioni, i blur e i gradienti già esistenti sono la fonte di verità. Si porta il codice esistente nei source set condivisi quando serve, mantenendone struttura e comportamento; niente schermate ridisegnate a mano o sostituzioni approssimative. Modelli, regole e interfaccia KMP si riusano direttamente dove compatibili; la UI non si ricrea in una app HTML separata.
- **Adattatori Web:** rete del browser, archivio locale, file, audio, riproduzione, notifiche e funzioni di dispositivo vengono implementati con API disponibili sul browser.
- **Adattatori Android:** Media3, servizi e API Android rimangono nel target Android; il loro equivalente Web non deve modificarne il comportamento.

Compose Multiplatform per Web usa WebAssembly e può condividere UI Kotlin, ma la documentazione ufficiale segnala ancora il target Compose Web come Beta; il progetto deve quindi fissare versioni compatibili e mantenere una build ripetibile. Kotlin/Wasm e Compose Web sono due stati di stabilità distinti. [Kotlin/Wasm](https://kotlinlang.org/docs/wasm-overview.html) · [Stato dei target Compose Multiplatform](https://kotlinlang.org/docs/multiplatform/faq.html)

## Rimozione del prototipo Web attuale

La rimozione è prevista, ma **non viene eseguita prima di aver letto e corretto insieme questa roadmap**.

1. Creare una copia di sicurezza verificabile dell’intero progetto e annotare i file modificati localmente.
2. Separare ciò che è solo la mini-app/catalogo attuale da ciò che può servire alla vera app: modulo Web, punto d’ingresso, UI dimostrativa, dati finti o incompleti, fallback del catalogo, player ponte, manifest, icone, worker SQLite e service worker.
3. Rimuovere la schermata e i flussi del prototipo che non appartengono all’app completa. Conservare o riutilizzare manifest, icona, worker e configurazioni solo se sono adatti alla nuova app.
4. Ritirare il link temporaneo del prototipo quando la nuova versione sarà pronta da pubblicare. Nessuna pubblicazione o modifica a GitHub è compresa in questa roadmap.

Nessun file del progetto o servizio esterno viene eliminato in questa fase di scrittura del piano.

## Inventario necessario per dichiarare la parità

Prima di convertire schermate, si crea una tabella con **ogni funzione presente nell’app Android**, il suo percorso nell’interfaccia, il codice che la implementa, i dati coinvolti e l’equivalente previsto per Web. La lista iniziale da controllare comprende:

- Home, ricerca, suggerimenti, brani, album, artisti, playlist e relative pagine.
- Libreria, preferiti, cronologia, coda, download, raccolte e impostazioni.
- Tutti i tipi di playlist, mantenendo identità, proprietario, origine e comportamento.
- Player, controlli, riproduzione in coda, video, testi sincronizzati, karaoke e statistiche.
- Account, accesso, preferenze, backup e ripristino.
- Integrazioni e protocolli presenti nel codice, compresi InnerTube, LRCLIB, Last.fm, Kugou, Kizzy, BetterLyrics, ShazamKit, Paxsenix, SimpMusic e MetroProto, se usati dall’app.
- Funzioni di sistema: file e download, riproduzione in background, notifiche, condivisione, dispositivi audio, casting e riconoscimento musicale.
- Stati di caricamento, assenza rete, permessi negati, errori dei servizi e dati vuoti.

Ogni riga avrà uno stato: **da esaminare**, **comune riusabile**, **adattatore Web necessario**, **equivalente Web completato**, oppure **blocco del browser da risolvere**. Una funzione non sparisce dalla tabella perché il browser non offre la stessa API.

## Traguardi e percentuali

La percentuale indica il completamento delle fasi qui sotto, con peso uguale. Non indica il numero di file spostati né la sola compilazione.

| Traguardo | Lavoro previsto | Criterio di uscita |
| --- | --- | --- |
| **0–10% — Baseline** | Backup; confronto tra APK sorgente e moduli KMP esistenti; inventario iniziale dell’app e del prototipo Web; lista delle differenze note. | Copia di sicurezza pronta e perimetro completo da verificare. |
| **10–20% — Inventario e confini** | Mappatura del grafo di navigazione e dei file sorgente; primo censimento di schermate, protocolli, database e API di piattaforma; categorie iniziali per i futuri adattatori Web. | Tutte le route e le schermate note hanno una sorgente registrata e ogni grande area funzionale compare nella matrice. L’audit azione per azione continua insieme alla migrazione, senza escludere funzioni. |
| **20–30% — Struttura KMP Web** | Verifica delle librerie compatibili; configurazione dei source set e target Wasm; dipendenze browser; separazione ordinata degli adapter. Rimozione controllata della mini-app secondo la sezione precedente e collegamento del root Compose già condiviso. | L’host Web usa una schermata Compose comune già esistente e il database condiviso; la distribuzione Web e la compilazione Android passano; il prototipo non è più nell’entry point. La radice Android completa è il lavoro del blocco UI successivo. |
| **30–40% — Fondamenta UI e navigazione condivisa** | Portare tema, motion policy, nomi delle destinazioni e costruzione dei link interni in codice comune. Conservare il grafo e il comportamento Android mentre si prepara il root multipiattaforma. | Le route Android e i collegamenti interni usano il contratto condiviso; il tema e le policy di movimento comuni sono disponibili al target Web. L’host Web resta dichiaratamente parziale. Build e test al checkpoint. |
| **40–50% — Root e schermate principali** | Collegare il root reale e il navigatore KMP; portare le schermate Home, Ricerca, Libreria e Account/Impostazioni usando il codice Compose esistente e i relativi adattatori, senza pagine dimostrative. | Il Web apre le schermate principali, naviga tra loro e usa gli stessi stati e azioni dell’app Android. |
| **50–60% — Catalogo, libreria e dati** | Portare pagine di brani, album, artisti, playlist, cronologia, download e raccolte. Collegare archivio Web, preferenze, backup e ripristino senza perdere identità o proprietà delle playlist. | Le pagine di catalogo e libreria usano dati reali; archivio e preferenze persistono dopo chiusura e riapertura del browser. |
| **60–70% — Rete e protocolli** | Collegare i client e le sorgenti usate dall’app; motore HTTP browser; gestione CORS, errori, timeout, limiti e autenticazione senza esporre segreti. Completare ricerca e risultati online. | Le operazioni online previste dalla matrice hanno flussi Web e gestione degli errori. Build di traguardo al 70%. |
| **70–80% — Riproduzione e contenuti** | Player Web e coda; testi; video; karaoke; statistiche; transizioni e controlli. Per le funzioni senza API browser identica si implementa l’equivalente concordato e si annotano i limiti effettivi. | Tutte le voci di questa famiglia hanno un adattatore e un esito definito. Build al traguardo dell’80%. |
| **80–90% — Account, impostazioni e funzioni di dispositivo** | Impostazioni e accessi; download/file; modalità offline; riproduzione in background; notifiche, condivisione, dispositivi audio, integrazioni e casting, dove supportati. Gestione esplicita dei permessi e delle limitazioni iOS/browser. | Ogni funzione di piattaforma ha un equivalente funzionante o un blocco documentato da risolvere prima del 100%. Build al 90%. |
| **90–100% — Chiusura della parità** | Confronto finale riga per riga con l’inventario Android; completamento delle funzioni mancanti; controlli di layout e accessibilità; rifinitura avvio, installazione, cache e aggiornamento della PWA. Documentazione di build e distribuzione. | Tutte le funzioni richieste sono implementate; la build Web e la compilazione Android pertinente passano; nessun controllo visibile è finto o senza azione. Build finale al 100%. |

### Regola sui controlli

Come richiesto ora, niente build o test dopo le singole modifiche: a ogni checkpoint del 10% si esegue una build del target interessato e test mirati sulle funzioni appena completate. Non si rilancia l’intera suite a ogni passaggio se non riguarda il codice cambiato. La build da sola prova solo che il codice compila; la parità funzionale si valuta anche riga per riga sulla matrice e con controlli mirati del flusso. Se un controllo fallisce, si corregge prima di avanzare.

## Cosa significa 100%

Il 100% significa che:

1. ogni schermata, azione, protocollo, tipo di playlist e funzione presente nell’app è rappresentato nella matrice;
2. ogni voce richiesta esiste nella versione Web e ha un comportamento utile, non una schermata dimostrativa o un pulsante inattivo;
3. la persistenza e i backup non perdono i dati;
4. la build Web produce l’app Compose/Wasm completa e l’app Android continua a usare il proprio target;
5. le limitazioni dei browser sono risolte con un equivalente oppure sono state discusse e approvate da te. Una funzione rimasta solo “non supportata” impedisce di chiamare il lavoro 100%.

“Stessa applicazione” non significa che Web possa usare le API privilegiate di Android. Se una funzione dipende da Media3, ShazamKit, accesso ai file, riproduzione in background o API non esposte dal browser, serve un adattatore o una soluzione di piattaforma. Se il browser non consente un risultato equivalente, quel limite viene mostrato prima di decidere come procedere.

La verifica finale deve confrontare le schermate Android e Web usando lo stesso codice UI condiviso, gli stessi asset, temi, transizioni, blur e gradienti. Differenze visibili restano aperte finché non vengono corrette o discusse; un adattamento tecnico non è una licenza per ridisegnare la schermata.

## Regole di lavoro

- Lavorare nella cartella locale indicata, senza sovrascrivere l’APK o il codice Android.
- Prima della fase che rimuove il prototipo, fare backup e ricontrollare i file interessati.
- Non pubblicare né inviare nuovi link finché l’app completa non è pronta.
- Avanzare per blocchi; a ogni 10% inviare un riepilogo breve su Telegram ed eseguire la build e i test mirati previsti.
- Se emerge un limite tecnico che impedisce la parità, documentarlo con il punto preciso della matrice prima di dichiarare completato il blocco.
- Il lavoro locale è autorizzato. Ogni cancellazione del prototipo sarà preceduta da backup e verifica dei file; nessuna pubblicazione o modifica a servizi esterni è autorizzata.

## Stato operativo — 19 dicembre 2026

- Avanzamento della nuova parità Web completa: **40%** — struttura KMP/Wasm, tema e motion condivisi, contratto delle route e collegamenti interni allineati; l’host Web usa ancora il root Compose della libreria e non è l’app completa. L’audit dettagliato di ogni azione resta aperto durante la migrazione.
- Backup integrale creato e aggiornato in C:\Archivio\StarSound-20261219-web-parity-start; hash SHA-256 dei sorgenti chiave corrispondenti.
- Inventario in docs/WEB_PARITY_MATRIX.md: 122 file di schermate registrati, 77 destinazioni collegate al composable Android e audit meccanico degli import completato; i callback e gli stati sono ancora da verificare.
- I target Wasm di sharedLogic e sharedUi compilano; Room usa il worker SQLite esistente e gli adattatori browser iniziali includono database, preferenze, rete, ordinamento e compressione Gzip.
- webApp dichiara sharedLogic e sharedUi tra le dipendenze. L'entry point usa `SharedLibraryApp` e il database Room condiviso, ma non contiene ancora le schermate Android complete.
- Il version catalog usa DataStore 1.3.0 per abilitare lo storage web persistente. Il driver bundled Android/iOS/desktop resta nei rispettivi source set.
- Gate 0–10% completato: backup e baseline iniziale registrati. L’audit dettagliato di interazioni e stati prosegue nel blocco 10–20%.
- Gate 10–20% completato: 77 destinazioni associate ai sorgenti Android; inventario iniziale delle 122 schermate e conteggio meccanico dei callback registrati per revisione manuale.
- Checkpoint build al 20%: :sharedLogic:compileKotlinWasmJs, :sharedUi:compileKotlinWasmJs, :webApp:wasmJsBrowserDistribution e :app:compileDebugKotlin riusciti. Nessun APK assemblato.
- Checkpoint test al 20%: :sharedLogic:jvmTest 390/390 e :sharedUi:jvmTest 251/251 passati. I test verranno rieseguiti ai prossimi checkpoint previsti.
- La distribuzione Web e i test hanno superato il checkpoint del 20% prima della sostituzione del prototipo. Le modifiche successive della fase 20–30% non sono ancora state compilate; il traguardo certifica inventario e impalcatura tecnica, non la parità funzionale.
- Fase 20–30% avviata: le sei route principali ora usano costanti in sharedLogic; le destinazioni secondarie restano definite nel grafo Android finché non viene migrato il navigatore.
- Dopo il backup aggiornato e verificato, l'entry point del mini catalogo, il database di prova, la ricerca web specifica e il player iframe sono stati rimossi. Manifest, icone, service worker e contenitore minimo PWA sono mantenuti.
- L'entry point Web usa ora lo stesso `SharedLibraryApp` già usato dai target desktop e iOS. Questa UI contiene solo la libreria condivisa e le classifiche; la parità con tutte le schermate Android è ancora lontana.
- La prima esecuzione ha trovato due incongruenze nelle policy comuni e import di test mancanti; corretti in sharedLogic e verificati al nuovo passaggio.
- Gate 20–30% completato: il prototipo catalogo/iframe è fuori dall'entry point; Web e Android compilano dal workspace aggiornato.
- Checkpoint al 30%: `:sharedLogic:compileKotlinWasmJs`, `:sharedUi:compileKotlinWasmJs`, `:webApp:wasmJsBrowserDistribution` e `:app:compileDebugKotlin` riusciti. Nessun APK assemblato.
- Test al 30%: `:sharedLogic:jvmTest` 390/390 e `:sharedUi:jvmTest` 251/251 superati.
- La build crea la distribuzione Compose/Wasm ma segnala dimensioni superiori alla soglia Webpack consigliata; verranno valutati dopo aver collegato le schermate reali, senza ridurre l'interfaccia.
- Fase 30–40 completata: il tema e le policy di movimento comuni sono disponibili al target Web; Android e i collegamenti interni usano il contratto condiviso delle destinazioni e i builder URI-safe. Le route mancanti sono state corrette dopo il checkpoint.
- Checkpoint al 40%: `:sharedLogic:compileKotlinWasmJs`, `:sharedUi:compileKotlinWasmJs`, `:webApp:wasmJsBrowserDistribution` e `:app:compileDebugKotlin` riusciti. Nessun APK assemblato.
- Test al 40%: `:sharedLogic:jvmTest` 395/395 e `:sharedUi:jvmTest` 251/251 superati; 646 test totali, zero errori o fallimenti.
- Prossima fase 40–50%: collegare il root e il navigatore reale nel modulo condiviso e portare Home, Ricerca, Libreria e Account/Impostazioni usando i composable esistenti. Il Web attuale mostra solo la UI KMP di libreria già condivisa con Desktop/iOS e non è l’app completa.
- Fase 40–50% avviata: aggiunto il navigatore Compose Multiplatform al modulo UI comune e un root condiviso per le quattro destinazioni principali, predisposto per il resto del grafo. Android lo usa già mantenendo i composable e le transizioni esistenti; il Web non è ancora collegato perché le schermate dipendono da servizi, risorse e API Android da portare con i loro adattatori.
- Nel codice comune sono stati portati anche lo stato/rendering del gesto Back, le coordinate di layout con actual Android/Web, la regola di navigazione delle transizioni nella ricerca e il tipo di categoria Account. L’adapter Android conserva la gestione del gesto predittivo nativo.
- Nota di verifica: la build verde al 40% precede l’aggiunta del nuovo host comune e il collegamento in `MainActivity`; questi cambiamenti appartengono al blocco 40–50 e verranno verificati al relativo checkpoint, senza build intermedie.

## Documenti e riferimenti

- MIGRATION_PLAN.md: migrazione generale KMP; i suoi gate completati non misurano la parità dell’app Web.
- PWA_ROADMAP.md: roadmap PWA precedente, limitata al prototipo Web e non valida come percentuale dell’app completa.
- [Kotlin/Wasm](https://kotlinlang.org/docs/wasm-overview.html)
- [FAQ e stato dei target Compose Multiplatform](https://kotlinlang.org/docs/multiplatform/faq.html)
- [PWA installabili](https://developer.mozilla.org/en-US/docs/Web/Progressive_web_apps/Guides/Making_PWAs_installable)
- [Installare una web app su iPhone](https://support.apple.com/guide/iphone/add-a-website-icon-to-the-home-screen-iph42ab2f3a7/ios)
