package com.opencheps.vision;

public final class ManualBoardRegion {

    public final float left;
    public final float top;
    public final float width;
    public final float height;

    private ManualBoardRegion(float left, float top, float width, float height) {
        this.left = left;
        this.top = top;
        this.width = width;
        this.height = height;
    }

    public static ManualBoardRegion fromNormalized(float left, float top,
                                                   float width, float height) {
        if (!Float.isFinite(left) || !Float.isFinite(top)
                || !Float.isFinite(width) || !Float.isFinite(height)
                || left < 0f || top < 0f || width <= 0f || height <= 0f
                || left + width > 1f || top + height > 1f) return null;
        return new ManualBoardRegion(left, top, width, height);
    }

    public static ManualBoardRegion fromScreenDrag(int left, int top, int right, int bottom,
                                                   int screenWidth, int screenHeight) {
        if (screenWidth <= 0 || screenHeight <= 0 || left < 0 || top < 0
                || right > screenWidth || bottom > screenHeight
                || right <= left || bottom <= top) return null;
        int side = Math.min(right - left, bottom - top);
        if (side < 96) return null;
        int squareLeft = left + (right - left - side) / 2;
        int squareTop = top + (bottom - top - side) / 2;
        return fromNormalized(
                squareLeft / (float) screenWidth,
                squareTop / (float) screenHeight,
                side / (float) screenWidth,
                side / (float) screenHeight);
    }

    public PixelRegion inImage(int imageWidth, int imageHeight) {
        if (imageWidth <= 0 || imageHeight <= 0) return null;
        int x = Math.round(left * imageWidth);
        int y = Math.round(top * imageHeight);
        int side = Math.round(Math.min(width * imageWidth, height * imageHeight));
        if (side < 64 || x + side > imageWidth || y + side > imageHeight) return null;
        return new PixelRegion(x, y, side);
    }

    public static final class PixelRegion {
        public final int left;
        public final int top;
        public final int side;

        private PixelRegion(int left, int top, int side) {
            this.left = left;
            this.top = top;
            this.side = side;
        }
    }
}
