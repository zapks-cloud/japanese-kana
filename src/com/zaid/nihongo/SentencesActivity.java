package com.zaid.nihongo;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** The sentences screen: groups, each sentence with its reading and meaning, edit and review. */
public class SentencesActivity extends BaseActivity {

    private Tts tts;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        tts = new Tts(this);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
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
        topBar("الجمل", 1, R.drawable.ic_import, new View.OnClickListener() {
            public void onClick(View v) { open(ImportActivity.class); }
        });
        LinearLayout body = scrollBody();
        Store s = Store.get(this);

        if (!Content.ready) {
            LinearLayout card = Ui.card(this, P, 20, true);
            card.addView(Ui.tv(this, "جارٍ تجهيز الجمل...", 15, P.ink, true));
            body.addView(card);
            return;
        }

        int total = Content.count();
        int learned = s.countSentences(1);
        LinearLayout head = Ui.card(this, P, 20, true);
        head.addView(Ui.tv(this, total + " جملة", 16, P.ink, true));
        head.addView(Ui.tv(this, "محفوظ " + learned + " من " + total, 12, P.muted, false));
        body.addView(head);
        body.addView(Ui.gap(this, 10));

        TextView order = Ui.button(this, P, "تمرين ترتيب الجملة", P.purple, 0xFFFFFFFF, 14);
        order.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { open(OrderActivity.class); }
        });
        body.addView(order);
        body.addView(Ui.gap(this, 14));

        for (String g : Content.groups()) {
            body.addView(groupCard(g, s));
            body.addView(Ui.gap(this, 12));
        }

        TextView note = Ui.tv(this, "الجمل المضمّنة مصدرها «مضمّن - يحتاج مراجعة». اضغط «تعديل» لتصحيح النطق أو المعنى، ويُحفظ تصحيحك فوق البيانات ولا يضيع عند تحديث التطبيق.", 10, P.muted, false);
        body.addView(note);
    }

    private LinearLayout groupCard(final String group, Store s) {
        LinearLayout card = Ui.card(this, P, 20, true);
        List<Sentence> list = Content.of(group);
        int learned = 0;
        for (Sentence x : list) if (s.learned(x.id)) learned++;

        LinearLayout head = Ui.row(this);
        LinearLayout texts = Ui.column(this);
        texts.setLayoutParams(Ui.lpW(1f));
        texts.addView(Ui.tv(this, Content.groupName(group), 16, P.ink, true));
        texts.addView(Ui.tv(this, list.size() + " جملة   •   محفوظ " + learned, 11, P.muted, false));
        head.addView(texts);
        card.addView(head);

        BarView bar = new BarView(this, P.divider, P.primary);
        bar.setFraction(list.isEmpty() ? 0 : (float) learned / list.size());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 6));
        blp.topMargin = Ui.dp(this, 10);
        bar.setLayoutParams(blp);
        card.addView(bar);

        card.addView(Ui.gap(this, 10));
        for (final Sentence x : list) card.addView(sentenceRow(x));

        TextView add = Ui.button(this, P, "أضف المجموعة إلى المراجعة", P.surfaceAlt, P.primary, 13);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.topMargin = Ui.dp(this, 10);
        add.setLayoutParams(alp);
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                List<String> ids = new ArrayList<String>();
                for (Sentence x : Content.of(group)) ids.add(x.id);
                int n = Store.get(SentencesActivity.this).addToReviewBatch(ids);
                info("تم", "أُضيفت " + n + " جملة من «" + Content.groupName(group) + "» إلى المراجعة.");
            }
        });
        card.addView(add);
        return card;
    }

    private LinearLayout sentenceRow(final Sentence x) {
        LinearLayout box = Ui.column(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.bottomMargin = Ui.dp(this, 10);
        box.setLayoutParams(blp);

        LinearLayout top = Ui.row(this);
        LinearLayout texts = Ui.column(this);
        texts.setLayoutParams(Ui.lpW(1f));
        texts.addView(Ui.jp(this, x.japanese, 18, P.ink));
        if (!x.readingAr.isEmpty()) texts.addView(Ui.tv(this, x.readingAr, 12, P.primary, true));
        texts.addView(Ui.tv(this, x.meaningAr, 12, P.muted, false));
        top.addView(texts);

        View sp = Ui.iconButton(this, P, R.drawable.ic_speaker, 15, P.ink,
                P.scene ? 0x26FFFFFF : P.surfaceAlt);
        sp.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { tts.speakText(x.japanese); }
        });
        top.addView(sp);
        box.addView(top);

        LinearLayout actions = Ui.row(this);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.topMargin = Ui.dp(this, 6);
        actions.setLayoutParams(alp);

        TextView badge = Ui.pill(this, P, x.bundled ? "مضمّن" : "مستورد",
                x.bundled ? (P.scene ? 0x26FFFFFF : P.chipBg) : Ui.blend(P.green, 0xFFFFFFFF, 0.7f),
                x.bundled ? P.muted : P.green, 10);
        actions.addView(badge);

        TextView edit = Ui.tv(this, "تعديل", 11, P.primary, true);
        edit.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        edit.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { edit(x); }
        });
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        elp.setMarginStart(Ui.dp(this, 8));
        edit.setLayoutParams(elp);
        actions.addView(edit);

        actions.addView(Ui.spacer(this));
        TextView add = Ui.tv(this, "أضف إلى المراجعة", 11, P.primary, true);
        add.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Store.get(SentencesActivity.this).addToReview(x.id);
                info("تم", "أُضيفت الجملة إلى المراجعة.");
            }
        });
        actions.addView(add);
        box.addView(actions);
        return box;
    }

    private void edit(final Sentence x) {
        LinearLayout form = Ui.column(this);
        int pad = Ui.dp(this, 16);
        form.setPadding(pad, pad, pad, pad);

        form.addView(Ui.tv(this, x.japanese, 18, P.ink, true));
        form.addView(Ui.gap(this, 10));
        form.addView(Ui.tv(this, "النطق بالحروف العربية", 11, P.muted, false));
        final EditText reading = new EditText(this);
        reading.setText(x.readingAr);
        reading.setTextSize(13);
        reading.setTextDirection(View.TEXT_DIRECTION_RTL);
        form.addView(reading);
        form.addView(Ui.gap(this, 8));
        form.addView(Ui.tv(this, "المعنى بالعربية", 11, P.muted, false));
        final EditText meaning = new EditText(this);
        meaning.setText(x.meaningAr);
        meaning.setTextSize(13);
        meaning.setTextDirection(View.TEXT_DIRECTION_RTL);
        form.addView(meaning);

        new android.app.AlertDialog.Builder(dialogContext())
                .setTitle("تعديل الجملة")
                .setView(form)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("احفظ", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        Content.saveEdit(SentencesActivity.this, x.id,
                                reading.getText().toString(), meaning.getText().toString());
                        render();
                    }
                }).show();
    }
}
