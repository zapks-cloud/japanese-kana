package com.zaid.nihongo;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The grammar screen: the six basic sentence particles, from particles.json, not from code. */
public class ParticlesActivity extends BaseActivity {

    private Tts tts;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        tts = new Tts(this);
        render();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }

    private void render() {
        try {
            buildScreen();
        } catch (Throwable t) {
            showError(t, retryBuild);
        }
    }

    private final Runnable retryBuild = new Runnable() {
        public void run() { render(); }
    };

    private void buildScreen() {
        root.removeAllViews();
        setScene(R.drawable.bg_night_plain, R.drawable.bg_light_plain);
        topBar("القواعد", 1);
        LinearLayout body = scrollBody();

        if (!Content.ready || Content.particles().isEmpty()) {
            LinearLayout card = Ui.card(this, P, 20, true);
            card.addView(Ui.tv(this, "جارٍ تجهيز القواعد...", 15, P.ink, true));
            body.addView(card);
            return;
        }

        for (Particle p : Content.particles()) {
            LinearLayout card = Ui.card(this, P, 20, true);

            LinearLayout head = Ui.row(this);
            LinearLayout badge = Ui.column(this);
            badge.setGravity(android.view.Gravity.CENTER);
            int size = Ui.dp(this, 46);
            badge.setLayoutParams(new LinearLayout.LayoutParams(size, size));
            badge.setBackground(Ui.rr(this, P.scene ? 0x26FFFFFF : P.chipBg, 12));
            badge.addView(Ui.jp(this, p.ch, 22, P.ink));
            head.addView(badge);

            LinearLayout texts = Ui.column(this);
            LinearLayout.LayoutParams tlp = Ui.lpW(1f);
            tlp.setMarginStart(Ui.dp(this, 10));
            texts.setLayoutParams(tlp);
            texts.addView(Ui.tv(this, p.nameAr, 15, P.ink, true));
            texts.addView(Ui.tv(this, p.ch + "   •   " + p.readingAr, 11, P.primary, false));
            head.addView(texts);
            card.addView(head);

            TextView ex = Ui.tv(this, p.explanationAr, 12, P.muted, false);
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            elp.topMargin = Ui.dp(this, 10);
            ex.setLayoutParams(elp);
            card.addView(ex);

            for (final Particle.Example e : p.examples) {
                LinearLayout row = Ui.row(this);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.topMargin = Ui.dp(this, 10);
                row.setLayoutParams(rlp);

                LinearLayout col = Ui.column(this);
                col.setLayoutParams(Ui.lpW(1f));
                col.addView(Ui.jp(this, e.japanese, 16, P.ink));
                if (!e.readingAr.isEmpty()) col.addView(Ui.tv(this, e.readingAr, 11, P.primary, false));
                if (!e.meaningAr.isEmpty()) col.addView(Ui.tv(this, e.meaningAr, 11, P.muted, false));
                row.addView(col);

                View sp = Ui.iconButton(this, P, R.drawable.ic_speaker, 14, P.ink,
                        P.scene ? 0x26FFFFFF : P.surfaceAlt);
                sp.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { tts.speakText(e.japanese); }
                });
                row.addView(sp);
                card.addView(row);
            }

            if (!p.source.isEmpty()) {
                TextView src = Ui.tv(this, "المصدر: " + p.source, 9, P.muted, false);
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                slp.topMargin = Ui.dp(this, 8);
                src.setLayoutParams(slp);
                card.addView(src);
            }

            body.addView(card);
            body.addView(Ui.gap(this, 12));
        }
    }
}
