package com.zaid.nihongo;

/** Two colour sets: warm cream + deep navy, and the illustrated night twin. */
public final class Palette {

    /** True when this palette sits on the illustrated night background. */
    public final boolean scene;
    public final boolean dark;
    public final int bg, surface, surfaceAlt, ink, muted, primary, onPrimary, accent,
            red, orange, blue, green, gold, divider, chipBg, navBg, navInactive, sky, purple, pink,
            lightCard, lightInk;

    private Palette(boolean dark, boolean scene, int bg, int surface, int surfaceAlt, int ink, int muted,
                    int primary, int onPrimary, int accent, int red, int orange, int blue, int green,
                    int gold, int divider, int chipBg, int navBg, int navInactive, int sky, int purple,
                    int pink, int lightCard, int lightInk) {
        this.dark = dark;
        this.scene = scene;
        this.bg = bg; this.surface = surface; this.surfaceAlt = surfaceAlt; this.ink = ink;
        this.muted = muted; this.primary = primary; this.onPrimary = onPrimary; this.accent = accent;
        this.red = red; this.orange = orange; this.blue = blue; this.green = green; this.gold = gold;
        this.divider = divider; this.chipBg = chipBg; this.navBg = navBg; this.navInactive = navInactive;
        this.sky = sky;
        this.purple = purple;
        this.pink = pink;
        this.lightCard = lightCard;
        this.lightInk = lightInk;
    }

    public static Palette light() {
        return new Palette(false, false,
                0xFFFAF5EA, // bg
                0xFFFFFFFF, // surface
                0xFFF3EADB, // surfaceAlt
                0xFF17324D, // ink
                0xFF6E8090, // muted
                0xFF1F4E79, // primary
                0xFFFFFFFF, // onPrimary
                0xFFE8863A, // accent
                0xFFD8544A, // red
                0xFFE8863A, // orange
                0xFF3B7FC4, // blue
                0xFF4E9E63, // green
                0xFFE8B33A, // gold
                0xFFE7DCC9, // divider
                0xFFF7E7D2, // chipBg
                0xFFFFFFFF, // navBg
                0xFF9AA9B6, // navInactive
                0xFFFDF6EC,
                0xFF5B3E96, // purple
                0xFFF7DCE6, // pink
                0xFFF3EADB, // lightCard
                0xFF17324D); // lightInk
    }

    /** The illustrated night design: translucent cards over the artwork. */
    public static Palette night() {
        return new Palette(true, true,
                0xFF0B1030,
                0x2BFFFFFF,
                0x1AFFFFFF,
                0xFFFFFFFF,
                0xC2CBD6EC,
                0xFF3D6BF5,
                0xFFFFFFFF,
                0xFFF5C453,
                0xFFE0504A,
                0xFFF0871F,
                0xFF2E7BE0,
                0xFF25B36B,
                0xFFF5C453,
                0x33FFFFFF,
                0x1FFFFFFF,
                0xE60A1030,
                0x99FFFFFF,
                0xFF0B1030,
                0xFF5B4B9E,
                0xFFF2A6C0,
                0xFFEDE9F9,
                0xFF1A1B3A);
    }
}
