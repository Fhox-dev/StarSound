# Revisione della custodia del vinile

Direzione: cartone rivestito quasi nero, pigmento estratto dalla copertina dell'album, titolo condensato centrato, spazio vuoto intenzionale e minuscola composizione serif delle tracce. La lista appartiene alla stampa, non è una lista scorribile dell'interfaccia.

Riferimenti fotografici osservati prima del progetto:

- [Lord Huron, Vide Noir: retro fotografato](https://www.turntablelab.com/products/lord-huron-vide-noir-vinyl-2lp): proporzioni del testo e riflesso ampio della superficie.
- [808 State, Pacific: dettaglio del bordo](https://www.ebay.com/itm/225818259200): cartone esposto, abrasioni concentrate sull'angolo e stampa fine.
- [Hendrix, Axis: dettaglio di dorso e pellicola](https://bid.omegaauctions.co.uk/auction/lot/107-the-jimi-hendrix-experience---axis-bold-as-love-lp-stereo-analogue-productions-box-set---uhqr-0001/?lot=29362&sd=1): stratificazione del bordo e riflessi non uniformi.

Implementazione: le due facce e i bordi condividono i vertici di un parallelepipedo sottile. Proiezione prospettica, lieve sollevamento, inclinazione, ombra sulla sagoma e riflesso cambiano con la rotazione. A 90 gradi rimane il dorso. Grana, abrasioni spezzate e piccola piega d'angolo sono stabili per album. Nessuna texture fotografica dei riferimenti viene distribuita nell'app.

Il testo è misurato con StaticLayout Android. Vengono mantenute le prime 40 tracce nell'ordine originale, senza ellissi. Le due colonne si leggono prima dall'alto in basso a sinistra, poi a destra. Corpo e interlinea diminuiscono fino a contenere i titoli completi. Nessun gesto di scorrimento sul retro.

## Verifiche eseguite

Harness Android locale, compilato direttamente con lo stesso AlbumSleeveRenderer.java di produzione ed eseguito sull'emulatore Android 36.1. Non si tratta di una prova completa della schermata AlbumScreen o dei suoi gesti.

- 7 composizioni: 0, 4, 12, 18, 40, 40 con titoli molto lunghi e 48 tracce (stampate solo le prime 40).
- Controlli automatici su numero, ordine, margini, ingombri del testo, interruzioni di riga, assenza di sovrapposizioni e bordo inferiore.
- Stress aggiuntivo: 40 titoli senza spazi da 700 caratteri e titolo album molto lungo.
- 9 fotogrammi osservati: 0, 30, 60, 85, 90, 95, 120, 150 e 180 gradi.
- Primo controllo ha individuato un margine errato sul blocco dei pochi brani; corretto e ripetuto.
- Revisione visiva ha individuato ombra rettangolare a 90 gradi; sostituita con ombra della sagoma proiettata e verificata nuovamente.

Controlli finali del renderer superati. Nessuna prova dichiarata su dispositivo fisico, gesture reali dell'app o fluidità in tempo reale.

Gli artefatti locali di verifica sono in `.codex-remote-attachments/vinyl-preview/`: `layouts.png`, `rotation.png`, `report.json`, `checks.json`, `done.txt`; sorgente del piccolo harness e `Render.ps1` sono conservati nella stessa cartella.

## Ritocchi successivi

La custodia ora riceve direttamente il percorso di `CollectionArtworkShape`, ottenuto con la forma già presente nell'app: raggio del 5% e `FolioShape` con smoothing 0.6. Il renderer usa quel percorso per ritagliare fronte e retro e ricava da esso anche i bordi estrusi; nessun secondo arrotondamento indipendente. La tessellazione adattiva dei bordi ha tolleranza inferiore al pixel nello spazio della stampa. L'ingombro a riposo coincide con quello originale.

Per 1, 4 e 8 tracce il corpo parte rispettivamente da 44.4, 39.6 e 33.2 unità su una stampa da 1024; diminuisce soltanto se l'ingombro misurato lo richiede. Il blocco dei pochi brani segue il margine sinistro effettivo del titolo centrato, non il centro della pagina. Negli esempi provati il caso di 8 tracce con titoli lunghi scende a circa 27.6. Le colonne e il limite di 40 rimangono invariati. Pellicola leggermente più luminosa con piccoli segni sottili, mantenendo pigmento e usura.

La gesture espone avanzamento e fase di recupero alla custodia. Durante la chiusura il flip manuale viene fermato e l'angolo segue il progresso combinato della gesture e della transizione reale della pagina. Il fronte è raggiunto in anticipo rispetto al cambio della copertina. In caso di cancellazione la stessa curva viene percorsa al contrario; il flip manuale riprende dal suo angolo sospeso. La navigazione senza volo condiviso usa un ritorno breve che non prolunga la transizione.

Verifiche dei ritocchi:

- Harness Android con la vera `CollectionArtworkShape` di produzione, non una copia della sua formula.
- 8 composizioni: 1, 4, 8, 12, 18, 40, 40 con titoli lunghi e 48 tracce limitate a 40; controlli su allineamento, margini e assenza di sovrapposizioni.
- 9 angoli di rotazione e immagini del contorno originale.
- Campioni di chiusura, commit rapido e cancellazione con la funzione di movimento usata dall'app: `closing.png`.
- `:app:testFossDebugUnitTest --tests com.metrolist.music.ui.component.AlbumSleeveMotionTest`: 2 test superati, zero errori. Scenari con durate da 1 a 1000 ms, progressi di gesture diversi e recupero inverso.

Si tratta di verifiche del renderer e del modello di movimento. Non sono state eseguite gesture manuali sulla schermata completa dell'app o prove su dispositivo fisico.
