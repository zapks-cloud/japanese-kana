package com.zaid.nihongo;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class Ui {

    public static Typeface serif;
    public static Typeface sansBold;

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable rr(Context c, int fill, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static GradientDrawable rrStroke(Context c, int fill, float radiusDp, int stroke, float sw) {
        GradientDrawable g = rr(c, fill, radiusDp);
        g.setStroke(dp(c, sw), stroke);
        return g;
    }

    public static GradientDrawable circle(Context c, int fill) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(fill);
        return g;
    }

    public static RippleDrawable ripple(Context c, GradientDrawable bg, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), bg, null);
    }

    public static int alpha(int color, float a) {
        int al = (int) (255 * Math.max(0f, Math.min(1f, a)));
        return (color & 0x00FFFFFF) | (al << 24);
    }

    public static int blend(int base, int over, float amount) {
        int r = (int) (((over >> 16) & 0xFF) * amount + ((base >> 16) & 0xFF) * (1 - amount));
        int g = (int) (((over >> 8) & 0xFF) * amount + ((base >> 8) & 0xFF) * (1 - amount));
        int b = (int) ((over & 0xFF) * amount + (base & 0xFF) * (1 - amount));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public static TextView tv(Context c, String s, float sp, int col, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(col);
        t.setIncludeFontPadding(false);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    public static TextView jp(Context c, String s, float sp, int col) {
        TextView t = tv(c, s, sp, col, false);
        if (serif == null) serif = Typeface.create("serif", Typeface.NORMAL);
        t.setTypeface(serif);
        return t;
    }

    public static TextView button(Context c, Palette p, String label, int bg, int fg, float sp) {
        TextView t = tv(c, label, sp, fg, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        t.setBackground(ripple(c, rr(c, bg, 16), alpha(fg, 0.12f)));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    public static LinearLayout card(Context c, Palette p, float radiusDp, boolean shadow) {
        LinearLayout l = column(c);
        l.setBackground(rr(c, p.surface, radiusDp));
        if (shadow) l.setElevation(dp(c, 2));
        int pad = dp(c, 16);
        l.setPadding(pad, pad, pad, pad);
        return l;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static View gap(Context c, int h) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, h)));
        return v;
    }

    public static View spacer(Context c) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        return v;
    }

    public static LinearLayout.LayoutParams lpW(float weight) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.weight = weight;
        return lp;
    }

    public static ImageView icon(Context c, int res, int sizeDp, int color) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        iv.setColorFilter(color);
        int s = dp(c, sizeDp);
        iv.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        return iv;
    }

    public static FrameLayout iconButton(Context c, Palette p, int res, int sizeDp, int tint, int bg) {
        FrameLayout f = new FrameLayout(c);
        int box = dp(c, sizeDp + 18);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(box, box);
        f.setLayoutParams(lp);
        f.setBackground(ripple(c, circle(c, bg), alpha(tint, 0.15f)));
        f.setClickable(true);
        f.setFocusable(true);
        ImageView iv = icon(c, res, sizeDp, tint);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp), Gravity.CENTER);
        iv.setLayoutParams(ilp);
        f.addView(iv);
        return f;
    }

    public static TextView pill(Context c, Palette p, String label, int bg, int fg, float sp) {
        TextView t = tv(c, label, sp, fg, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        t.setBackground(rr(c, bg, 14));
        return t;
    }

    public static LinearLayout toggle(final Context c, final Palette p, boolean on, final ToggleListener l) {
        final LinearLayout track = new LinearLayout(c);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setGravity(on ? Gravity.RIGHT : Gravity.LEFT);
        int w = dp(c, 48), h = dp(c, 28);
        track.setLayoutParams(new LinearLayout.LayoutParams(w, h));
        track.setBackground(rr(c, on ? p.primary : p.divider, 14));
        track.setPadding(dp(c, 3), dp(c, 3), dp(c, 3), dp(c, 3));
        final View knob = new View(c);
        knob.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)));
        knob.setBackground(circle(c, 0xFFFFFFFF));
        knob.setElevation(dp(c, 1));
        track.addView(knob);
        track.setClickable(true);
        track.setFocusable(true);
        track.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean now = l.onToggle();
                track.setGravity(now ? Gravity.RIGHT : Gravity.LEFT);
                track.setBackground(rr(c, now ? p.primary : p.divider, 14));
                track.invalidate();
            }
        });
        return track;
    }

    public interface ToggleListener {
        boolean onToggle();
    }
}
