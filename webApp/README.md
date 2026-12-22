# Iride nel browser

La web app usa Kotlin Multiplatform e Compose/Wasm nello stesso progetto dell'APK Android. `:app` resta il target Android; `:webApp` avvia il codice Compose condiviso.

## Stato della conversione

Il punto d'ingresso usa `SharedLibraryApp`, già condiviso con i target desktop e iOS, e `InternalDatabase`, Room comune al progetto. Il catalogo di prova, l'archivio fittizio e il player iframe sono stati rimossi.

La conversione dell'app Android è ancora in corso. Il target Web attuale non contiene ancora le schermate Android complete, il player, la coda, le impostazioni e le integrazioni. Non è pronto per essere presentato come versione Web completa.

## Creare la distribuzione

Da PowerShell, nella cartella del progetto:

```powershell
.\gradlew.bat :webApp:wasmJsBrowserDistribution
```

La distribuzione statica viene creata in `webApp/build/dist/wasmJs/productionExecutable`. Per installarla come app, pubblicare tutta la cartella su HTTPS. Per una prova locale serve un server su `localhost`; l'apertura diretta di `index.html` non abilita service worker e installazione PWA.

`index.html` contiene solo il contenitore tecnico che avvia Compose/Wasm e i metadati PWA. La schermata applicativa è scritta in Kotlin/Compose.

Quando viene distribuita una nuova versione, aumentare `CACHE_VERSION` in `src/wasmJsMain/resources/service-worker.js` per sostituire i file in cache.
