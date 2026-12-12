package com.zaid.nihongo;

import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class QuizActivity extends BaseActivity {

    private static final int OK = 0xFF3E7F76;
    private static final int NO = 0xFFA9503F;

    private static class Q {
        String prompt;
        boolean promptJapanese;
        String[] options;
        int correct;
        String itemId;
        String correctText;
        String myText = "";
    }

    private static class Pool {
        String id;
        boolean isWord;
        String ja;
        String ar;
        Kana kana;
        Word word;
    }

    private static class Mistake {
        String itemId;
        String prompt;
        String my;
        String correct;
    }

    private final List<Q> questions = new ArrayList<Q>();
    private final List<Mistake> mistakes = new ArrayList<Mistake>();
    private final List<TextView> optionViews = new ArrayList<TextView>();
    private int index = 0;
    private int score = 0;
    private boolean locked = false;
    private String mode = "kana";
    private Tts tts;

    private LinearLayout body;
    private TextView counter, prompt, hintView, banner;
    private BarView progress;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String m = getIntent().getStringExtra("mode");
        if (m != null) mode = m;
        tts = new Tts(this);
        startQuiz();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }

    private void startQuiz() {
        questions.clear();
        mistakes.clear();
        index = 0;
        score = 0;
        locked = false;

        root.removeAllViews();
        setScene(R.drawable.bg_night_quiz, R.drawable.bg_light_quiz);
        String title = "kana".equals(mode) ? Lang.s("اختبار الحروف") : "vocab".equals(mode) ? Lang.s("اختبار المفردات") : Lang.s("اختبار نقاط الضعف");
        topBar(title, 2);
        body = scrollBody();

        List<Pool> pool = buildPool();
        if (pool.size() < 4) {
            emptyState();
            return;
        }
        buildQuestions(pool);
        buildQuizUi();
        showQuestion();
    }

    private List<Pool> buildPool() {
        Store s = Store.get(this);
        List<Pool> pool = new ArrayList<Pool>();
        if ("vocab".equals(mode)) {
            for (Word w : Data.words()) {
                if (!s.started(w.id)) continue;
                Pool p = new Pool();
                p.id = w.id; p.isWord = true; p.ja = w.japanese; p.ar = w.meaningAr; p.word = w;
                pool.add(p);
            }
        } else if ("weak".equals(mode)) {
            for (String id : s.weakIds(20)) {
                Kana k = Data.byId(id);
                Word w = Data.wordById(id);
                Sentence x = Content.byId(id);
                Pool p = new Pool();
                if (k != null) {
                    p.id = k.id; p.ja = k.ch; p.ar = k.ar; p.kana = k;
                } else if (w != null) {
                    p.id = w.id; p.isWord = true; p.ja = w.japanese; p.ar = w.meaningAr; p.word = w;
                } else if (x != null) {
                    p.id = x.id; p.isWord = true; p.ja = x.japanese; p.ar = x.meaningAr;
                } else continue;
                pool.add(p);
            }
            if (pool.size() < 4) {
                pool.clear();
                for (Kana k : Data.all()) {
                    if (!s.started(k.id)) continue;
                    Pool p = new Pool();
                    p.id = k.id; p.ja = k.ch; p.ar = k.ar; p.kana = k;
                    pool.add(p);
                }
            }
        } else {
            for (Kana k : Data.all()) {
                if (!s.started(k.id)) continue;
                Pool p = new Pool();
                p.id = k.id; p.ja = k.ch; p.ar = k.ar; p.kana = k;
                pool.add(p);
            }
        }
        return pool;
    }

    private List<Pool> candidatesFor(Pool item) {
        List<Pool> out = new ArrayList<Pool>();
        if (item.isWord) {
            for (Word w : Data.words()) {
                Pool p = new Pool();
                p.id = w.id; p.isWord = true; p.ja = w.japanese; p.ar = w.meaningAr; p.word = w;
                out.add(p);
            }
        } else {
            for (Kana k : Data.all()) {
                Pool p = new Pool();
                p.id = k.id; p.ja = k.ch; p.ar = k.ar; p.kana = k;
                out.add(p);
            }
        }
        return out;
    }

    private void buildQuestions(List<Pool> pool) {
        Random r = new Random();
        List<Pool> picked = new ArrayList<Pool>(pool);
        Collections.shuffle(picked, r);
        int count = 10;
        for (int i = 0; i < count; i++) {
            Pool item = picked.get(i % picked.size());
            Q q = new Q();
            q.itemId = item.id;
            q.promptJapanese = (i % 2 == 1);
            q.prompt = q.promptJapanese ? item.ja : item.ar;

            List<Pool> cands = candidatesFor(item);
            Collections.shuffle(cands, r);
            String correct = q.promptJapanese ? item.ar : item.ja;
            Set<String> labels = new HashSet<String>();
            List<String> opts = new ArrayList<String>();
            labels.add(correct);
            opts.add(correct);
            for (Pool c : cands) {
                if (opts.size() >= 4) break;
                String promptSide = q.promptJapanese ? c.ja : c.ar;
                if (promptSide.equals(q.prompt)) continue;
                String label = q.promptJapanese ? c.ar : c.ja;
                if (labels.add(label)) opts.add(label);
            }
            if (opts.size() < 4) continue;
            Collections.shuffle(opts, r);
            q.options = opts.toArray(new String[0]);
            for (int j = 0; j < q.options.length; j++) {
                if (q.options[j].equals(correct)) q.correct = j;
            }
            q.correctText = correct;
            questions.add(q);
        }
    }

    private void buildQuizUi() {
        LinearLayout top = Ui.row(this);
        counter = Ui.tv(this, "", 15, P.ink, true);
        counter.setGravity(Gravity.CENTER);
        counter.setLayoutParams(Ui.lpW(1f));
        top.addView(counter);
        body.addView(top);

        progress = new BarView(this, P.divider, P.primary);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 6));
        plp.topMargin = Ui.dp(this, 6);
        progress.setLayoutParams(plp);
        body.addView(progress);
        body.addView(Ui.gap(this, 16));

        LinearLayout card = Ui.card(this, P, 24, true);
        if (P.scene) card.setBackground(Ui.rr(this, P.lightCard, 24));
        card.setMinimumHeight(Ui.dp(this, 190));
        card.setGravity(Gravity.CENTER);
        prompt = Ui.jp(this, "", 64, P.scene ? P.lightInk : P.ink);
        prompt.setGravity(Gravity.CENTER);
        card.addView(prompt);
        hintView = Ui.tv(this, "", 12, P.scene ? 0xFF4A4E72 : P.muted, false);
        hintView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Ui.dp(this, 10);
        hintView.setLayoutParams(hlp);
        card.addView(hintView);
        body.addView(card);
        body.addView(Ui.gap(this, 16));

        optionViews.clear();
        for (int i = 0; i < 4; i++) {
            final int which = i;
            TextView o = Ui.tv(this, "", 19, P.scene ? 0xFFFFFFFF : P.ink, true);
            o.setGravity(Gravity.CENTER);
            o.setPadding(Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16));
            o.setBackground(Ui.ripple(this, Ui.rrStroke(this, P.scene ? 0xCC17255E : P.surface, 16,
                    P.scene ? 0x00000000 : P.divider, 1), Ui.alpha(0xFFFFFFFF, 0.10f)));
            o.setClickable(true);
            o.setFocusable(true);
            o.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { answer(which); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Ui.dp(this, 10);
            o.setLayoutParams(lp);
            optionViews.add(o);
            body.addView(o);
        }

        banner = Ui.tv(this, "", 13, 0xFFFFFFFF, true);
        banner.setGravity(Gravity.CENTER);
        banner.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        banner.setBackground(Ui.rr(this, P.green, 14));
        banner.setVisibility(View.GONE);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(this, 4);
        banner.setLayoutParams(blp);
        body.addView(banner);
    }

    private void showQuestion() {
        if (index >= questions.size()) {
            showResult();
            return;
        }
        locked = false;
        Q q = questions.get(index);
        if (banner != null) banner.setVisibility(View.GONE);
        counter.setText((index + 1) + " / " + questions.size());
        progress.setFraction(questions.size() == 0 ? 0 : (float) index / questions.size());
        prompt.setText(q.prompt);
        prompt.setTextSize(q.promptJapanese ? 46 : 26);
        prompt.setTypeface(q.promptJapanese
                ? android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL)
                : android.graphics.Typeface.DEFAULT_BOLD);
        hintView.setText(q.promptJapanese ? Lang.s("ما معناه أو نطقه بالعربية؟") : Lang.s("أي واحدة تقابل هذا المعنى؟"));

        for (int i = 0; i < optionViews.size(); i++) {
            TextView o = optionViews.get(i);
            o.setText(q.options[i]);
            o.setTextColor(P.scene ? 0xFFFFFFFF : P.ink);
            o.setTextSize(q.promptJapanese ? 19 : 22);
            o.setBackground(Ui.ripple(this, Ui.rrStroke(this, P.scene ? 0xCC17255E : P.surface, 16,
                    P.scene ? 0x00000000 : P.divider, 1), Ui.alpha(0xFFFFFFFF, 0.10f)));
            o.setAlpha(1f);
            o.setEnabled(true);
        }
        if (tts.ready() && q.promptJapanese) tts.speakText(q.prompt);
    }

    private void answer(int which) {
        if (locked) return;
        locked = true;
        final Q q = questions.get(index);
        boolean right = which == q.correct;
        q.myText = q.options[which];

        for (int i = 0; i < optionViews.size(); i++) {
            TextView o = optionViews.get(i);
            o.setEnabled(false);
            if (i == q.correct) {
                o.setBackground(Ui.rr(this, OK, 16));
                o.setTextColor(0xFFFFFFFF);
            } else if (i == which && !right) {
                o.setBackground(Ui.rr(this, NO, 16));
                o.setTextColor(0xFFFFFFFF);
            } else {
                o.setAlpha(0.5f);
            }
        }

        Store s = Store.get(this);
        if (right) {
            score++;
            s.bumpRight(q.itemId);
            if (banner != null) {
                banner.setBackground(Ui.rr(this, P.green, 14));
                banner.setText(Lang.s("إجابة صحيحة! أحسنت!"));
                banner.setVisibility(View.VISIBLE);
            }
        } else {
            s.bumpWrong(q.itemId);
            Mistake m = new Mistake();
            m.itemId = q.itemId;
            m.prompt = q.prompt;
            m.my = q.myText;
            m.correct = q.correctText;
            mistakes.add(m);
            if (banner != null) {
                banner.setBackground(Ui.rr(this, P.red, 14));
                banner.setText(Lang.s("إجابة خاطئة — الصحيحة: ") + q.correctText);
                banner.setVisibility(View.VISIBLE);
            }
        }
        s.bumpHistory(1);

        new Handler().postDelayed(new Runnable() {
            public void run() {
                index++;
                showQuestion();
            }
        }, right ? 550 : 1300);
    }

    private void showResult() {
        Store s = Store.get(this);
        s.addQuiz(score, questions.size());
        s.touchStudy();

        root.removeAllViews();
        topBar(Lang.s("النتيجة"), 2);
        body = scrollBody();

        FrameLayout ringBox = new FrameLayout(this);
        int size = Ui.dp(this, 180);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(size, size);
        rlp.gravity = Gravity.CENTER_HORIZONTAL;
        ringBox.setLayoutParams(rlp);

        int[] confettiColors = {P.gold, P.red, P.blue, P.green, P.accent};
        int[][] spots = {{6, 22}, {18, 62}, {8, 120}, {22, 150}, {44, 6}, {60, 168},
                {96, 170}, {120, 166}, {148, 150}, {160, 118}, {166, 64}, {152, 20}, {120, 4}, {86, 2}};
        for (int i = 0; i < spots.length; i++) {
            View dot = new View(this);
            int ds = Ui.dp(this, i % 3 == 0 ? 7 : 5);
            FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(ds, ds);
            dlp.leftMargin = Ui.dp(this, spots[i][0]);
            dlp.topMargin = Ui.dp(this, spots[i][1]);
            dot.setLayoutParams(dlp);
            dot.setBackground(Ui.circle(this, confettiColors[i % confettiColors.length]));
            ringBox.addView(dot);
        }

        int ringSize = Ui.dp(this, 160);
        RingView ring = new RingView(this, P.divider, P.green, 10);
        ring.setFraction(questions.size() == 0 ? 0 : (float) score / questions.size());
        FrameLayout.LayoutParams ringLp = new FrameLayout.LayoutParams(ringSize, ringSize);
        ringLp.gravity = Gravity.CENTER;
        ringBox.addView(ring, ringLp);

        LinearLayout ringText = Ui.column(this);
        ringText.setGravity(Gravity.CENTER);
        ringText.addView(Ui.tv(this, score + " / " + questions.size(), 26, P.ink, true));
        ringBox.addView(ringText, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        ImageView crown = Ui.icon(this, R.drawable.ic_crown, 32, P.gold);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32));
        clp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        clp.topMargin = Ui.dp(this, 2);
        ringBox.addView(crown, clp);
        body.addView(ringBox);
        body.addView(Ui.gap(this, 12));

        String msg = score == questions.size() ? Lang.s("أحسنت جدًا! لقد حققت نتيجة رائعة")
                : score >= questions.size() - 2 ? Lang.s("أحسنت! نتيجة رائعة")
                : score >= questions.size() / 2 ? Lang.s("جيد، راجع الأخطاء") : Lang.s("تحتاج مراجعة");
        TextView m = Ui.tv(this, msg, 17, P.scene ? P.gold : P.ink, true);
        m.setGravity(Gravity.CENTER);
        body.addView(m);
        body.addView(Ui.gap(this, 16));

        if (!mistakes.isEmpty()) {
            body.addView(Ui.tv(this, Lang.s("الأخطاء"), 15, P.ink, true));
            body.addView(Ui.gap(this, 8));
            for (Mistake mk : mistakes) {
                LinearLayout card = Ui.card(this, P, 16, false);
                card.setBackground(Ui.rr(this, P.scene ? 0x1FFFFFFF : P.surface, 16));
                card.addView(Ui.tv(this, mk.prompt, 18, P.ink, true));
                card.addView(Ui.gap(this, 6));
                LinearLayout r1 = Ui.row(this);
                r1.addView(Ui.tv(this, Lang.s("إجابتك:"), 12, P.muted, false));
                TextView my = Ui.tv(this, mk.my, 14, P.red, false);
                LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                mlp.setMarginStart(Ui.dp(this, 8));
                my.setLayoutParams(mlp);
                r1.addView(my);
                card.addView(r1);
                LinearLayout r2 = Ui.row(this);
                r2.addView(Ui.tv(this, Lang.s("الصحيحة:"), 12, P.muted, false));
                TextView ok = Ui.tv(this, mk.correct, 14, P.green, true);
                LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                olp.setMarginStart(Ui.dp(this, 8));
                ok.setLayoutParams(olp);
                r2.addView(ok);
                card.addView(r2);
                body.addView(card);
                body.addView(Ui.gap(this, 8));
            }
            body.addView(Ui.gap(this, 8));
        }

        if (!mistakes.isEmpty()) {
            TextView review = Ui.button(this, P, Lang.s("راجع الأخطاء"), P.primary, P.onPrimary, 15);
            review.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Store st = Store.get(QuizActivity.this);
                    for (Mistake mk : mistakes) st.addToReview(mk.itemId);
                    open(ReviewActivity.class);
                }
            });
            body.addView(review);
            body.addView(Ui.gap(this, 10));
        }

        TextView home = Ui.button(this, P, Lang.s("العودة للرئيسية"), P.scene ? 0xFFFFFFFF : P.surface,
                P.scene ? P.lightInk : P.ink, 15);
        home.setBackground(Ui.ripple(this, Ui.rr(this, P.scene ? 0xFFFFFFFF : P.surface, 16),
                Ui.alpha(0xFF000000, 0.08f)));
        home.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        body.addView(home);
        body.addView(Ui.gap(this, 6));

        TextView again = Ui.tv(this, Lang.s("اختبار جديد"), 13, P.primary, true);
        again.setGravity(Gravity.CENTER);
        again.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        again.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startQuiz(); }
        });
        body.addView(again);
    }

    private void emptyState() {
        LinearLayout card = Ui.card(this, P, 24, true);
        card.setGravity(Gravity.CENTER);
        card.addView(Ui.icon(this, R.drawable.ic_star, 40, P.gold));
        TextView t = Ui.tv(this, "vocab".equals(mode) ? Lang.s("أضف كلمات إلى المراجعة أولا") : Lang.s("تحتاج 4 عناصر متعلمة على الأقل"), 17, P.ink, true);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(this, 10);
        t.setLayoutParams(tlp);
        card.addView(t);
        TextView sub = Ui.tv(this, "vocab".equals(mode)
                ? Lang.s("من شاشة المفردات اضغط «أضف المجموعة إلى المراجعة»، ثم عد للاختبار.")
                : Lang.s("راجع بضع بطاقات أو أضف مجموعة مفردات، ثم عد للاختبار."), 13, P.muted, false);
        sub.setGravity(Gravity.CENTER);
        card.addView(sub);
        body.addView(card);
        body.addView(Ui.gap(this, 14));

        TextView go = Ui.button(this, P, "vocab".equals(mode) ? Lang.s("المفردات") : Lang.s("المراجعة"), P.primary, P.onPrimary, 15);
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if ("vocab".equals(mode)) open(VocabActivity.class);
                else open(ReviewActivity.class);
            }
        });
        body.addView(go);
    }
}
