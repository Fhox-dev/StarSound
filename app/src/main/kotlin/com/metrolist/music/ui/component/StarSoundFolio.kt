package com.metrolist.music.ui.component


import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.IrideShapes
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.screens.releases.ReleaseSpotlightMetrics
import com.metrolist.music.R
import com.metrolist.music.ui.theme.strokeCard
import com.metrolist.music.ui.utils.rememberReducedMotion

/**
 * STARSOUND FOLIO — protocollo visivo delle pagine, derivato da Home e Libreria > Album.
 *
 * Questo file è il punto di riferimento per modificare il comportamento di TUTTE le pagine.
 * IridePageLayout (liste/griglie), IridePageFrame (contenuti verticali), IridePageTopBar e
 * LibraryGridPage sono adattatori dello stesso protocollo, non stili alternativi.
 *
 * MOTION E CARICAMENTO
 *
 * StarSoundFolioSection possiede un unico ingresso per titolo, controlli, contenuto e footer.
 * Il blocco completo parte sollevato verso l'utente: il bordo superiore ruota in prospettiva
 * intorno alla base e la scala rientra nel piano dello schermo con la molla SectionEntrance.
 * irideDepthEnter possiede inclinazione, scala e distanza della camera; non traslare sull'asse Y.
 * Non sovrapporre wipe del testo o variazioni animate delle dimensioni.
 * L'ingresso parte quando il blocco entra nel viewport, una sola volta per sessione: il prefetch
 * lazy non deve consumarlo. Nella Home i blocchi visibili entrano in ordine dall'alto verso
 * il basso, con breve sfalsamento; quelli gia fuori schermo non bloccano il viewport attuale.
 * Le liste con meno di quattro brani occupano solo le righe effettive, senza slot vuoti.
 * StarSoundFolioSectionSkeleton sostituisce l'intero blocco durante l'attesa,
 * senza anticipare il titolo reale. La preparazione delle prime copertine procede in parallelo
 * alla composizione, con attesa massima SectionArtworkBudgetMillis; la rete non blocca la pagina.
 * Le sezioni indipendenti non si attendono tra loro. I batch iniziali possono crescere senza
 * cambiare ordine o altezza delle righe gi? presentate. StarSoundFolioMediaShelf instrada le tracce
 * audio verso SharedQuickPicksCarousel e YouTubeListItem: copertina piccola, titolo e artista.
 * Solo album, playlist, artisti e video reali usano tile grandi. Non usare YouTubeGridItem per
 * trasformare una traccia audio in una card con play centrale, nemmeno in Trending o Similar to.
 * La Home sperimenta due soli ruoli tipografici: Satoshi Bold nei titoli e IBM Plex Mono nel testo,
 * nei controlli e nei menu long press. homeType converte uno stile tra i due ruoli; il display
 * conserva proporzioni naturali, senza stiramenti, e maiuscole normali per la leggibilita.
 * Il tema resta locale alla Home; i menu conservano la tipografia sorgente nella presentazione
 * globale che cattura lo sfondo, cosi blur e grana mantengono la stessa sorgente Folio.
 * Durante l'ingresso dei blocchi Home, la sfocatura usa raggio e curva del menu contestuale;
 * si azzera a fine animazione e con movimento ridotto. I titoli non espongono refresh locali.
 * Gli avatar degli artisti passano da rememberArtistThumbnail e ItemThumbnail: scelta del provider,
 * riparazione e cache sono gli stessi della pagina artista. Un URL assente non elimina la sezione.
 * Your mood usa soltanto i chip e gli endpoint reali del feed; non inventare categorie prive
 * di endpoint ne richieste aggiuntive per scoprirle. Cache, retry e poster seguono il loader mood.
 * La sincronizzazione resta un indicatore sovrapposto, senza occupare spazio nella lista.
 * I mood mostrano skeleton durante la richiesta; la preparazione dei poster precede la
 * pubblicazione iniziale dei mix. Aggiornare poi l'artwork senza sostituire le card visibili.
 * Ogni carosello, selettore e pannello usa rubberBandOverscroll sull'asse corretto e disabilita
 * lo stretch nativo. Il gesto orizzontale lascia il movimento verticale alla pagina.
 * Con movimento ridotto, ingressi, shimmer, indicatori e ritorni elastici diventano statici.
 *
 * FILOSOFIA
 *
 * Il titolo grande mantiene la posizione iniziale e scorre verso l'alto insieme al contenuto,
 * senza dissolvenze, ridimensionamenti o un titolo piccolo persistente. Home e le pagine
 * principali iniziano dal titolo; nelle pagine con navigazione i pulsanti precedono il titolo,
 * come in Album. Il titolo non possiede uno sfondo.
 *
 * La fascia superiore è SEMPRE trasparente: anche dopo la scomparsa del titolo non si deve generare
 * un pannello nero, una Surface, una barra Material con elevazione o una linea larga quanto lo
 * schermo. Solo i gruppi di pulsanti acquistano il box della pagina Album quando il contenuto
 * raggiunge la loro area. Il valore che attiva il box dipende dalla posizione del contenuto, non
 * dalla semplice scomparsa del titolo. Ricerca e selezione sono contenuti contestuali: possono
 * occupare spazio tra i pulsanti senza reintrodurre il titolo piccolo.
 * I box sfocati campionano contenuto e sfondo già compositi,
 * con blur a 64 dp e tinta nera al 25% (45% quando il blur non è disponibile):
 * testo e immagini sottostanti devono sfocarsi senza riemergere nitidi attraverso il filtro.
 * Navigazione e mini player usano la stessa tinta all'84% (96% senza blur) sulle pagine neutre.
 * Sulle pagine con artwork tutti i pannelli riprendono lo stesso pigmento della pagina al 40%,
 * senza sovrapporre un nuovo bianco o nero. Pigmento e colore del testo si pubblicano insieme.
 * Il mini player usa lo stesso renderer delle floating pills, senza blur o tinta progressivi.
 * La superficie uniforme inizia alla linea divisoria, estesa fino ai bordi dello schermo.
 * La copia sfocata resta opaca: il testo originale non deve riemergere sotto il vetro. I pannelli inferiori campionano
 * la stessa pagina rasterizzata; il blur di navigazione riguarda solo la fascia inferiore.
 * I gradienti della pagina vanno nello slot background, così fanno parte dello snapshot.
 * Il velo superiore parte al 100% di opacità e sfuma verso il basso senza un bordo visibile.
 * Usa il colore dello sfondo: nero sulle pagine nere, colore del gradiente sulle pagine colorate.
 * Gli artisti conservano pigmenti reali senza modificarne luminosità o saturazione.
 * ArtworkContrast accetta tinte già molto scure oppure chiare leggibili con testo nero,
 * con un margine per la grana. Le tinte intermedie ricadono sul nero; sfondo e testo cambiano insieme.
 * Gli artisti campionano i bordi della foto: la tinta arretra in parallasse verso la base bianca
 * o nera dopo uno scorrimento iniziale, mantenendo tutta la schermata tinta all'apertura.
 * Risalendo riappare la tinta, senza aloni radiali o animazioni temporizzate.
 * Foto e tinta sono preparate insieme e riusate dalla cache. Il blur originale si applica solo
 * scorrendo verso i brani, mai al trascinamento verso il basso.
 * Gli album cercano gli accenti prima dei neutri e ricavano posizione e dimensione delle
 * campiture dalla copertina. La tinta arriva dall'alto e sfuma su fondo scuro;
 * le campiture restano ancorate al bordo superiore.
 * Anche il velo
 * superiore usa questa tinta, come negli album.
 * il velo appare in FadeDurationMillis solo quando la foto esce dal viewport.
 *
 * MENU DEI TRE PUNTINI
 *
 * Il riferimento grafico canonico è il pannello aperto da Libreria > Album > tre puntini,
 * non soltanto il pulsante che lo apre. TUTTI i menu di azioni nell'header Folio (incluse
 * impostazioni, account e importazione Spotify) sono generati da IridePageTopBar.
 * Le schermate passano solo menuSections con StarSoundFolioMenuAction a IridePageLayout,
 * IridePageFrame o IridePageHeaderLayout: Folio genera automaticamente il pulsante,
 * lo stato di apertura e il pannello. StarSoundFolioMenu è privato e non espone personalizzazioni
 * grafiche alle schermate. Anche gli Album usano lo stesso header, senza una copia locale.
 * Il pannello mantiene sfondo sfocato, bordo, angoli, larghezza e righe compatte degli Album.
 * Le schermate definiscono solo etichette, icone, selezione e azioni; non ricreano DropdownMenu
 * Material o copie locali dello stile. Il pannello appare completo anche quando i box dei
 * pulsanti sono ancora trasparenti: non applicare al menu il progress dell'header.
 * Il popup vive in una finestra separata: il suo osservatore mantiene attivo lo snapshot e
 * ridisegna il blur dall'interno del clip, anche quando i box dell'header sono trasparenti.
 * Per modificare questa grafica, aggiornare StarSoundFolioMenu e i valori Menu qui sotto:
 * tutte le schermate Folio ereditano la modifica dallo stesso componente privato.
 * Anche le liste dei pannelli usano starSoundFolioGestures e overscrollEffect = null: ai bordi
 * continuano a muoversi con la stessa resistenza progressiva e molla della pagina. Il contenuto
 * resta nel clip del pannello; superficie e scrollbar rimangono ferme durante il trascinamento.
 *
 * PLAYER E SCORRIMENTO
 *
 * Ogni sezione Folio, inclusi menu, coda e cronologia del player, usa starSoundFolioGestures:
 * inerzia nativa, resistenza progressiva ai bordi e ritorno elastico, senza stretch Android.
 * Il fullscreen si richiama accanto alla stella; nella coda lo stesso slot passa alla cronologia.
 * IrideMp3DisplayHost ridimensiona il display e il footer nella finestra del player.
 * Nessun secondo pannello sostituisce l'originale: geometria, inset, raggi e trasporto dipendono
 * dallo stesso avanzamento reversibile. StarSoundFolioPlayerPanel allarga il footer fino ai bordi;
 * il minutaggio resta sopra la barra, titolo e autore restano sotto. Fullscreen resta a destra;
 * i tre puntini restano disponibili anche in fullscreen. Il viewport si estende
 * gradualmente dietro al footer: quando i controlli sfumano non resta una fascia vuota.
 * Il bordo superiore del footer ? concavo, con la curva rivolta verso il viewport. Gli inset
 * originali vengono ripristinati prima del rientro e il passaggio tra finestre avviene
 * solo dopo aver disegnato la geometria finale, senza un secondo ridimensionamento.
 * Il trasporto separato usa IrideMp3WheelGeometry: simboli, dimensioni e centri sono quelli
 * della ghiera, senza una seconda scala. Il video resta nel display verticale: il sensore
 * ruota solo la superficie del filmato. I testi rispettano l?allineamento salvato e leggono
 * la posizione viva del player; solo una vera anteprima di seek la sostituisce. Il pannello nero e le azioni
 * contestuali sfumano insieme; condividi, traduci e canta occupano tre parti uguali in alto,
 * senza box, e mascherano solo il testo sottostante. I filtri usano StarSoundFolioChoiceButton
 * compatto, senza riempimenti bianchi, dentro lo stesso viewport dei brani. Il filtro mostra
 * corrispondenze reali, anche nessuna, e ne anticipa la riproduzione senza eliminare gli altri
 * brani. ALL ripristina l'ordine manuale. Solo la cronologia mostra IridePageTitle.
 *
 * SUPERFICI E AZIONI
 *
 * Il menu di Libreria > Album definisce il vetro Folio, il raggio di 18 dp e il bordo da 1 dp.
 * Menu, controlli flottanti, ultima uscita e finestre usano la stessa cornice sottile.
 * Le impostazioni usano una cornice per gruppo, con divisori tra le righe.
 * Copertine e avatar mantengono il filetto sottile di Libreria.
 *
 * I comandi di riproduzione delle collezioni usano la capsula di alpha33, con
 * Play/Pausa pieno e azioni complementari circolari con bordo.
 * Le azioni terziarie usano testo o icone di direzione.
 * I filtri esprimono la selezione con un riempimento più forte e lo stato accessibile.
 *
 * Artisti, album e playlist condividono StarSoundFolioCollectionControlPanel. Play e pausa
 * occupano un box da 64 dp, con le azioni adiacenti da 48 dp e il gruppo centrato.
 * Campi di ricerca a fondo tenue e raggio fisso. La ricerca principale richiama
 * il vetro e il bordo quando il contenuto scorre sotto i controlli.
 * Le classifiche usano StarSoundFolioRankedSongRow per aggiungere il numero al renderer
 * condiviso dei brani. StarSoundFolioDialog possiede superficie e tipografia dei popup.
 *
 * Il movimento elastico appartiene all'intera pagina (titolo, contenuto e pulsanti insieme). Vale a
 * entrambi i bordi anche con zero elementi o con contenuto più corto dello schermo. Non usare
 * canScrollForward/canScrollBackward per DISABILITARLO quando entrambi sono false. Ogni pagina deve
 * avere un ricevitore di gesti esteso al viewport, anche nello stato vuoto. Un solo
 * rubberBandOverscroll verticale deve essere applicato al frame esterno; disabilitare lo
 * stretch/glow Android nei figli tramite LocalOverscrollFactory e overscrollEffect = null. Le liste
 * orizzontali possono conservare il proprio movimento elastico orizzontale.
 *
 * MIGRAZIONE / MANUTENZIONE (anche per future sessioni di sviluppo)
 *
 * Prima di applicare Folio ELIMINARE il vecchio proprietario della barra: topBar di Scaffold,
 * CollapsingScreenHeader, exitUntilCollapsedScrollBehavior, relativa nestedScrollConnection,
 * FrostedPageTitleBar, scrolledTopBarBackground e copie locali di titoli/fade/elevazioni.
 * SOSTITUIRE la struttura con IridePageLayout o IridePageFrame; non sovrapporre due sistemi.
 * IridePageFrame con ScrollState possiede verticalScroll: rimuoverlo dal Column interno.
 * Liste/griglie lazy usano IridePageLayout e mantengono il proprio stato e contenuto; il titolo
 * visibile nella lista scorre con il contenuto. L'elemento del titolo ha indice 0: includerlo nei
 * conteggi headerItems usati da riordino e scrollbar, senza
 * aggiungere un secondo titolo nel contenuto. Il fondo e gli stati vuoti appartengono allo stesso
 * viewport; non sostituire il frame con un Box vuoto quando la lista non contiene risultati.
 *
 * Spostare azioni e filtri negli slot navigationIcon/actions/pageControls/overlay; mantenere le
 * funzioni della pagina senza conservare la grafica della precedente barra. Le schermate WebView
 * usano il frame con viewport finito e integrano il nested scroll della vista, evitando di misurare
 * una WebView o una lista lazy dentro un Column verticale infinito. Non aggiungere tempi di
 * animazione, molle, dimensioni o sfondi locali per "correggere" una singola pagina: modificarli
 * qui cambia il protocollo per tutte le pagine collegate.
 *
 * PUNTI DI MODIFICA
 *
 * FadeDurationMillis cambia il tempo di dissolvenza dei box dei pulsanti e del velo. TitleFontSize,
 * TitleLineHeight e le spaziature regolano la tipografia e la posizione comuni. RubberBandResistance/Damping/Stiffness regolano il trascinamento e il
 * ritorno di tutte le pagine. IridePageLayoutDefaults deve restare un insieme di alias: non
 * ripristinare valori indipendenti negli adattatori o nelle schermate.
 *
 * Il frame con ScrollState scorre contenuti normali; il frame con ScrollableState mantiene un
 * viewport finito per WebView, player e pager. Un documento nativo pubblica il proprio offset per
 * lo scorrimento del titolo, ma il box dei pulsanti dipende sempre dalla posizione reale del
 * viewport. Usare StarSoundFolioWebView per inoltrare al frame i gesti rimasti ai bordi del documento.
 */
/** First-version visibility switch for optional top-end indicators and overlays. */
internal const val SHOW_FOLIO_TOP_END_EXTRAS = false

object StarSoundFolio {
    val SettingsRowHorizontalPadding = IrideDesignTokens.SettingsRowHorizontalPadding
    val SettingsRowVerticalPadding = IrideDesignTokens.SettingsRowVerticalPadding
    val SettingsTitleBottomSpacing = IrideDesignTokens.SettingsTitleBottomSpacing
    const val SettingsSurfaceTintOpacity = 0.04f

    val ShelfPagerFooterHeight = IrideDesignTokens.FolioShelfPagerFooterHeight
    val ShelfMosaicGap = IrideDesignTokens.FolioShelfMosaicGap
    val PlaylistBadgeMinSize = 18.dp
    val PlaylistBadgeMaxSize = 24.dp
    val PlaylistBadgeInset = 5.dp
    val PlaylistBadgeHaloRadius = 3.dp
    const val PlaylistBadgeHaloAlpha = 0.22f
    const val PlaylistBadgeWhiteAlpha = 1f
    const val FadeDurationMillis = 700
    const val TopScrimOpacity = 1f
    val TopScrimFadeHeight = 12.dp
    val TopScrimCameraGap = 8.dp
    const val ArtworkBackgroundBrightness = 0.9f
    const val ArtworkMaximumLuminance = 0.10f
    val ArtworkGradientHeight = 380.dp
    const val ArtistGradientViewportFraction = 0.30f
    const val ArtistBackgroundInitialExtent = 2.2f
    const val ArtistBackgroundParallaxFactor = 0.20f
    val ArtworkTransparentTail = 24.dp
    val ArtistTitleOverlap = 44.dp
    val ArtistArtworkFadeHeight = 64.dp
    val ArtworkPullFadeHeight = 96.dp
    const val ArtworkPullFadeScale = 1.5f
    val ArtistPhotoBlurRadius = 40.dp
    val ArtistPhotoBlurLead = 160.dp
    // Smootherstep reaches both ends with zero slope, avoiding a visible cutoff below controls.
    fun topScrimBrush(color: Color) = Brush.verticalGradient(
        colorStops = Array(33) { index ->
            val fraction = index / 32f
            val fade = fraction * fraction * fraction * (fraction * (fraction * 6f - 15f) + 10f)
            fraction to color.copy(alpha = TopScrimOpacity * (1f - fade).coerceIn(0f, 1f))
        },
    )
    fun bottomScrimBrush(color: Color, startFraction: Float = 0f, endFraction: Float = 1f) =
        Brush.verticalGradient(
            colorStops = Array(33) { index ->
                val fraction = index / 32f
                val fade = fraction * fraction * fraction * (fraction * (fraction * 6f - 15f) + 10f)
                (startFraction + fraction * (endFraction - startFraction)) to
                    color.copy(alpha = color.alpha * fade)
            },
        )
    val FrostedBlurRadius = 64.dp
    val NavigationFrostBlurRadius = 36.dp
    const val FrostedSurfaceOpacity = 0.25f
    const val FrostedFallbackOpacity = 0.45f
    const val FrostedLightTintOpacity = 0.10f
    const val FrostedGlassBackdropOpacity = 0.20f
    const val FrostedLightSurfaceOpacity = 0.50f
    const val FloatingPillSurfaceOpacity = 0.84f
    const val FloatingPillFallbackOpacity = 0.96f
    const val ArtworkPanelTintOpacity = 0.40f
    fun floatingPillSurfaceAlpha(backdrop: FrostBackdrop?, backgroundColor: Color? = null): Float =
        if (backgroundColor != null && backgroundColor != Color.Black) ArtworkPanelTintOpacity
        else if (backdrop == null) FloatingPillFallbackOpacity else FloatingPillSurfaceOpacity
    const val MiniPlayerFrostWaviness = 0.10f
    val MiniPlayerTopSpacing = 16.dp
    val MiniPlayerDividerHorizontalInset = 0.dp
    val MiniPlayerDividerOffset = 10.dp
    val MiniPlayerBackdropTopOffset = MiniPlayerDividerOffset
    val MiniPlayerDividerStroke = 0.5.dp
    const val MiniPlayerDividerOpacity = 0.18f
    fun frostedSurfaceColor(contentColor: Color, backgroundColor: Color? = null): Color =
        backgroundColor?.takeIf { it != Color.Black } ?:
            if (contentColor.luminance() < 0.5f) Color.White else Color.Black
    fun frostedSurfaceAlpha(contentColor: Color, backgroundColor: Color? = null): Float? =
        if (backgroundColor != null && backgroundColor != Color.Black) ArtworkPanelTintOpacity
        else if (frostedSurfaceColor(contentColor) == Color.White) FrostedLightSurfaceOpacity else null
    // Black-only grain averages one fifth of these peak opacities.
    val GrainSize = 0.55.dp
    const val BackgroundGrainOpacity = 0.065f
    const val LyricsGrainOpacity = 0.05f
    const val SurfaceGrainOpacity = 0.05f
    const val VideoThumbnailRatio = 16f / 9f
    val VideoThumbnailHeight = 148.dp
    val VideoThumbnailRadius = 12.dp
    val PlayerDisplayInset = 8.dp
    val PlayerViewportFooterGap = 12.dp
    val PlayerPanelCornerRadius = 18.dp
    val PlayerTransportSpacing = 12.dp
    val PlayerTransportHeight = 48.dp
    val PlayerOverlayHeight = 80.dp
    val PlayerOverlayTopSpacing = 0.dp
    val CompactButtonMinHeight = IrideDesignTokens.FolioCompactChoiceMinHeight
    val CompactButtonShape = IrideShapes.CompactButton
    val CompactButtonHorizontalPadding = IrideDesignTokens.FolioCompactChoiceHorizontalPadding
    val PlayerActionSize = 40.dp
    val PlayerActionTouchTargetSize = 48.dp
    val PlayerActionIconSize = 20.dp
    val HorizontalPadding = IrideDesignTokens.FolioHorizontalPadding
    // Horizontal shelves in Home and Discovery share one typographic hierarchy.
    val ShelfSectionFontSize = 24.sp
    val ShelfTitleFontSize = IrideDesignTokens.FolioShelfTitleFontSize
    val ShelfLabelFontSize = 12.sp
    val ShelfItemFontSize = 14.sp
    val ShelfDetailFontSize = 12.sp
    val ShelfTopPadding = IrideDesignTokens.FolioShelfTopPadding
    val ShelfBottomPadding = IrideDesignTokens.FolioShelfBottomPadding
    val ShelfItemSpacing = IrideDesignTokens.FolioShelfItemSpacing
    val ShelfSelectorIconSize = 18.dp
    val ShelfSelectorMaxWidth = 150.dp
    val SongRowHorizontalPadding = IrideDesignTokens.SongRowHorizontalPadding
    val ListRowThumbnailPadding = IrideDesignTokens.ListThumbnailPadding
    val TrackArtworkInset = SongRowHorizontalPadding + ListRowThumbnailPadding
    val CompactTrackArtworkInset = IrideDesignTokens.CompactTrackArtworkInset
    val ReleaseSpotlightHeight = ReleaseSpotlightMetrics.Height
    val ReleaseSpotlightCoverSize = ReleaseSpotlightMetrics.CoverSize
    val ReleaseSpotlightPadding = ReleaseSpotlightMetrics.Padding
    val ReleaseSpotlightCornerRadius = ReleaseSpotlightMetrics.CornerRadius
    val ReleaseSpotlightTitleSize = ReleaseSpotlightMetrics.TitleSize
    val ReleaseSpotlightTitleLineHeight = ReleaseSpotlightMetrics.TitleLineHeight
    val ReleaseSpotlightArtistSize = ReleaseSpotlightMetrics.ArtistSize
    val ReleaseSpotlightMetadataSize = ReleaseSpotlightMetrics.MetadataSize
    val ChartRankMinimumGutter = IrideDesignTokens.ChartRankMinimumGutter
    val ChartRankGap = IrideDesignTokens.ChartRankGap
    val ChartRankFontSize = IrideDesignTokens.ChartRankFontSize
    val ChartRankLineHeight = IrideDesignTokens.ChartRankLineHeight
    val ChartRankIndicatorSize = IrideDesignTokens.ChartRankIndicatorSize
    val ChartRankNewEntryDotSize = IrideDesignTokens.ChartRankNewEntryDotSize
    val ChartRankUpColor = IrideDesignTokens.ChartRankUpColor
    val GeneratedPlaylistArtworkSize = IrideDesignTokens.GeneratedPlaylistArtworkSize
    val GeneratedPlaylistArtworkRadius = 12.dp
    const val GeneratedPlaylistArtworkSmoothing = 0.45f
    val GeneratedPlaylistArtworkShadow = IrideDesignTokens.GeneratedPlaylistArtworkShadow
    val GeneratedPlaylistTopPadding = IrideDesignTokens.GeneratedPlaylistTopPadding
    val GeneratedPlaylistBottomPadding = IrideDesignTokens.GeneratedPlaylistBottomPadding
    val GeneratedPlaylistTitleGap = IrideDesignTokens.GeneratedPlaylistTitleGap
    val GeneratedPlaylistMetadataGap = IrideDesignTokens.GeneratedPlaylistMetadataGap
    val GeneratedPlaylistMetadataFontSize = IrideDesignTokens.GeneratedPlaylistMetadataFontSize
    val CollectionTitleFontSize = IrideDesignTokens.CollectionTitleFontSize
    val CollectionTitleLetterSpacing = IrideDesignTokens.CollectionTitleLetterSpacing
    const val CollectionTitleMaxLines = IrideDesignTokens.CollectionTitleMaxLines
    val TitleTopSpacing = 8.dp
    val TitleBottomSpacing = 4.dp
    const val SatoshiTextHeightScale = IrideDesignTokens.FolioSatoshiTextHeightScale
    val TitleFontSize = IrideDesignTokens.FolioTitleFontSize
    val TitleLineHeight = IrideDesignTokens.FolioTitleLineHeight
    // Artist actions use 40 dp controls, with a 2 dp inset on each side.
    val ControlsHeight = 48.dp
    val ControlsTouchTargetSize = 40.dp
    const val ControlsScale = 0.875f
    // Shrink Material's default 24.dp menu glyph to 20.dp, matching collection stars.
    const val ControlsMenuIconScale = 20f / 24f
    val ControlSurfaceSize = 44.dp
    val NavigationSurfaceHeight = 52.dp
    val NavigationHeight = NavigationSurfaceHeight + 8.dp
    val NavigationTouchTargetSize = 56.dp
    val NavigationMaxWidth = 400.dp
    val NavigationGap = 8.dp
    val NavigationSelectionInset = 4.dp
    val NavigationSelectionCornerRadius = 14.dp
    val NavigationIconSize = 28.dp
    const val NavigationIconStroke = 1.5f
    const val NavigationSelectionDurationMillis = 520
    const val NavigationReturnDurationMillis = 360
    const val NavigationTurnDurationMillis = 680
    val NavigationMotionEasing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
    val ControlsTopSpacing = 4.dp
    val PanelBorderWidth = IrideDesignTokens.PanelBorderWidth
    val ControlsCornerRadius = IrideDesignTokens.ControlsCornerRadius
    val ControlsShape = IrideShapes.Controls
    val ControlsDividerWidth = 1.dp
    val ControlsDividerHeight = 20.dp
    val TitleAfterControls = ControlsTopSpacing + ControlsHeight + TitleTopSpacing
    val MenuWidth = 224.dp
    val MenuOffset = DpOffset(0.dp, 8.dp)
    val MenuViewportVerticalMargin = 8.dp
    val MenuVerticalPadding = 8.dp
    val MenuItemHeight = IrideDesignTokens.FolioMenuItemHeight
    val MenuContentPadding = 2.dp
    val MenuBorderWidth = PanelBorderWidth
    val MenuScrollbarTopInset = ControlsCornerRadius
    val MenuScrollbarBottomInset = 8.dp
    val MenuContentShape = FolioShape(ControlsCornerRadius - MenuBorderWidth)
    val MenuSectionHorizontalPadding = IrideDesignTokens.FolioMenuSectionHorizontalPadding
    val MenuSectionVerticalPadding = IrideDesignTokens.FolioMenuSectionVerticalPadding
    val MenuDividerThickness = IrideDesignTokens.FolioMenuDividerThickness
    // Shared scroll indicators: every Folio surface uses these dimensions and ink opacities.
    val ScrollbarWidth = IrideDesignTokens.ScrollbarWidth
    val ScrollbarTouchTargetWidth = IrideDesignTokens.ScrollbarTouchTargetWidth
    val ScrollbarEdgeInset = IrideDesignTokens.ScrollbarEdgeInset
    val ScrollbarVerticalPadding = IrideDesignTokens.ScrollbarVerticalPadding
    val ScrollbarMinimumThumbHeight = IrideDesignTokens.ScrollbarMinimumThumbHeight
    const val ScrollbarTrackOpacity = IrideDesignTokens.ScrollbarTrackOpacity
    const val ScrollbarThumbOpacity = IrideDesignTokens.ScrollbarThumbOpacity
    const val FlingVelocityScale = 0.6f
    // Button and popup presentation belongs to Folio; callers supply only content and behavior.
    val ButtonShape = ControlsShape
    val ButtonMinHeight = IrideDesignTokens.FolioChoiceMinHeight
    val ButtonHorizontalPadding = IrideDesignTokens.FolioChoiceHorizontalPadding
    val ButtonVerticalPadding = 10.dp
    val ButtonBorderWidth = PanelBorderWidth
    const val ButtonBorderOpacity = 0.22f
    const val ButtonDisabledOpacity = IrideDesignTokens.FolioChoiceDisabledOpacity
    const val ButtonPressedScale = IrideDesignTokens.FolioChoicePressedScale
    const val PrimaryActionFillOpacity = 0.12f
    val DialogShape = ControlsShape
    val DialogMaxWidth = 440.dp
    val ModalSheetShape = FolioShape(topStart = ControlsCornerRadius, topEnd = ControlsCornerRadius)
    const val ModalSurfaceTintOpacity = 0.055f
    val DialogBorderWidth = PanelBorderWidth
    val BackGestureTravel = com.metrolist.music.shared.ui.IrideDesignTokens.FolioBackGestureTravel
    val BackGestureInfluenceDistance = com.metrolist.music.shared.ui.IrideDesignTokens.FolioBackGestureInfluenceDistance
    val DialogOuterPadding = 24.dp
    val DialogContentPadding = 24.dp
    val DialogSectionSpacing = 16.dp
    val DialogActionSpacing = 8.dp
    val DialogActionsTopSpacing = 24.dp
    // Playlist drafts use a full Folio page, with an editable identity and shared song rows.
    val EditorMaxWidth = 720.dp
    val PlaylistDraftArtworkSize = 96.dp
    val PlaylistDraftArtworkShape = FolioShape(12.dp)
    val PlaylistDraftSectionGap = 20.dp
    val PlaylistDraftNameFontSize = 22.sp
    val PlaylistDraftNameLineHeight = 29.sp
    val PlaylistPickerMaxHeight = 560.dp
    // Collection transport controls share one renderer across artists, albums and playlists.
    val CollectionButtonShape = CircleShape
    val CollectionPanelVerticalPadding = IrideDesignTokens.CollectionPanelVerticalPadding
    val CollectionPanelButtonSpacing = IrideDesignTokens.CollectionPanelButtonSpacing
    val CollectionActionTouchTargetSize = 48.dp
    val CollectionActionSize = 44.dp
    val CollectionActionIconSize = 22.dp
    val CollectionPlaySize = 64.dp
    val CollectionPlayIconSize = 40.dp
    val CollectionPlayIconOffset = 1.5.dp
    const val CollectionPressedScale = 0.96f
    const val CollectionPlayPunchScale = 0.08f
    val CollectionPlayIcon = R.drawable.ic_iride_play_rounded
    val CollectionPauseIcon = R.drawable.ic_iride_pause_rounded
    const val RubberBandResistance = IrideDesignTokens.RubberBandResistance
    const val RubberBandDamping = IrideDesignTokens.RubberBandDamping
    val RubberBandStiffness = IrideDesignTokens.RubberBandStiffness
}

internal val LocalStarSoundFolioScrimColor = staticCompositionLocalOf { Color.Black }
private val LocalCompactFolioHeaderActions = staticCompositionLocalOf { false }
private val LocalFolioControlsCompacted = staticCompositionLocalOf { false }

/** Scale only header controls; page typography and popup rows keep their original density. */
@Composable
internal fun StarSoundFolioCompactControls(
    normalizeHeaderActionIcons: Boolean = false,
    content: @Composable () -> Unit,
) {
    if (LocalFolioControlsCompacted.current) {
        CompositionLocalProvider(
            LocalCompactFolioHeaderActions provides
                (LocalCompactFolioHeaderActions.current || normalizeHeaderActionIcons),
            content = content,
        )
        return
    }

    val density = LocalDensity.current
    val viewConfiguration = LocalViewConfiguration.current
    val controlsDensity = remember(density) {
        Density(density.density * StarSoundFolio.ControlsScale, density.fontScale)
    }
    val controlsViewConfiguration = remember(viewConfiguration) {
        object : ViewConfiguration by viewConfiguration {
            // Compensate for the visual density so shrinking icons does not shrink touch targets.
            override val minimumTouchTargetSize = DpSize(
                viewConfiguration.minimumTouchTargetSize.width / StarSoundFolio.ControlsScale,
                viewConfiguration.minimumTouchTargetSize.height / StarSoundFolio.ControlsScale,
            )
        }
    }
    CompositionLocalProvider(
        LocalDensity provides controlsDensity,
        LocalViewConfiguration provides controlsViewConfiguration,
        LocalCompactFolioHeaderActions provides normalizeHeaderActionIcons,
        LocalFolioControlsCompacted provides true,
        content = content,
    )
}

/** Fixed dark media/announcement surfaces keep Folio controls legible in either app theme. */
@Composable
fun StarSoundFolioDarkSurface(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            background = Color.Black,
            onBackground = Color.White,
            onSurface = Color.White,
            onSurfaceVariant = Color.White.copy(alpha = 0.7f),
        ),
        content = content,
    )
}

@Composable
internal fun StarSoundFolioControlDivider() {
    val borderColor = MaterialTheme.colorScheme.strokeCard
    Box(
        Modifier.width(StarSoundFolio.ControlsDividerWidth)
            .height(StarSoundFolio.ControlsDividerHeight)
            .background(borderColor.copy(alpha = borderColor.alpha * LocalPageControlsProgress.current))
    )
}

/** Screen-specific menu content. All presentation belongs to Folio's private renderer. */
data class StarSoundFolioMenuAction(
    val label: String,
    val icon: Int? = null,
    val onClick: () -> Unit,
    val selected: Boolean = false,
)

/** Owned by the header: callers provide actions, never a separately styled button or popup. */
@Composable
internal fun StarSoundFolioOverflowMenu(
    sections: List<List<StarSoundFolioMenuAction>>,
    icon: Int = R.drawable.more_vert,
    contentDescription: String = stringResource(R.string.more_options),
    iconTint: Color = LocalArtworkContentColor.current ?: Color.White,
) {
    if (sections.none { it.isNotEmpty() }) return
    var expanded by remember { mutableStateOf(false) }
    Box {
        StarSoundFolioCompactControls(normalizeHeaderActionIcons = true) {
            StarSoundFolioMenuButton(
                expanded = expanded,
                onClick = { expanded = !expanded },
                modifier = Modifier.size(StarSoundFolio.ControlsTouchTargetSize),
            ) {
                Icon(
                    painterResource(icon),
                    contentDescription,
                    tint = iconTint,
                )
            }
        }
        StarSoundFolioMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            sections = sections,
        )
    }
}

/** Overflow controls share the page control surface and its Folio fade, including on song rows. */
@Composable
internal fun StarSoundFolioMenuButton(
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val progress = rememberStarSoundFolioFade(if (expanded) 1f else 0f)
    val stroke = MaterialTheme.colorScheme.strokeCard
    val compactControl = LocalCompactFolioHeaderActions.current
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(StarSoundFolio.ControlSurfaceSize)
                .clip(StarSoundFolio.ControlsShape)
                .border(
                    StarSoundFolio.MenuBorderWidth,
                    stroke.copy(alpha = stroke.alpha * progress),
                    StarSoundFolio.ControlsShape,
                ),
        )
        CompositionLocalProvider(LocalRippleConfiguration provides null) {
            val source = if (LocalHomeEntrance.current != null) remember { MutableInteractionSource() } else null
            IconButton(
                onClick = onClick,
                enabled = enabled,
                interactionSource = source,
            ) {
                val icon = if (source != null) {
                    Modifier.indication(source, LocalIndication.current)
                } else Modifier
                Box(
                    icon.graphicsLayer {
                        if (compactControl) {
                            scaleX = StarSoundFolio.ControlsMenuIconScale
                            scaleY = StarSoundFolio.ControlsMenuIconScale
                        }
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    content()
                }
            }
        }
    }
}

/** Canonical header action menu, taken from Library > Albums. */
@Composable
private fun StarSoundFolioMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    sections: List<List<StarSoundFolioMenuAction>>,
) {
    StarSoundFolioChoiceMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        actions = sections.flatten(),
        sections = sections,
    )
}

@Composable
internal fun Modifier.starSoundFolioMenuSurface(
    backdrop: FrostBackdrop? = LocalScreenFrostBackdrop.current,
): Modifier {
    val menuInk = LocalArtworkContentColor.current ?: Color.White
    val artworkBackground = LocalArtworkBackgroundColor.current
    return frostedNavigationSurface(
        backdrop,
        StarSoundFolio.frostedSurfaceColor(menuInk, artworkBackground),
        StarSoundFolio.ControlsShape,
        surfaceAlpha = StarSoundFolio.frostedSurfaceAlpha(menuInk, artworkBackground)
            ?: StarSoundFolio.FrostedSurfaceOpacity,
        observeBackdrop = true,
        lowPerformanceSurface = artworkBackground ?: LocalFloatingPanelAppearance.current.backgroundColor,
    )
        .starSoundFolioPanelBorder(StarSoundFolio.ControlsShape)
        // Keep scrolling rows inside the border, including its rounded corners.
        .padding(StarSoundFolio.MenuBorderWidth)
        .clip(StarSoundFolio.MenuContentShape)
}

@Composable
internal fun rememberStarSoundFolioFade(
    target: Float,
    reducedMotion: Boolean = rememberReducedMotion(),
    durationMillis: Int = StarSoundFolio.FadeDurationMillis,
): Float {
    val value by
        animateFloatAsState(
            targetValue = target.coerceIn(0f, 1f),
            animationSpec = tween(if (reducedMotion) 0 else durationMillis),
            label = "starSoundFolioFade",
        )
    return value
}

/** Same box as Album, applied only to controls, never to the full width of the page. */
@Composable
internal fun Modifier.starSoundFolioControlSurface(
    progress: Float,
    backdrop: FrostBackdrop?,
    forceArtworkSurface: Boolean = true,
    shape: Shape = StarSoundFolio.ControlsShape,
    showBorder: Boolean = true,
    opaqueBackground: Boolean = true,
    lowPerformanceSurface: Color? = null,
    lowPerformanceSurfaceAlpha: Float = 1f,
): Modifier {
    val artworkInk = LocalArtworkContentColor.current
    val artworkBackground = LocalArtworkBackgroundColor.current
    val surfaceProgress = if (forceArtworkSurface && artworkInk != null) 1f else progress
    val controlBackdrop = backdrop ?: LocalFolioButtonBackdrop.current ?: LocalScreenFrostBackground.current
    return layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            // actions can be empty; the surface's own padding must not create a tiny ghost box.
            if (placeable.width <= 4.dp.roundToPx()) layout(0, 0) {}
            else layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
        }
        .frostedNavigationSurface(
            controlBackdrop,
            StarSoundFolio.frostedSurfaceColor(artworkInk ?: Color.White, artworkBackground),
            shape,
            surfaceProgress,
            surfaceAlpha = StarSoundFolio.frostedSurfaceAlpha(artworkInk ?: Color.White, artworkBackground),
            observeBackdrop = surfaceProgress > 0f,
            opaqueBackground = opaqueBackground,
            lowPerformanceSurface = lowPerformanceSurface ?: artworkBackground
                ?: LocalFloatingPanelAppearance.current.backgroundColor,
            lowPerformanceSurfaceAlpha = lowPerformanceSurfaceAlpha *
                (StarSoundFolio.frostedSurfaceAlpha(artworkInk ?: Color.White, artworkBackground) ?: 1f),
        )
        .then(
            if (showBorder) Modifier.starSoundFolioPanelBorder(shape, surfaceProgress)
            else Modifier,
        )
        .padding(2.dp)
}

/**
 * Only unconsumed distance reaches the outer spring. Do not make the frame scrollable with
 * the child's state: both gesture detectors would grab a new touch during the same fling.
 */
@Composable
internal fun Modifier.starSoundFolioGestures(
    state: ScrollableState,
    pull: RubberBandPull = rememberRubberBandPull(),
): Modifier = rubberBandOverscroll(Orientation.Vertical, state, pull)

/** Folio pages coast less aggressively, closer to slower page traversal on iOS. */
@Composable
internal fun rememberStarSoundFolioFlingBehavior(): FlingBehavior {
    val defaultFling = ScrollableDefaults.flingBehavior()
    return remember(defaultFling) {
        object : FlingBehavior {
            override suspend fun androidx.compose.foundation.gestures.ScrollScope.performFling(
                initialVelocity: Float,
            ): Float = with(defaultFling) {
                performFling(initialVelocity * StarSoundFolio.FlingVelocityScale)
            }
        }
    }
}

/** Use on siblings of the scrolling content, never on its parent. */
internal fun Modifier.starSoundFolioScrollReceiver(state: ScrollableState): Modifier =
    scrollable(state, Orientation.Vertical, reverseDirection = true, overscrollEffect = null)
