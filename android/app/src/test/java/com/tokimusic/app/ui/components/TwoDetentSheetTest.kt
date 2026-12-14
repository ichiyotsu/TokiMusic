package com.tokimusic.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class TwoDetentSheetTest {
    @Test fun slowDragSettlesAtTheNearestDetent() {
        assertEquals(0f, sheetSettleOffset(0.08f, 0f), 0.0001f)
        assertEquals(PartialSheetOffset, sheetSettleOffset(0.52f, 0f), 0.0001f)
        assertEquals(1f, sheetSettleOffset(0.8f, 0f), 0.0001f)
    }

    @Test fun fastFlingOpensOrDismissesOneLevelAtATime() {
        assertEquals(0f, sheetSettleOffset(0.5f, -1000f), 0.0001f)
        assertEquals(PartialSheetOffset, sheetSettleOffset(0.04f, 1000f), 0.0001f)
        assertEquals(1f, sheetSettleOffset(PartialSheetOffset, 1000f), 0.0001f)
    }
}
