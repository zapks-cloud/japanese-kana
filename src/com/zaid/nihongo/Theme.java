package com.zaid.nihongo;

import android.content.Context;

public final class Theme {

    private static boolean dark = false;
    private static boolean ready = false;

    public static void init(Context c) {
        if (ready) return;
        dark = Store.get(c).darkMode(c);
        Lang.init(c);
        ready = true;
    }

    public static Palette p() { return dark ? Palette.night() : Palette.light(); }

    public static boolean isDark() { return dark; }

    public static void set(Context c, boolean value) {
        dark = value;
        ready = true;
        Store.get(c).setDarkMode(value);
    }

    public static void refresh(Context c) {
        dark = Store.get(c).darkMode(c);
        Lang.init(c);
        ready = true;
    }
}
