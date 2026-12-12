package com.zaid.nihongo;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Sentence ordering drill: the meaning at the top, the words scattered as buttons, tap them in
 * order. A wrong answer is recorded as a mistake, so the sentence turns up in the weak-points
 * quiz like any other item.
 */
public class OrderActivity extends BaseActivity {

    private final List<Sentence> queue = new ArrayList<Sentence>();
    private final List<String> answer = new ArrayList<String>();
    private int index = 0;
    private boolean checked = false;

    private LinearLayout answerBox;
    private LinearLayout bankBox;
    private LinearLayout feedback;
    private TextView counter;
    private TextView meaning;
    private BarView progress;
    private TextView checkButton;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    private void build() {
        try {
            buildInner();
        } catch (Throwable t) {
            showError(t, retryBuild);
        }
    }

    private void buildInner() {
        queue.clear();
        List<Sentence> all = new ArrayList<Sentence>();
        String group = getIntent().getStringExtra("group");
        if (group != null && !group.isEmpty()) all.addAll(Content.of(group));
        else all.addAll(Content.sentences());
        // a one-word greeting cannot be put in order
        for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).words.length < 2) all.remove(i);
        Collections.shuffle(all, new Random());
        int n = Math.min(10, all.size());
        for (int i = 0; i < n; i++) queue.add(all.get(i));
        index = 0;
        render();
    }

    private void render() {
        try {
            renderInner();
        } catch (Throwable t) {
            showError(t, retryBuild);
        }
    }

    private final Runnable retryBuild = new Runnable() {
        public void run() { build(); }
    };

    private void renderInner() {
        root.removeAllViews();
        setScene(R.drawable.bg_night_quiz, R.drawable.bg_light_quiz);
        topBar("ترتيب الجملة", 1);
        LinearLayout body = scrollBody();

        if (queue.isEmpty()) {
            LinearLayout card = Ui.card(this, P, 20, true);
            card.addView(Ui.tv(this, "لا جمل للتمرين بعد.", 15, P.ink, true));
            body.addView(card);
            return;
        }
        if (index >= queue.size()) {
            finished(body);
            return;
        }

        final Sentence s = queue.get(index);
        answer.clear();
        checked = false;

        counter = Ui.tv(this, (index + 1) + " / " + queue.size(), 13, P.muted, false);
        counter.setGravity(Gravity.CENTER);
        body.addView(counter);

        progress = new BarView(this, P.divider, P.primary);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 5));
        plp.topMargin = Ui.dp(this, 6);
        progress.setLayoutParams(plp);
        progress.setFraction((float) index / queue.size());
        body.addView(progress);
        body.addView(Ui.gap(this, 14));

        LinearLayout prompt = Ui.card(this, P, 20, true);
        prompt.addView(Ui.tv(this, "رتّب الكلمات لتكوين الجملة التي معناها:", 11, P.muted, false));
        meaning = Ui.tv(this, s.meaningAr, 17, P.ink, true);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = Ui.dp(this, 8);
        meaning.setLayoutParams(mlp);
        prompt.addView(meaning);
        body.addView(prompt);
        body.addView(Ui.gap(this, 12));

        answerBox = Ui.row(this);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        answerBox.setLayoutParams(alp);
        body.addView(answerBox);

        body.addView(Ui.gap(this, 10));

        bankBox = Ui.row(this);
        body.addView(bankBox);

        final TextView check = Ui.button(this, P, "تحقق", P.primary, P.onPrimary, 15);
        LinearLayout.LayoutParams chlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        chlp.topMargin = Ui.dp(this, 12);
        check.setLayoutParams(chlp);
        check.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { check(s); }
        });
        body.addView(check);
        checkButton = check;

        feedback = Ui.column(this);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.topMargin = Ui.dp(this, 12);
        feedback.setLayoutParams(flp);
        body.addView(feedback);

        redrawWords(s);
    }

    private void redrawWords(final Sentence s) {
        answerBox.removeAllViews();
        bankBox.removeAllViews();

        for (int i = 0; i < answer.size(); i++) {
            final int pos = i;
            TextView chip = chipView(answer.get(i), P.primary, 0xFFFFFFFF);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (checked) return;
                    answer.remove(pos);
                    redrawWords(s);
                }
            });
            answerBox.addView(chip);
        }

        List<String> remaining = new ArrayList<String>();
        for (String w : s.words) remaining.add(w);
        for (String used : answer) remaining.remove(used);
        for (final String w : remaining) {
            TextView chip = chipView(w, P.scene ? 0xCC17255E : P.surfaceAlt,
                    P.scene ? 0xFFFFFFFF : P.ink);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (checked) return;
                    answer.add(w);
                    redrawWords(s);
                }
            });
            bankBox.addView(chip);
        }
    }

    private TextView chipView(String label, int bg, int fg) {
        TextView t = Ui.tv(this, label, 15, fg, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
        t.setBackground(Ui.ripple(this, Ui.rr(this, bg, 12), Ui.alpha(0xFFFFFFFF, 0.12f)));
        t.setClickable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Ui.dp(this, 6));
        lp.bottomMargin = Ui.dp(this, 6);
        t.setLayoutParams(lp);
        return t;
    }

    private void check(final Sentence s) {
        if (checked) return;
        checked = true;
        StringBuilder mine = new StringBuilder();
        for (String w : answer) mine.append(w);
        StringBuilder right = new StringBuilder();
        for (String w : s.words) right.append(w);
        boolean ok = mine.toString().equals(right.toString()) && !answer.isEmpty();

        Store st = Store.get(this);
        feedback.removeAllViews();
        if (checkButton != null) {
            checkButton.setEnabled(false);
            checkButton.setAlpha(0.5f);
        }
        if (ok) {
            st.bumpRight(s.id);
            LinearLayout banner = Ui.card(this, P, 14, false);
            banner.setBackground(Ui.rr(this, P.green, 14));
            banner.addView(Ui.tv(this, "إجابة صحيحة! أحسنت!", 13, 0xFFFFFFFF, true));
            feedback.addView(banner);
            st.addToReview(s.id);
        } else {
            st.bumpWrong(s.id);
            LinearLayout banner = Ui.card(this, P, 14, false);
            banner.setBackground(Ui.rr(this, P.red, 14));
            banner.addView(Ui.tv(this, "ليست صحيحة. هذه هي الجملة الصحيحة:", 12, 0xFFFFFFFF, true));
            LinearLayout body = Ui.column(this);
            body.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
            body.addView(Ui.jp(this, s.japanese, 17, 0xFFFFFFFF));
            if (!s.readingAr.isEmpty()) body.addView(Ui.tv(this, s.readingAr, 11, Ui.alpha(0xFFFFFFFF, 0.9f), false));
            body.addView(Ui.tv(this, "إجابتي: " + mine, 11, Ui.alpha(0xFFFFFFFF, 0.85f), false));
            banner.addView(body);
            feedback.addView(banner);
            st.addToReview(s.id);
        }
        feedback.addView(Ui.gap(this, 10));

        TextView next = Ui.button(this, P, "التالي", P.primary, P.onPrimary, 15);
        next.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                index++;
                render();
            }
        });
        feedback.addView(next);
    }

    private void finished(LinearLayout body) {
        LinearLayout card = Ui.card(this, P, 20, true);
        card.setGravity(Gravity.CENTER);
        card.addView(Ui.icon(this, R.drawable.ic_check, 40, P.green));
        TextView t = Ui.tv(this, "انتهى التمرين", 18, P.ink, true);
        t.setGravity(Gravity.CENTER);
        card.addView(t);
        card.addView(Ui.tv(this, "الجمل التي أخطأت فيها دخلت المراجعة واختبار نقاط الضعف.", 12, P.muted, false));
        body.addView(card);
        body.addView(Ui.gap(this, 14));

        TextView again = Ui.button(this, P, "تمرين آخر", P.primary, P.onPrimary, 15);
        again.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { build(); }
        });
        body.addView(again);
    }
}
