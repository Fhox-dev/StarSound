package com.metrolist.music.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.metrolist.music.shared.ui.resources.Res
import com.metrolist.music.shared.ui.resources.inter_variable
import org.jetbrains.compose.resources.Font as ResourceFont

@Composable
internal actual fun irideInterFontFamily(): FontFamily = FontFamily(
    ResourceFont(Res.font.inter_variable, FontWeight.Light),
    ResourceFont(Res.font.inter_variable, FontWeight.Normal),
    ResourceFont(Res.font.inter_variable, FontWeight.Medium),
    ResourceFont(Res.font.inter_variable, FontWeight.SemiBold),
    ResourceFont(Res.font.inter_variable, FontWeight.Bold),
)
