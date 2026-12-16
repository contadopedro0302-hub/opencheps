package com.opencheps.vision;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

public class SquareSamplerTest {

    @Test public void shapeFeatureIsStableUnderBoardBrightnessAndContrastChanges() {
        float[] original = {0.1f, 0.2f, 0.4f, 0.8f, 0.5f};
        float[] brighter = new float[original.length];
        for (int i = 0; i < original.length; i++) {
            brighter[i] = original[i] * 0.7f + 0.2f;
        }

        float distance = SquareSampler.lumDistance(
                SquareSampler.normalizeShape(original),
                SquareSampler.normalizeShape(brighter));

        assertTrue("contrast-normalized descriptors should ignore uniform brightness scaling",
                distance < 0.0001f);
    }
}
