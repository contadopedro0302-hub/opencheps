package com.opencheps.vision;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ManualBoardRegionTest {

    @Test public void fitsDraggedRectangleToCenteredSquareAndNormalizesIt() {
        ManualBoardRegion region = ManualBoardRegion.fromScreenDrag(
                100, 400, 900, 1200, 1080, 2400);

        assertEquals(100f / 1080f, region.left, 0.0001f);
        assertEquals(400f / 2400f, region.top, 0.0001f);
        assertEquals(800f / 1080f, region.width, 0.0001f);
        assertEquals(800f / 2400f, region.height, 0.0001f);
    }

    @Test public void mapsSavedSelectionToScaledCaptureImage() {
        ManualBoardRegion region = ManualBoardRegion.fromNormalized(
                100f / 1080f, 400f / 2400f, 800f / 1080f, 800f / 2400f);

        ManualBoardRegion.PixelRegion pixels = region.inImage(360, 800);

        assertEquals(33, pixels.left);
        assertEquals(133, pixels.top);
        assertEquals(267, pixels.side);
    }

    @Test public void rejectsTooSmallAndOutOfBoundsSelection() {
        assertNull(ManualBoardRegion.fromScreenDrag(10, 10, 90, 90, 1000, 2000));
        assertNull(ManualBoardRegion.fromScreenDrag(900, 100, 1100, 300, 1000, 2000));
        assertNull(ManualBoardRegion.fromNormalized(Float.NaN, 0f, 0.5f, 0.5f));
    }

    @Test public void rejectsSelectionThatDoesNotFitTargetImage() {
        ManualBoardRegion region = ManualBoardRegion.fromNormalized(0.8f, 0.8f, 0.3f, 0.3f);

        assertNull(region);
    }
}
