/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.models.ReverieMonth
import com.metrolist.music.models.reverieEdition
import com.metrolist.music.models.reverieMonthPalette
import com.metrolist.music.ui.component.drawSharedReveriePrintFigure
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.IrideFontFamilies
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.textSecondary

private val ReverieInk = Color(0xFF24242A)

@Composable
fun SharedReverieHomeCard(
    month: ReverieMonth,
    editionLabel: String,
    title: String,
    monthLabel: String,
    actionLabel: String,
    onClick: () -> Unit,
    surfaceDecoration: Modifier = Modifier,
    playIcon: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val edition = reverieEdition(month.year, month.month)
    val palette = reverieMonthPalette(month.year, month.month)
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = FolioShape(6.dp),
        color = Color(palette.background),
        contentColor = ReverieInk,
    ) {
        Column(Modifier.then(surfaceDecoration)) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp)) {
                Text(editionLabel, fontFamily = IBMPlexMonoFontFamily, fontSize = 10.sp, letterSpacing = 1.sp)
                Text(
                    title,
                    fontFamily = IrideFontFamilies.Anton,
                    fontSize = 44.sp,
                    lineHeight = 52.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Canvas(Modifier.fillMaxWidth().height(152.dp).clipToBounds()) {
                drawSharedReveriePrintFigure(edition.primary, edition.figureVariant)
            }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text(monthLabel, fontFamily = IBMPlexMonoFontFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(actionLabel, fontFamily = IBMPlexMonoFontFamily, fontSize = 11.sp)
                    Box(
                        Modifier.size(36.dp).background(Color(palette.accent), androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        playIcon(Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SharedReverieAvailabilityCard(
    modifier: Modifier = Modifier,
    surfaceDecoration: Modifier = Modifier,
    title: String,
    description: String,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = FolioShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier.then(surfaceDecoration).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, fontFamily = IrideFontFamilies.Anton, fontSize = 26.sp)
            Text(
                description,
                fontFamily = IBMPlexMonoFontFamily,
                fontSize = 12.sp,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.textSecondary,
            )
        }
    }
}
