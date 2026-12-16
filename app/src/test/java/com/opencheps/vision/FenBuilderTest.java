package com.opencheps.vision;

import com.opencheps.util.Side;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class FenBuilderTest {

    private static final char[][] START = {
            {'r','n','b','q','k','b','n','r'},
            {'p','p','p','p','p','p','p','p'},
            {'.','.','.','.','.','.','.','.'},
            {'.','.','.','.','.','.','.','.'},
            {'.','.','.','.','.','.','.','.'},
            {'.','.','.','.','.','.','.','.'},
            {'P','P','P','P','P','P','P','P'},
            {'R','N','B','Q','K','B','N','R'}
    };

    @Test public void buildsStartingPositionForWhiteAndBlackToMove() {
        assertEquals("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w - - 0 1",
                FenBuilder.build(START, Side.WHITE, Side.WHITE));
        assertEquals("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR b - - 0 1",
                FenBuilder.build(START, Side.WHITE, Side.BLACK));
    }

    @Test public void rejectsMissingKingsAndPawnOnBackRank() {
        char[][] noKing = copy(START);
        noKing[7][4] = '.';
        assertFalse(FenBuilder.validate(noKing).ok);

        char[][] backRankPawn = copy(START);
        backRankPawn[7][0] = 'P';
        assertFalse(FenBuilder.validate(backRankPawn).ok);
        assertNull(FenBuilder.build(backRankPawn, Side.WHITE, Side.WHITE));
    }

    @Test public void acceptsTheStandardStartingPosition() {
        assertTrue(FenBuilder.validate(START).ok);
    }

    @Test public void rejectsUnknownPiecesAndMalformedRanks() {
        char[][] unknownPiece = copy(START);
        unknownPiece[3][3] = 'x';
        assertFalse(FenBuilder.validate(unknownPiece).ok);
        assertNull(FenBuilder.build(unknownPiece, Side.BLACK, Side.WHITE));

        char[][] malformedRank = copy(START);
        malformedRank[2] = new char[7];
        assertFalse(FenBuilder.validate(malformedRank).ok);
        assertNull(FenBuilder.build(malformedRank, Side.BLACK, Side.WHITE));
    }

    private static char[][] copy(char[][] grid) {
        char[][] result = new char[8][];
        for (int i = 0; i < 8; i++) result[i] = grid[i].clone();
        return result;
    }
}
