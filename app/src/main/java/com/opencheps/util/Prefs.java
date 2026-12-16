package com.opencheps.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.opencheps.vision.ManualBoardRegion;

public class Prefs {

    private static final String FILE = "opencheps";
    public  static final String KEY_USER_SIDE = "user_side";
    public  static final String KEY_THINK_MS  = "think_ms";
    public  static final String KEY_MULTIPV   = "multipv";
    public  static final String KEY_BOARD_MODE = "board_mode";
    public  static final String KEY_BOARD_X = "board_region_x";
    public  static final String KEY_BOARD_Y = "board_region_y";
    public  static final String KEY_BOARD_WIDTH = "board_region_width";
    public  static final String KEY_BOARD_HEIGHT = "board_region_height";

    public static final String BOARD_MODE_AUTO = "auto";
    public static final String BOARD_MODE_MANUAL = "manual";

    public static SharedPreferences get(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String userSide(Context c) {
        return get(c).getString(KEY_USER_SIDE, "w");
    }

    public static void setUserSide(Context c, String side) {
        get(c).edit().putString(KEY_USER_SIDE, side).apply();
    }

    public static int thinkMs(Context c) { return get(c).getInt(KEY_THINK_MS, 1500); }
    public static int multiPv(Context c) { return get(c).getInt(KEY_MULTIPV, 3); }

    public static String boardMode(Context c) {
        return get(c).getString(KEY_BOARD_MODE, BOARD_MODE_AUTO);
    }

    public static void setBoardMode(Context c, String mode) {
        if (!BOARD_MODE_AUTO.equals(mode) && !BOARD_MODE_MANUAL.equals(mode)) {
            throw new IllegalArgumentException("Unknown board detection mode: " + mode);
        }
        get(c).edit().putString(KEY_BOARD_MODE, mode).apply();
    }

    public static boolean hasManualBoardRegion(Context c) {
        return manualBoardWidth(c) > 0f && manualBoardHeight(c) > 0f;
    }

    public static void setManualBoardRegion(Context c, float left, float top,
                                            float width, float height) {
        ManualBoardRegion region = ManualBoardRegion.fromNormalized(left, top, width, height);
        if (region == null) throw new IllegalArgumentException("Invalid normalized board region");
        get(c).edit()
                .putFloat(KEY_BOARD_X, region.left)
                .putFloat(KEY_BOARD_Y, region.top)
                .putFloat(KEY_BOARD_WIDTH, region.width)
                .putFloat(KEY_BOARD_HEIGHT, region.height)
                .apply();
    }

    public static float manualBoardX(Context c) { return get(c).getFloat(KEY_BOARD_X, 0f); }
    public static float manualBoardY(Context c) { return get(c).getFloat(KEY_BOARD_Y, 0f); }
    public static float manualBoardWidth(Context c) { return get(c).getFloat(KEY_BOARD_WIDTH, 0f); }
    public static float manualBoardHeight(Context c) { return get(c).getFloat(KEY_BOARD_HEIGHT, 0f); }

    public static ManualBoardRegion manualBoardRegion(Context c) {
        return ManualBoardRegion.fromNormalized(manualBoardX(c), manualBoardY(c),
                manualBoardWidth(c), manualBoardHeight(c));
    }
}
