package com.opencheps.vision;

import com.opencheps.util.Side;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class MoveAnalyzerTest {

    @Test public void identifiesQuietMoveAndMover() {
        char[][] before = emptyBoard();
        before[7][4] = 'K';
        before[0][4] = 'k';
        before[6][4] = 'P';
        char[][] after = copy(before);
        after[6][4] = '.';
        after[4][4] = 'P';

        MoveAnalyzer.Result result = MoveAnalyzer.analyze(before, after);
        assertEquals(MoveAnalyzer.Kind.QUIET, result.kind);
        assertEquals(Side.WHITE, result.mover);
    }

    @Test public void leavesAmbiguousMultiSquareChangeUnknown() {
        char[][] before = emptyBoard();
        before[7][4] = 'K';
        before[0][4] = 'k';
        char[][] after = copy(before);
        after[7][4] = '.';
        after[6][4] = 'K';
        after[0][4] = '.';
        after[1][4] = 'k';

        MoveAnalyzer.Result result = MoveAnalyzer.analyze(before, after);
        assertEquals(MoveAnalyzer.Kind.UNKNOWN, result.kind);
        assertNull(result.mover);
    }

    private static char[][] emptyBoard() {
        char[][] grid = new char[8][8];
        for (int r = 0; r < 8; r++) {
            for (int f = 0; f < 8; f++) grid[r][f] = '.';
        }
        return grid;
    }

    private static char[][] copy(char[][] grid) {
        char[][] result = new char[8][];
        for (int i = 0; i < 8; i++) result[i] = grid[i].clone();
        return result;
    }
}
