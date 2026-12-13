package com.metrolist.music.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.metrolist.music.shared.ui.IrideDesignTokens

/** Common arrangement for collection actions; platform adapters supply their button behavior. */
@Composable
fun SharedFolioCollectionControlPanel(
    leadingAction: @Composable () -> Unit,
    playAction: @Composable () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier.padding(vertical = IrideDesignTokens.CollectionPanelVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(IrideDesignTokens.CollectionPanelButtonSpacing),
        ) {
            leadingAction()
            playAction()
            trailingAction?.invoke()
        }
    }
}
