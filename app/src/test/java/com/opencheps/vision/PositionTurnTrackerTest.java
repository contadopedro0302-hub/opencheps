package com.opencheps.vision;

import com.opencheps.util.Side;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PositionTurnTrackerTest {

    @Test public void initialPositionUsesVerifiedStartingTurn() {
        PositionTurnTracker tracker = new PositionTurnTracker();
        tracker.initialize(Side.WHITE);

        assertTrue(tracker.canRecommendFor(Side.WHITE));
        assertFalse(tracker.canRecommendFor(Side.BLACK));
    }

    @Test public void unclearPositionHidesRecommendationsUntilConfirmedAgain() {
        PositionTurnTracker tracker = new PositionTurnTracker();
        tracker.initialize(Side.WHITE);
        tracker.markUnclear();

        assertFalse(tracker.canRecommendFor(Side.WHITE));
        tracker.confirmUnchangedPosition();
        assertTrue(tracker.canRecommendFor(Side.WHITE));
    }

    @Test public void forcedResyncDoesNotAssumeUsersTurn() {
        PositionTurnTracker tracker = new PositionTurnTracker();
        tracker.initialize(Side.WHITE);
        tracker.forceResync();

        assertNull(tracker.sideToMove());
        assertFalse(tracker.canRecommendFor(Side.WHITE));
        assertFalse(tracker.canRecommendFor(Side.BLACK));
    }

    @Test public void observedMoveEstablishesNextTurnAfterUnknownTurn() {
        PositionTurnTracker tracker = new PositionTurnTracker();
        tracker.forceResync();
        tracker.confirmMoveBy(Side.WHITE);

        assertEquals(Side.BLACK, tracker.sideToMove());
        assertTrue(tracker.canRecommendFor(Side.BLACK));
        assertFalse(tracker.canRecommendFor(Side.WHITE));
    }
}
