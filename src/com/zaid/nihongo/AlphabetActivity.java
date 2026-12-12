package com.zaid.nihongo;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AlphabetActivity extends BaseActivity {

    private String script = "hiragana";
    private String kind = "base";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        render();
    }

    private void render() {
        root.removeAllViews();
        setScene(R.drawable.bg_night_alphabet, R.drawable.bg_light_alphabet);
        topBar(Lang.s("الأبجدية"), 0, R.drawable.ic_write, new View.OnClickListener() {
            public void onClick(View v) { open(WritingActivity.class); }
        });
        LinearLayout body = scrollBody();
        Store s = Store.get(this);

        LinearLayout seg = Ui.row(this);
        seg.addView(segButton(Lang.s("هيراغانا"), "hiragana".equals(script), new View.OnClickListener() {
            public void onClick(View v) { script = "hiragana"; render(); }
        }), half(true));
        seg.addView(segButton(Lang.s("كاتاكانا"), "katakana".equals(script), new View.OnClickListener() {
            public void onClick(View v) { script = "katakana"; render(); }
        }), half(false));
        body.addView(seg);
        body.addView(Ui.gap(this, 12));

        LinearLayout chips = Ui.row(this);
        chips.addView(chip(Lang.s("الأساسية"), "base".equals(kind), "base"));
        chips.addView(chip(Lang.s("المدغمة"), "dakuten".equals(kind), "dakuten"));
        chips.addView(chip(Lang.s("المركبة"), "yoon".equals(kind), "yoon"));
        chips.addView(chip(Lang.s("الكل"), "all".equals(kind), "all"));
        body.addView(chips);
        body.addView(Ui.gap(this, 14));

        int learned = s.countKana(script, kind, 1);
        int total = s.countKana(script, kind, 0);
        LinearLayout countRow = Ui.row(this);
        countRow.addView(Ui.tv(this, Lang.s("محفوظ ") + learned + Lang.s(" من ") + total, 12, P.muted, false));
        countRow.addView(Ui.spacer(this));
        countRow.addView(Ui.tv(this, Lang.s("اضغط الحرف لتفاصيله"), 11, P.muted, false));
        body.addView(countRow);
        body.addView(Ui.gap(this, 10));

        List<Kana> list = Data.of(script, kind);
        Map<String, List<Kana>> rows = new LinkedHashMap<String, List<Kana>>();
        for (Kana k : list) {
            List<Kana> bucket = rows.get(k.row);
            if (bucket == null) {
                bucket = new ArrayList<Kana>();
                rows.put(k.row, bucket);
            }
            bucket.add(k);
        }

        int screen = getResources().getDisplayMetrics().widthPixels;
        int cell = (screen - Ui.dp(this, 32)) / 5;

        for (Map.Entry<String, List<Kana>> e : rows.entrySet()) {
            List<Kana> items = e.getValue();
            body.addView(Ui.tv(this, items.get(0).rowAr, 11, P.muted, false));
            body.addView(Ui.gap(this, 6));
            LinearLayout grid = Ui.row(this);
            for (Kana k : items) grid.addView(cellView(k, cell, s));
            body.addView(grid);
            body.addView(Ui.gap(this, 12));
        }

        bottomNav(1);
    }

    private LinearLayout.LayoutParams half(boolean first) {
        LinearLayout.LayoutParams lp = Ui.lpW(1f);
        if (first) lp.setMarginEnd(Ui.dp(this, 5));
        else lp.setMarginStart(Ui.dp(this, 5));
        return lp;
    }

    private TextView segButton(String label, boolean active, View.OnClickListener l) {
        int bg = P.scene ? (active ? 0xFF17255E : 0x26FFFFFF) : (active ? P.primary : P.surfaceAlt);
        TextView t = Ui.tv(this, label, 14, active ? 0xFFFFFFFF : (P.scene ? 0xE6FFFFFF : P.ink), true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12));
        t.setBackground(Ui.ripple(this, Ui.rr(this, bg, 14), Ui.alpha(0xFFFFFFFF, 0.10f)));
        t.setOnClickListener(l);
        return t;
    }

    private TextView chip(String label, boolean active, final String value) {
        int fg = P.scene ? (active ? 0xFFFFFFFF : 0xCCD6DCEF) : (active ? P.primary : P.muted);
        TextView t = Ui.tv(this, label, 12, fg, active);
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
        if (P.scene) {
            t.setBackground(Ui.ripple(this, Ui.rr(this, active ? 0xFF17255E : 0x1FFFFFFF, 20),
                    Ui.alpha(0xFFFFFFFF, 0.10f)));
        } else {
            t.setBackground(Ui.ripple(this, active
                    ? Ui.rrStroke(this, Ui.blend(P.bg, P.primary, 0.14f), 20, P.primary, 1)
                    : Ui.rrStroke(this, P.surface, 20, P.divider, 1), Ui.alpha(P.ink, 0.08f)));
        }
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { kind = value; render(); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Ui.dp(this, 8));
        t.setLayoutParams(lp);
        return t;
    }

    private View cellView(final Kana k, int width, Store s) {
        boolean learned = s.learned(k.id);
        boolean started = s.started(k.id);

        FrameLayout holder = new FrameLayout(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(width - Ui.dp(this, 6), Ui.dp(this, 66));
        lp.setMarginEnd(Ui.dp(this, 6));
        holder.setLayoutParams(lp);

        LinearLayout cell = Ui.column(this);
        cell.setGravity(Gravity.CENTER);
        int bg;
        if (P.scene) bg = learned ? 0xFFE1F5E8 : P.lightCard;
        else bg = learned ? Ui.blend(P.surface, P.primary, 0.14f) : P.surface;
        cell.setBackground(Ui.ripple(this, Ui.rrStroke(this, bg, 14,
                P.scene ? 0x00000000 : (learned ? P.primary : P.divider), 1), Ui.alpha(0xFF000000, 0.08f)));
        cell.setClickable(true);
        cell.setFocusable(true);
        cell.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { open(KanaDetailActivity.class, "kana", k.id); }
        });

        int chColor = P.scene ? (learned ? 0xFF1E8E5A : P.lightInk) : (learned ? P.primary : P.ink);
        TextView ch = Ui.jp(this, k.ch, k.ch.length() > 1 ? 20 : 24, chColor);
        ch.setGravity(Gravity.CENTER);
        cell.addView(ch);

        TextView ro = Ui.tv(this, k.romaji, 9, P.scene ? 0xFF7A7FA3 : P.muted, false);
        ro.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 2);
        ro.setLayoutParams(rlp);
        cell.addView(ro);

        holder.addView(cell, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        if (learned) {
            ImageView check = Ui.icon(this, R.drawable.ic_check, 10, 0xFFFFFFFF);
            FrameLayout badge = new FrameLayout(this);
            int bs = Ui.dp(this, 16);
            badge.setBackground(Ui.circle(this, P.green));
            FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(bs, bs, Gravity.TOP | Gravity.LEFT);
            blp.leftMargin = Ui.dp(this, 4);
            blp.topMargin = Ui.dp(this, 4);
            badge.setLayoutParams(blp);
            ImageView c2 = Ui.icon(this, R.drawable.ic_check, 9, 0xFFFFFFFF);
            badge.addView(c2, new FrameLayout.LayoutParams(Ui.dp(this, 9), Ui.dp(this, 9), Gravity.CENTER));
            holder.addView(badge);
        } else if (started) {
            View dot = new View(this);
            FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(Ui.dp(this, 6), Ui.dp(this, 6),
                    Gravity.TOP | Gravity.LEFT);
            dlp.leftMargin = Ui.dp(this, 6);
            dlp.topMargin = Ui.dp(this, 6);
            dot.setLayoutParams(dlp);
            dot.setBackground(Ui.circle(this, P.orange));
            holder.addView(dot);
        }

        return holder;
    }
}
