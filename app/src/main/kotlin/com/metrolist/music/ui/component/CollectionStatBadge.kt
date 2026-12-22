package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal fun Modifier.collectionStatBadge() =
    background(Color.White.copy(alpha = 0.09f), RoundedCornerShape(8.dp))
        .padding(horizontal = 6.dp, vertical = 2.dp)
