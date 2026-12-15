package dev.hanenashi.opule.nativeapp

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CropGeometryTest {
    @Test
    fun edgeHitTargetsExtendPastTheImageAndUseTheNearestHandle() {
        val frame = Rect(50f, 100f, 250f, 280f)
        assertEquals(CropHandle.TOP_LEFT, cropHandleAt(frame, Offset(35f, 100f), 24f))
        assertEquals(CropHandle.TOP, cropHandleAt(frame, Offset(150f, 82f), 24f))
        assertEquals(CropHandle.MOVE, cropHandleAt(frame, Offset(124f, 199f), 24f))
        assertNull(cropHandleAt(frame, Offset(150f, 73f), 24f))
        val narrow = Rect(50f, 100f, 72f, 280f)
        assertEquals(CropHandle.TOP_RIGHT, cropHandleAt(narrow, Offset(70f, 101f), 24f))
    }

    @Test
    fun edgeAndMoveClampWithoutChangingOtherEdges() {
        val crop = CropFrame(0.25f, 0.25f, 0.75f, 0.75f)
        assertEquals(CropFrame(0.25f, 0f, 0.75f, 0.75f), moveCrop(crop, CropHandle.TOP, 0.5f, -0.4f))
        assertEquals(CropFrame(0.5f, 0f, 1f, 0.5f), moveCrop(crop, CropHandle.MOVE, 0.5f, -0.4f))
        val singlePixel = CropFrame(0.49f, 0.49f, 0.51f, 0.51f).pixelBounds(1, 1)
        assertEquals(1 to 1, singlePixel.width() to singlePixel.height())
    }
}
