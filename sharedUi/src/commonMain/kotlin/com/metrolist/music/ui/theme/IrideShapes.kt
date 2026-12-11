package com.metrolist.music.ui.theme

import androidx.compose.material3.Shapes
import com.metrolist.music.shared.ui.IrideDesignTokens

object IrideShapes {
    val Controls = FolioShape(IrideDesignTokens.ControlsCornerRadius)
    val CompactButton = FolioShape(IrideDesignTokens.FolioCompactChoiceCornerRadius)
    val Folio = Shapes(
        extraSmall = FolioShape(IrideDesignTokens.FolioExtraSmallCorner),
        small = FolioShape(IrideDesignTokens.FolioSmallCorner),
        medium = FolioShape(IrideDesignTokens.FolioMediumCorner),
        large = FolioShape(IrideDesignTokens.FolioLargeCorner),
        extraLarge = FolioShape(IrideDesignTokens.FolioExtraLargeCorner),
    )
}
