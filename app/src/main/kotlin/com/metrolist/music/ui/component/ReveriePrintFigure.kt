package com.metrolist.music.ui.component

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.metrolist.music.ui.component.drawSharedReveriePrintFigure

/** Large, cropped rosette, with the original number of nested hairline contours. */
internal fun DrawScope.drawReveriePrintFigure(primary: Int, variant: Int) {
    drawSharedReveriePrintFigure(primary, variant)
}
