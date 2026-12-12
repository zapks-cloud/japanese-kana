package com.zaid.nihongo;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class KanaDetailActivity extends BaseActivity {

    private Kana kana;
    private Tts tts;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String id = getIntent().getStringExtra("kana");
        kana = Data.byId(id);
        if (kana == null && !Data.all().isEmpty()) kana = Data.all().get(0);
        tts = new Tts(this);
        render();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }

    private void render() {
        if (kana == null) {
            root.removeAllViews();
        setScene(R.drawable.bg_night_detail, R.drawable.bg_light_detail);
            topBar(Lang.s("الحرف"), 2);
            LinearLayout b = scrollBody();
            b.addView(Ui.tv(this, Lang.s("لا توجد بيانات حروف."), 14, P.muted, false));
            return;
        }
        root.removeAllViews();
        topBar(Lang.s("الحرف"), 2);
        LinearLayout b = scrollBody();

        LinearLayout card = Ui.card(this, P, 24, true);
        if (P.scene) card.setBackground(Ui.rr(this, 0x00000000, 24));
        card.setGravity(Gravity.CENTER);
        TextView ch = Ui.jp(this, kana.ch, 96, P.scene ? 0xFFFFFFFF : P.ink);
        if (P.scene) ch.setShadowLayer(14f, 0f, 3f, 0x99000000);
        ch.setGravity(Gravity.CENTER);
        card.addView(ch);

        TextView ar = Ui.tv(this, kana.ar, 30, P.scene ? 0xFFFFFFFF : P.primary, true);
        if (P.scene) ar.setShadowLayer(10f, 0f, 2f, 0x88000000);
        ar.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.topMargin = Ui.dp(this, 8);
        ar.setLayoutParams(alp);
        card.addView(ar);

        TextView meta = Ui.tv(this, kana.romaji, 16, P.scene ? 0xCCD6DCEF : P.muted, false);
        meta.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = Ui.dp(this, 6);
        meta.setLayoutParams(mlp);
        card.addView(meta);

        FrameLayout play = new FrameLayout(this);
        int size = Ui.dp(this, 54);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(size, size);
        plp.topMargin = Ui.dp(this, 18);
        plp.gravity = Gravity.CENTER_HORIZONTAL;
        play.setLayoutParams(plp);
        play.setBackground(Ui.ripple(this, Ui.circle(this, P.primary), Ui.alpha(0xFFFFFFFF, 0.2f)));
        play.setClickable(true);
        play.addView(Ui.icon(this, R.drawable.ic_play, 20, P.onPrimary),
                new FrameLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20), Gravity.CENTER));
        play.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { tts.speak(kana); }
        });
        card.addView(play);
        if (P.scene) {
            LinearLayout wave = Ui.row(this);
            wave.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams wlp2 = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            wlp2.topMargin = Ui.dp(this, 14);
            wave.setLayoutParams(wlp2);
            int[] bars = {8, 16, 26, 34, 22, 30, 14, 9};
            for (int i = 0; i < bars.length; i++) {
                View bar = new View(this);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(this, 3), Ui.dp(this, bars[i]));
                blp.setMarginEnd(Ui.dp(this, 3));
                bar.setLayoutParams(blp);
                bar.setBackground(Ui.rr(this, 0x99D6DCEF, 2));
                wave.addView(bar);
            }
            card.addView(wave);
        }
        b.addView(card);
        b.addView(Ui.gap(this, 12));

        int strokesN = Strokes.count(kana.ch);
        if (strokesN > 0) {
            LinearLayout strokeCard = Ui.card(this, P, 20, true);
            if (P.scene) strokeCard.setBackground(Ui.rr(this, P.lightCard, 20));
            strokeCard.addView(Ui.tv(this, Lang.s("ترتيب الكتابة"), 14, P.scene ? P.lightInk : P.ink, true));
            WriteView wv = new WriteView(this);
            if (P.scene) {
                wv.setColors(0x33FFFFFF, 0x2A2C4A, 0x14142828, 0xFF2F6BFF);
                wv.setNumberColors(0xFFFFFFFF, 0xFF2F6BFF);
            } else {
                wv.setColors(P.divider, P.ink, Ui.alpha(P.ink, 0.08f), P.primary);
                wv.setNumberColors(P.primary, 0xFFFFFFFF);
            }
            wv.setModel(Strokes.paths(kana.ch));
            wv.setMode(WriteView.MODE_NUMBERED);
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 190));
            wlp.topMargin = Ui.dp(this, 8);
            wv.setLayoutParams(wlp);
            strokeCard.addView(wv);
            String steps = strokesN == 1 ? Lang.s("خطوة واحدة") : strokesN == 2 ? Lang.s("خطوتان")
                    : (strokesN <= 10 ? strokesN + Lang.s(" خطوات") : strokesN + Lang.s(" خطوة"));
            TextView cnt = Ui.tv(this, steps + Lang.s(" بالترتيب"), 11, P.scene ? 0xFF6B6F8F : P.muted, false);
            cnt.setGravity(Gravity.CENTER);
            strokeCard.addView(cnt);
            b.addView(strokeCard);
            b.addView(Ui.gap(this, 12));
        }

        LinearLayout info = Ui.card(this, P, 18, false);
        info.setBackground(Ui.rr(this, P.surfaceAlt, 18));
        info.addView(row(Lang.s("المجموعة"), kana.rowAr));
        info.addView(row(Lang.s("النوع"), "base".equals(kana.kind) ? Lang.s("أساسي") : "dakuten".equals(kana.kind) ? Lang.s("معدّل") : Lang.s("مركّب")));
        if (!kana.note.isEmpty()) info.addView(row(Lang.s("ملاحظة"), kana.note));
        if (!kana.source.isEmpty()) info.addView(row(Lang.s("المصدر"), kana.source));
        if (strokesN > 0) info.addView(row(Lang.s("عدد الخطوات"), String.valueOf(strokesN)));
        b.addView(info);
        b.addView(Ui.gap(this, 16));

        TextView add = Ui.button(this, P, Lang.s("أضف إلى المراجعة"), P.primary, P.onPrimary, 15);
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Store.get(KanaDetailActivity.this).addToReview(kana.id);
                info(Lang.s("تم"), Lang.s("أُضيف ") + kana.ch + Lang.s(" إلى المراجعة."));
            }
        });
        b.addView(add);
        b.addView(Ui.gap(this, 10));

        TextView write = Ui.button(this, P, Lang.s("تدرّب على الكتابة"), P.surface, P.ink, 15);
        write.setBackground(Ui.ripple(this, Ui.rrStroke(this, P.surface, 16, P.divider, 1), Ui.alpha(P.ink, 0.08f)));
        write.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { open(WritingActivity.class, "kana", kana.id); }
        });
        b.addView(write);

        if (tts.ready()) tts.speak(kana);
    }

    private LinearLayout row(String label, String value) {
        LinearLayout r = Ui.row(this);
        r.setPadding(0, Ui.dp(this, 5), 0, Ui.dp(this, 5));
        TextView l = Ui.tv(this, label, 12, P.muted, false);
        l.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 84), LinearLayout.LayoutParams.WRAP_CONTENT));
        r.addView(l);
        TextView v = Ui.tv(this, value, 13, P.ink, false);
        v.setLayoutParams(Ui.lpW(1f));
        r.addView(v);
        return r;
    }
}
