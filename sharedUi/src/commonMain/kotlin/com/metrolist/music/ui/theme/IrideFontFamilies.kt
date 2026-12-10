package com.metrolist.music.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.metrolist.music.shared.ui.resources.Res
import com.metrolist.music.shared.ui.resources.anton
import com.metrolist.music.shared.ui.resources.bbh_bartle_regular
import com.metrolist.music.shared.ui.resources.dm_sans_variable
import com.metrolist.music.shared.ui.resources.satoshi_variable
import org.jetbrains.compose.resources.Font

/** Font assets and weight mapping shared by Android, iOS/iPadOS, and desktop UI. */
object IrideFontFamilies {
    val DmSans: FontFamily
        @Composable get() {
            val regular = Font(Res.font.dm_sans_variable)
            return remember(regular) { FontFamily(regular) }
        }

    val Inter: FontFamily
        @Composable get() = irideInterFontFamily()

    val Satoshi: FontFamily
        @Composable get() {
            val light = Font(Res.font.satoshi_variable, FontWeight.Light)
            val regular = Font(Res.font.satoshi_variable, FontWeight.Normal)
            val medium = Font(Res.font.satoshi_variable, FontWeight.Medium)
            val semiBold = Font(Res.font.satoshi_variable, FontWeight.SemiBold)
            val bold = Font(Res.font.satoshi_variable, FontWeight.Bold)
            val black = Font(Res.font.satoshi_variable, FontWeight.Black)
            return remember(light, regular, medium, semiBold, bold, black) {
                FontFamily(light, regular, medium, semiBold, bold, black)
            }
        }

    val BbhBartle: FontFamily
        @Composable get() {
            val regular = Font(Res.font.bbh_bartle_regular, FontWeight.Normal)
            return remember(regular) { FontFamily(regular) }
        }

    val Anton: FontFamily
        @Composable get() {
            val regular = Font(Res.font.anton, FontWeight.Normal)
            return remember(regular) { FontFamily(regular) }
        }
}

@Composable
internal expect fun irideInterFontFamily(): FontFamily
