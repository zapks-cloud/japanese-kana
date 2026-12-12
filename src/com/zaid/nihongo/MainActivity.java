package com.zaid.nihongo;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends BaseActivity {

    /** One automatic check per run of the app; the settings row can ask again any time. */
    private static boolean updateChecked = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
        if (!updateChecked) {
            updateChecked = true;
            checkForUpdate(false);
        }
    }

    private void render() {
        root.removeAllViews();
        setScene(R.drawable.bg_night_home, R.drawable.bg_light_home);
        Store s = Store.get(this);

        // ---- top row: bell (start) + settings (end)
        LinearLayout top = Ui.row(this);
        top.setPadding(Ui.dp(this, 16), statusBarHeight() + Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 4));

        View bell = Ui.iconButton(this, P, R.drawable.ic_clock, 20, P.ink, P.surface);
        bell.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { open(SettingsActivity.class); }
        });
        top.addView(bell);
        top.addView(Ui.spacer(this));
        View gear = Ui.iconButton(this, P, R.drawable.ic_gear, 20, P.ink, P.surface);
        gear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { open(SettingsActivity.class); }
        });
        top.addView(gear);
        root.addView(top);

        LinearLayout b = scrollBody();

        // ---- greeting on the artwork
        LinearLayout greet = Ui.column(this);
        greet.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 14));
        TextView hi = Ui.tv(this, Lang.s("مرحبًا،"), 15, P.muted, false);
        hi.setShadowLayer(8f, 0f, 1f, 0x66000000);
        greet.addView(hi);
        TextView hello = Ui.tv(this, Lang.s("هيا نتعلم اليابانية"), 25, P.ink, true);
        hello.setShadowLayer(10f, 0f, 2f, 0x77000000);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Ui.dp(this, 2);
        hello.setLayoutParams(hlp);
        greet.addView(hello);
        TextView sub = Ui.tv(this, Lang.s("رحلة ألف ميل تبدأ بخطوة"), 12, P.muted, false);
        sub.setShadowLayer(8f, 0f, 1f, 0x66000000);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 4);
        sub.setLayoutParams(slp);
        greet.addView(sub);

        // streak chip
        int streak = s.streak();
        LinearLayout chip = Ui.row(this);
        chip.setBackground(Ui.rr(this, P.scene ? 0x66090F2C : P.chipBg, 16));
        chip.setGravity(Gravity.CENTER_VERTICAL);
        int cp = Ui.dp(this, 10);
        chip.setPadding(cp, Ui.dp(this, 6), cp, Ui.dp(this, 6));
        chip.addView(Ui.icon(this, R.drawable.ic_flame, 15, P.orange));
        TextView streakText = Ui.tv(this, streak + (streak == 1 ? Lang.s(" يوم متتالي") : Lang.s(" أيام متتالية")),
                12, P.scene ? P.gold : P.ink, true);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stp.setMarginStart(Ui.dp(this, 6));
        streakText.setLayoutParams(stp);
        chip.addView(streakText);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(this, 12);
        chip.setLayoutParams(clp);
        greet.addView(chip);
        b.addView(greet);
        b.addView(Ui.gap(this, 6));

        // ---- review card
        int due = s.dueCount();
        int dueS = 0;
        for (Sentence x : Content.sentences()) if (s.card(x.id) != null && s.card(x.id)[3] <= s.today()) dueS++;
        LinearLayout review = Ui.column(this);
        review.setBackground(Ui.rr(this, P.scene ? 0xFF17255E : P.primary, 22));
        review.setElevation(Ui.dp(this, 2));
        review.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));

        LinearLayout rr = Ui.row(this);
        LinearLayout rrText = Ui.column(this);
        rrText.setLayoutParams(Ui.lpW(1f));
        rrText.addView(Ui.tv(this, Lang.s("مراجعة اليوم"), 13, Ui.alpha(0xFFFFFFFF, 0.9f), true));
        String dueText = due <= 0 ? Lang.s("لا شيء مستحق الآن")
                : due + Lang.s(" بطاقة بانتظارك")
                + (dueS > 0 ? "   •   " + dueS + Lang.s(" جملة") : "");
        TextView dueLine = Ui.tv(this, dueText, 17, P.onPrimary, true);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = Ui.dp(this, 2);
        dueLine.setLayoutParams(dlp);
        rrText.addView(dueLine);
        rr.addView(rrText);

        FrameLayout calBox = new FrameLayout(this);
        int cb = Ui.dp(this, 40);
        LinearLayout.LayoutParams cblp = new LinearLayout.LayoutParams(cb, cb);
        calBox.setLayoutParams(cblp);
        calBox.setBackground(Ui.rr(this, 0xFFFFFFFF, 12));
        calBox.addView(Ui.icon(this, R.drawable.ic_cards, 20, 0xFF17255E),
                new FrameLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20), Gravity.CENTER));
        rr.addView(calBox);
        review.addView(rr);

        LinearLayout startReview = Ui.row(this);
        startReview.setBackground(Ui.ripple(this, Ui.rr(this, 0xFFFFFFFF, 14), Ui.alpha(P.primary, 0.12f)));
        startReview.setGravity(Gravity.CENTER);
        startReview.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        startReview.setClickable(true);
        ImageView arrow = Ui.icon(this, R.drawable.ic_back, 16, 0xFF17255E);
        startReview.addView(arrow);
        TextView st = Ui.tv(this, Lang.s("ابدأ المراجعة"), 15, 0xFF17255E, true);
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stlp.setMarginStart(Ui.dp(this, 6));
        st.setLayoutParams(stlp);
        startReview.addView(st);
        startReview.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { open(ReviewActivity.class); }
        });
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        srlp.topMargin = Ui.dp(this, 12);
        startReview.setLayoutParams(srlp);
        review.addView(startReview);
        b.addView(review);
        b.addView(Ui.gap(this, 12));

        // ---- quiz card (purple)
        LinearLayout quiz = Ui.column(this);
        quiz.setBackground(Ui.rr(this, P.purple, 22));
        quiz.setElevation(Ui.dp(this, 2));
        quiz.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));

        LinearLayout qr = Ui.row(this);
        LinearLayout qText = Ui.column(this);
        qText.setLayoutParams(Ui.lpW(1f));
        qText.addView(Ui.tv(this, Lang.s("اختبار اليوم"), 15, 0xFFFFFFFF, true));
        TextView qn = Ui.tv(this, Lang.s("10 أسئلة"), 12, Ui.alpha(0xFFFFFFFF, 0.85f), false);
        LinearLayout.LayoutParams qnlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        qnlp.topMargin = Ui.dp(this, 2);
        qn.setLayoutParams(qnlp);
        qText.addView(qn);
        qText.addView(Ui.tv(this, Lang.s("اختبر معرفتك بالبطاقات"), 11, Ui.alpha(0xFFFFFFFF, 0.8f), false));
        qr.addView(qText);

        FrameLayout play = new FrameLayout(this);
        int ps = Ui.dp(this, 42);
        play.setLayoutParams(new LinearLayout.LayoutParams(ps, ps));
        play.setBackground(Ui.ripple(this, Ui.circle(this, 0xFFFFFFFF), Ui.alpha(P.purple, 0.2f)));
        play.setClickable(true);
        play.addView(Ui.icon(this, R.drawable.ic_play, 16, P.purple),
                new FrameLayout.LayoutParams(Ui.dp(this, 16), Ui.dp(this, 16), Gravity.CENTER));
        play.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { askQuizMode(); }
        });
        qr.addView(play);
        quiz.addView(qr);
        quiz.setClickable(true);
        quiz.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { askQuizMode(); }
        });
        b.addView(quiz);
        b.addView(Ui.gap(this, 12));

        // ---- kana tiles
        LinearLayout tiles = Ui.row(this);
        tiles.addView(scriptTile(Lang.s("الكاتاكانا"), "katakana", "ア"), halfLp(true));
        tiles.addView(scriptTile(Lang.s("الهيراغانا"), "hiragana", "あ"), halfLp(false));
        b.addView(tiles);
        b.addView(Ui.gap(this, 12));

        // ---- vocabulary
        LinearLayout vocab = Ui.card(this, P, 20, true);
        LinearLayout vr = Ui.row(this);
        vr.addView(Ui.icon(this, R.drawable.ic_book, 22, P.primary));
        LinearLayout vText = Ui.column(this);
        LinearLayout.LayoutParams vlp = Ui.lpW(1f);
        vlp.setMarginStart(Ui.dp(this, 10));
        vText.setLayoutParams(vlp);
        vText.addView(Ui.tv(this, Lang.s("المفردات"), 15, P.ink, true));
        int words = Data.words().size();
        int groupsWithWords = 0;
        for (Group g : Data.groups()) if (!Data.wordsOf(g.id).isEmpty()) groupsWithWords++;
        vText.addView(Ui.tv(this, words + Lang.s(" كلمة في ") + groupsWithWords
                + (groupsWithWords == 1 ? Lang.s(" مجموعة") : Lang.s(" مجموعات")), 11, P.muted, false));
        vr.addView(vText);
        vr.addView(Ui.icon(this, R.drawable.ic_back, 16, P.muted));
        vocab.addView(vr);
        vocab.setClickable(true);
        vocab.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { open(VocabActivity.class); }
        });
        b.addView(vocab);
        b.addView(Ui.gap(this, 10));

        LinearLayout two = Ui.row(this);
        two.addView(tileCard("الجمل", Content.count() + " جملة", R.drawable.ic_book,
                new View.OnClickListener() {
                    public void onClick(View v) { open(SentencesActivity.class); }
                }), halfLp(true));
        two.addView(tileCard("القواعد", Content.particles().size() + " أدوات", R.drawable.ic_layers,
                new View.OnClickListener() {
                    public void onClick(View v) { open(ParticlesActivity.class); }
                }), halfLp(false));
        b.addView(two);

        bottomNav(0);
    }

    private LinearLayout tileCard(String title, String sub, int icon, View.OnClickListener l) {
        LinearLayout c = Ui.card(this, P, 18, true);
        LinearLayout row = Ui.row(this);
        row.addView(Ui.icon(this, icon, 20, P.primary));
        LinearLayout texts = Ui.column(this);
        LinearLayout.LayoutParams tlp = Ui.lpW(1f);
        tlp.setMarginStart(Ui.dp(this, 8));
        texts.setLayoutParams(tlp);
        texts.addView(Ui.tv(this, title, 14, P.ink, true));
        texts.addView(Ui.tv(this, sub, 10, P.muted, false));
        row.addView(texts);
        c.addView(row);
        c.setClickable(true);
        c.setOnClickListener(l);
        return c;
    }

    private void askQuizMode() {
        choose(Lang.s("نوع الاختبار"), new String[]{Lang.s("اختبار الحروف"), Lang.s("اختبار المفردات"), Lang.s("اختبار نقاط الضعف")},
                new Chooser() {
                    public void onChosen(int i) {
                        String mode = i == 0 ? "kana" : i == 1 ? "vocab" : "weak";
                        open(QuizActivity.class, "mode", mode);
                    }
                });
    }

    private LinearLayout.LayoutParams halfLp(boolean first) {
        LinearLayout.LayoutParams lp = Ui.lpW(1f);
        if (first) lp.setMarginEnd(Ui.dp(this, 6));
        else lp.setMarginStart(Ui.dp(this, 6));
        return lp;
    }

    private LinearLayout scriptTile(String label, String script, String glyph) {
        Store s = Store.get(this);
        int learned = s.countKana(script, "base", 1);
        int total = s.countKana(script, "base", 0);
        LinearLayout c = Ui.card(this, P, 18, true);
        LinearLayout row = Ui.row(this);
        FrameLayout badge = new FrameLayout(this);
        int bs = Ui.dp(this, 34);
        badge.setLayoutParams(new LinearLayout.LayoutParams(bs, bs));
        badge.setBackground(Ui.rr(this, P.pink, 10));
        TextView g = Ui.jp(this, glyph, 17, P.primary);
        g.setGravity(Gravity.CENTER);
        badge.addView(g, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        row.addView(badge);

        LinearLayout texts = Ui.column(this);
        LinearLayout.LayoutParams tlp = Ui.lpW(1f);
        tlp.setMarginStart(Ui.dp(this, 8));
        texts.setLayoutParams(tlp);
        texts.addView(Ui.tv(this, label, 11, P.muted, false));
        texts.addView(Ui.tv(this, learned + " / " + total, 15, P.ink, true));
        row.addView(texts);
        c.addView(row);

        BarView bar = new BarView(this, P.divider, P.primary);
        bar.setFraction(total == 0 ? 0 : (float) learned / total);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 6));
        blp.topMargin = Ui.dp(this, 10);
        bar.setLayoutParams(blp);
        c.addView(bar);

        c.setClickable(true);
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { open(AlphabetActivity.class); }
        });
        return c;
    }
}
