package com.zaid.nihongo;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReviewActivity extends BaseActivity {

    private static class Item {
        String id;
        boolean isWord;
        boolean isSentence;
        String front, backTop, backMain, backSub, note, source, tts;
        Kana kana;
        Word word;
    }

    private final List<Item> queue = new ArrayList<Item>();
    private final Map<String, Integer> againCount = new HashMap<String, Integer>();
    private int idx = 0;
    private int graded = 0;
    private boolean flipped = false;
    private Tts tts;

    private LinearLayout body, frontBox, backBox;
    private TextView counter, hint, frontChar, backTop, backMain, backSub, backNote, backSource;
    private TextView gAgain, gHard, gGood, gEasy, sAgain, sHard, sGood, sEasy;
    private final List<View> gradeButtons = new ArrayList<View>();
    private BarView progress;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        tts = new Tts(this);
        buildSession();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }

    private void buildSession() {
        Store s = Store.get(this);
        List<Kana> dueK = s.dueKana();
        if (dueK.size() > 40) dueK = new ArrayList<Kana>(dueK.subList(0, 40));
        List<Word> dueW = s.dueWords();
        List<Sentence> dueS = s.dueSentences();
        List<Kana> fresh = s.newKana(s.newPerDay());
        if (!fresh.isEmpty()) s.markNewIntroduced(fresh.size());

        queue.clear();
        for (Kana k : dueK) queue.add(item(k));
        for (Word w : dueW) queue.add(item(w));
        for (Sentence x : dueS) queue.add(item(x));
        for (Kana k : fresh) queue.add(item(k));

        idx = 0;
        graded = 0;
        againCount.clear();
        buildUi();
    }

    private Item item(Kana k) {
        Item it = new Item();
        it.id = k.id;
        it.kana = k;
        it.front = k.ch;
        it.backTop = k.ch;
        it.backMain = k.ar;
        it.backSub = k.romaji + "   •   " + (k.isHiragana() ? Lang.s("هيراغانا") : Lang.s("كاتاكانا")) + "   •   " + k.rowAr;
        it.note = k.note;
        it.source = k.source;
        it.tts = k.ttsJa;
        return it;
    }

    private Item item(Word w) {
        Item it = new Item();
        it.id = w.id;
        it.isWord = true;
        it.word = w;
        it.front = w.japanese;
        it.backTop = w.japanese;
        it.backMain = w.reading();
        it.backSub = w.meaningAr + (w.source.isEmpty() ? "" : "   •   " + w.source);
        it.note = "";
        it.source = w.source;
        it.tts = w.ttsJa.isEmpty() ? w.japanese : w.ttsJa;
        return it;
    }

    private Item item(Sentence x) {
        Item it = new Item();
        it.id = x.id;
        it.isSentence = true;
        it.front = x.japanese;
        it.backTop = x.japanese;
        it.backMain = x.meaningAr;
        it.backSub = x.readingAr;
        it.note = "";
        it.source = x.source;
        it.tts = x.japanese;
        return it;
    }

    private void buildUi() {
        gradeButtons.clear();
        root.removeAllViews();
        setScene(R.drawable.bg_night_quiz, R.drawable.bg_light_quiz);

        LinearLayout top = Ui.row(this);
        top.setPadding(Ui.dp(this, 12), statusBarHeight() + Ui.dp(this, 6), Ui.dp(this, 12), 0);
        View close = Ui.iconButton(this, P, R.drawable.ic_close, 18, P.ink, P.surface);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        top.addView(close);
        counter = Ui.tv(this, "", 15, P.ink, true);
        counter.setGravity(Gravity.CENTER);
        counter.setLayoutParams(Ui.lpW(1f));
        top.addView(counter);
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        top.addView(spacer);
        root.addView(top);

        progress = new BarView(this, P.divider, P.primary);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 6));
        plp.leftMargin = Ui.dp(this, 16);
        plp.rightMargin = Ui.dp(this, 16);
        plp.topMargin = Ui.dp(this, 6);
        progress.setLayoutParams(plp);
        root.addView(progress);

        body = scrollBody();

        if (queue.isEmpty()) {
            emptyState();
            return;
        }

        final FrameLayout card = new FrameLayout(this);
        card.setBackground(Ui.rr(this, P.scene ? P.lightCard : P.surface, 24));
        card.setElevation(Ui.dp(this, 2));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 330));
        card.setLayoutParams(clp);
        card.setClickable(true);

        frontBox = Ui.column(this);
        frontBox.setGravity(Gravity.CENTER);
        frontChar = Ui.jp(this, "", 92, P.scene ? P.lightInk : P.ink);
        frontChar.setGravity(Gravity.CENTER);
        frontBox.addView(frontChar);
        card.addView(frontBox, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        backBox = Ui.column(this);
        backBox.setGravity(Gravity.CENTER);
        backBox.setVisibility(View.GONE);
        backBox.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));
        backTop = Ui.jp(this, "", 34, P.scene ? P.lightInk : P.muted);
        backTop.setGravity(Gravity.CENTER);
        backBox.addView(backTop);
        backMain = Ui.tv(this, "", 34, P.scene ? P.lightInk : P.ink, true);
        backMain.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(this, 8);
        backMain.setLayoutParams(blp);
        backBox.addView(backMain);
        backSub = Ui.tv(this, "", 13, P.scene ? 0xFF4A4E72 : P.muted, false);
        backSub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 8);
        backSub.setLayoutParams(slp);
        backBox.addView(backSub);
        backNote = Ui.tv(this, "", 12, P.scene ? 0xFF4A4E72 : P.muted, false);
        backNote.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(this, 10);
        backNote.setLayoutParams(nlp);
        backBox.addView(backNote);
        backSource = Ui.tv(this, "", 11, P.scene ? 0xFF6B6F8F : P.muted, false);
        backSource.setGravity(Gravity.CENTER);
        backBox.addView(backSource);

        FrameLayout speakWrap = new FrameLayout(this);
        LinearLayout.LayoutParams swlp = new LinearLayout.LayoutParams(Ui.dp(this, 46), Ui.dp(this, 46));
        swlp.topMargin = Ui.dp(this, 14);
        swlp.gravity = Gravity.CENTER_HORIZONTAL;
        speakWrap.setLayoutParams(swlp);
        speakWrap.setBackground(Ui.ripple(this, Ui.circle(this, P.scene ? 0xFFFFFFFF : P.surfaceAlt),
                Ui.alpha(0xFF000000, 0.08f)));
        speakWrap.setClickable(true);
        speakWrap.addView(Ui.icon(this, R.drawable.ic_speaker, 18, P.scene ? P.lightInk : P.ink),
                new FrameLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18), Gravity.CENTER));
        speakWrap.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { speakCurrent(); }
        });
        backBox.addView(speakWrap);

        card.addView(backBox, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { flip(); }
        });
        body.addView(card);
        body.addView(Ui.gap(this, 10));

        hint = Ui.tv(this, "", 12, P.muted, false);
        hint.setGravity(Gravity.CENTER);
        body.addView(hint);
        body.addView(Ui.gap(this, 12));

        LinearLayout row1 = Ui.row(this);
        row1.addView(gradeButton(Lang.s("نسيتها"), P.red, R.drawable.ic_close, 0), half(true));
        row1.addView(gradeButton(Lang.s("صعبة"), P.orange, R.drawable.ic_clock, 1), half(false));
        LinearLayout row2 = Ui.row(this);
        LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        r2lp.topMargin = Ui.dp(this, 10);
        row2.setLayoutParams(r2lp);
        row2.addView(gradeButton(Lang.s("جيدة"), P.blue, R.drawable.ic_clock, 2), half(true));
        row2.addView(gradeButton(Lang.s("سهلة"), P.green, R.drawable.ic_refresh, 3), half(false));
        body.addView(row1);
        body.addView(row2);

        setGradesEnabled(false);
        showCurrent();
    }

    private LinearLayout.LayoutParams half(boolean first) {
        LinearLayout.LayoutParams lp = Ui.lpW(1f);
        if (first) lp.setMarginEnd(Ui.dp(this, 5));
        else lp.setMarginStart(Ui.dp(this, 5));
        return lp;
    }

    private LinearLayout gradeButton(String label, int color, int icon, int which) {
        LinearLayout b = Ui.column(this);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.ripple(this, Ui.rr(this, color, 16), Ui.alpha(0xFFFFFFFF, 0.18f)));
        b.setPadding(Ui.dp(this, 8), Ui.dp(this, 11), Ui.dp(this, 8), Ui.dp(this, 11));
        b.setClickable(true);
        b.setFocusable(true);

        LinearLayout top = Ui.row(this);
        top.setGravity(Gravity.CENTER);
        top.addView(Ui.icon(this, icon, 12, Ui.alpha(0xFFFFFFFF, 0.9f)));
        TextView t = Ui.tv(this, label, 15, 0xFFFFFFFF, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.setMarginStart(Ui.dp(this, 5));
        t.setLayoutParams(tlp);
        top.addView(t);
        b.addView(top);
        TextView sub = Ui.tv(this, "", 11, Ui.alpha(0xFFFFFFFF, 0.85f), false);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 2);
        sub.setLayoutParams(slp);
        b.addView(sub);

        gradeButtons.add(b);
        if (which == 0) { gAgain = t; sAgain = sub; }
        else if (which == 1) { gHard = t; sHard = sub; }
        else if (which == 2) { gGood = t; sGood = sub; }
        else { gEasy = t; sEasy = sub; }

        final int q = which == 0 ? Srs.AGAIN : which == 1 ? Srs.HARD : which == 2 ? Srs.GOOD : Srs.EASY;
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { onGrade(q); }
        });
        return b;
    }

    private void setGradesEnabled(boolean on) {
        for (View b : gradeButtons) {
            b.setEnabled(on);
            b.setAlpha(on ? 1f : 0.42f);
        }
    }

    private Item current() {
        if (idx < 0 || idx >= queue.size()) return null;
        return queue.get(idx);
    }

    private void showCurrent() {
        Item it = current();
        if (it == null) {
            finishSession();
            return;
        }
        flipped = false;
        frontBox.setVisibility(View.VISIBLE);
        backBox.setVisibility(View.GONE);
        frontChar.setText(it.front);
        frontChar.setTextSize(it.isSentence ? 26 : (it.isWord ? 44 : 92));
        backTop.setText(it.backTop);
        backTop.setTextSize(it.isSentence ? 24 : (it.isWord ? 24 : 34));
        backMain.setText(it.backMain);
        backSub.setText(it.backSub);
        backNote.setText(it.note);
        backNote.setVisibility(it.note.isEmpty() ? View.GONE : View.VISIBLE);
        backSource.setText(it.source.isEmpty() ? "" : Lang.s("المصدر: ") + it.source);
        backSource.setVisibility(it.source.isEmpty() ? View.GONE : View.VISIBLE);

        counter.setText((idx + 1) + " / " + queue.size());
        progress.setFraction(queue.size() == 0 ? 0 : (float) idx / queue.size());
        hint.setText(Lang.s("اضغط لإظهار الإجابة"));
        setGradesEnabled(false);
        updateIntervalLabels(it);

        if (Store.get(this).autoSpeak()) speakCurrent();
    }

    private void updateIntervalLabels(Item it) {
        Store s = Store.get(this);
        int[] cur = s.card(it.id);
        long t = s.today();
        sAgain.setText(shortInterval(Srs.next(cur, Srs.AGAIN, t)[2]));
        sHard.setText(shortInterval(Srs.next(cur, Srs.HARD, t)[2]));
        sGood.setText(shortInterval(Srs.next(cur, Srs.GOOD, t)[2]));
        sEasy.setText(shortInterval(Srs.next(cur, Srs.EASY, t)[2]));
    }

    private String shortInterval(int days) {
        if (days <= 0) return Lang.s("اليوم");
        if (days == 1) return Lang.s("غدا");
        if (days == 2) return Lang.s("يومان");
        if (days <= 10) return days + Lang.s(" أيام");
        if (days <= 30) return days + Lang.s(" يوما");
        return Lang.s("شهر أو أكثر");
    }

    private void flip() {
        Item it = current();
        if (it == null) return;
        flipped = !flipped;
        frontBox.setVisibility(flipped ? View.GONE : View.VISIBLE);
        backBox.setVisibility(flipped ? View.VISIBLE : View.GONE);
        setGradesEnabled(flipped);
        hint.setText(flipped ? Lang.s("كيف كانت؟ التقييم يحدد موعدها التالي") : Lang.s("اضغط لإظهار الإجابة"));
        if (flipped) speakCurrent();
    }

    private void speakCurrent() {
        Item it = current();
        if (it == null || !tts.ready()) return;
        if (it.isWord || it.isSentence) tts.speakText(it.tts);
        else if (it.kana != null) tts.speak(it.kana);
    }

    private void onGrade(int q) {
        Item it = current();
        if (it == null || !flipped) return;
        Store s = Store.get(this);
        int[] next = Srs.next(s.card(it.id), q, s.today());
        s.saveCard(it.id, next);
        s.touchStudy();
        s.bumpHistory(1);
        if (q == Srs.AGAIN) {
            Integer n = againCount.get(it.id);
            int c = n == null ? 0 : n;
            if (c < 2) {
                againCount.put(it.id, c + 1);
                queue.add(it);
            }
        }
        graded++;
        idx++;
        showCurrent();
    }

    private void finishSession() {
        root.removeAllViews();
        topBar(Lang.s("الجلسة"), 2);
        body = scrollBody();
        Store s = Store.get(this);

        LinearLayout card = Ui.card(this, P, 24, true);
        card.setGravity(Gravity.CENTER);
        card.addView(Ui.icon(this, R.drawable.ic_check, 44, P.green));
        TextView t = Ui.tv(this, Lang.s("أنهيت الجلسة"), 20, P.ink, true);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(this, 10);
        t.setLayoutParams(tlp);
        card.addView(t);
        TextView sub = Ui.tv(this, Lang.s("راجعت ") + graded + (graded == 1 ? Lang.s(" بطاقة") : Lang.s(" بطاقات")) + Lang.s(" الآن"), 13, P.muted, false);
        sub.setGravity(Gravity.CENTER);
        card.addView(sub);
        TextView streak = Ui.tv(this, s.streak() + (s.streak() == 1 ? Lang.s(" يوم متتالٍ") : Lang.s(" أيام متتالية")), 15, P.accent, true);
        streak.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stlp.topMargin = Ui.dp(this, 14);
        streak.setLayoutParams(stlp);
        card.addView(streak);
        body.addView(card);
        body.addView(Ui.gap(this, 14));

        TextView again = Ui.button(this, P, Lang.s("جلسة أخرى"), P.primary, P.onPrimary, 15);
        again.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { buildSession(); }
        });
        body.addView(again);
        body.addView(Ui.gap(this, 10));
        TextView home = Ui.button(this, P, Lang.s("رجوع للرئيسية"), P.surface, P.ink, 15);
        home.setBackground(Ui.ripple(this, Ui.rrStroke(this, P.surface, 16, P.divider, 1), Ui.alpha(P.ink, 0.08f)));
        home.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        body.addView(home);
    }

    private void emptyState() {
        LinearLayout card = Ui.card(this, P, 24, true);
        card.setGravity(Gravity.CENTER);
        card.addView(Ui.icon(this, R.drawable.ic_check, 40, P.green));
        TextView t = Ui.tv(this, Lang.s("لا شيء مستحق الآن"), 18, P.ink, true);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(this, 10);
        t.setLayoutParams(tlp);
        card.addView(t);
        TextView sub = Ui.tv(this, Lang.s("راجعت كل ما هو مستحق اليوم. يمكنك إضافة كلمات من المفردات أو دراسة حروف جديدة."), 13, P.muted, false);
        sub.setGravity(Gravity.CENTER);
        card.addView(sub);
        body.addView(card);
        body.addView(Ui.gap(this, 14));

        TextView vocab = Ui.button(this, P, Lang.s("المفردات"), P.primary, P.onPrimary, 15);
        vocab.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { open(VocabActivity.class); }
        });
        body.addView(vocab);
        body.addView(Ui.gap(this, 10));
        TextView alpha = Ui.button(this, P, Lang.s("الأبجدية"), P.surface, P.ink, 15);
        alpha.setBackground(Ui.ripple(this, Ui.rrStroke(this, P.surface, 16, P.divider, 1), Ui.alpha(P.ink, 0.08f)));
        alpha.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { open(AlphabetActivity.class); }
        });
        body.addView(alpha);
    }
}
