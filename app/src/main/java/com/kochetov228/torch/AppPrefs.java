package com.kochetov228.torch;

import android.content.Context;
import android.content.SharedPreferences;

/** Небольшое хранилище настроек: последний режим, частота, состояние фонаря. */
public final class AppPrefs {

    private static final String PREFS = "torch_prefs";
    private static final String KEY_MODE = "mode";
    private static final String KEY_STROBE_HZ = "strobe_hz";
    private static final String KEY_TORCH_ON = "torch_on";
    private static final String KEY_LAMP_BRIGHTNESS = "lamp_brightness";

    private AppPrefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int getMode(Context context) {
        return prefs(context).getInt(KEY_MODE, 0);
    }

    public static void setMode(Context context, int mode) {
        prefs(context).edit().putInt(KEY_MODE, mode).apply();
    }

    public static int getStrobeHz(Context context) {
        return prefs(context).getInt(KEY_STROBE_HZ, 8);
    }

    public static void setStrobeHz(Context context, int hz) {
        prefs(context).edit().putInt(KEY_STROBE_HZ, hz).apply();
    }

    public static boolean isTorchOn(Context context) {
        return prefs(context).getBoolean(KEY_TORCH_ON, false);
    }

    public static void setTorchOn(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_TORCH_ON, on).apply();
    }

    public static int getLampBrightness(Context context) {
        return prefs(context).getInt(KEY_LAMP_BRIGHTNESS, 100);
    }

    public static void setLampBrightness(Context context, int percent) {
        prefs(context).edit().putInt(KEY_LAMP_BRIGHTNESS, percent).apply();
    }
}
