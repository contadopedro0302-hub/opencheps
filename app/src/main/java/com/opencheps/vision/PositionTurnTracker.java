package com.opencheps.vision;

import com.opencheps.util.Side;

public final class PositionTurnTracker {

    private Side sideToMove;
    private boolean positionReliable;

    public void initialize(Side sideToMove) {
        this.sideToMove = sideToMove;
        this.positionReliable = sideToMove != null;
    }

    public void markUnclear() {
        positionReliable = false;
    }

    public void confirmUnchangedPosition() {
        positionReliable = sideToMove != null;
    }

    public void confirmMoveBy(Side mover) {
        if (mover == null) {
            markUnclear();
            return;
        }
        sideToMove = mover == Side.WHITE ? Side.BLACK : Side.WHITE;
        positionReliable = true;
    }

    public void forceResync() {
        sideToMove = null;
        positionReliable = true;
    }

    public Side sideToMove() {
        return sideToMove;
    }

    public boolean canRecommendFor(Side userSide) {
        return positionReliable && sideToMove != null && sideToMove == userSide;
    }
}
