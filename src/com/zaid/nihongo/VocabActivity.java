package com.zaid.nihongo;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * المفردات: a search field pinned above the scroll area, then either the topic/level cards or the
 * search results. Typing filters every stored word by Japanese, kana, romaji, Arabic meaning,
 * English meaning, part of speech or topic, in both the topic and the level view.
 */
public class VocabActivity extends BaseActivity {

    private static final int PAGE = 40;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private int waitTicks = 0;
    private boolean byTopic = true;

    private String query = "";
    private EditText search;
    private boolean searchHadFocus = false;
    private LinearLayout resultsBox;
    private LinearLayout resultsFooter;
    private TextView countLine;
    private final List<Word> matches = new ArrayList<Word>();
    private int shown = 0;
    private Runnable pendingSearch;

    private final Runnable retryBuild = new Runnable() {
        public void run() { render(); }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        waitTicks = 0;
        render();
    }

    @Override
    protected void onDestroy() {
        if (pendingSearch != null) ui.removeCallbacks(pendingSearch);
        ui.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void render() {
        try {
            buildScreen();
        } catch (Throwable t) {
            showError(t, retryBuild);
        }
    }

    private void buildScreen() {
        root.removeAllViews();
        setScene(R.drawable.bg_night_plain, R.drawable.bg_light_plain);
        topBar(Lang.s("المفردات"), 1, R.drawable.ic_import, new View.OnClickListener() {
            public void onClick(View v) { open(ImportActivity.class); }
        });
        addSearchField();
        LinearLayout body = scrollBody();
        fillBody(body);
    }

    // ------------------------------------------------------------- search field

    private void addSearchField() {
        searchHadFocus = search != null && search.hasFocus();
        search = new EditText(this);
        search.setHint(Lang.s("ابحث: ياباني، كانا، روماجي أو المعنى"));
        search.setHintTextColor(P.muted);
        search.setTextColor(P.ink);
        search.setTextSize(14);
        search.setSingleLine(true);
        search.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        search.setTextDirection(View.TEXT_DIRECTION_RTL);
        search.setBackground(Ui.rr(this, P.scene ? 0x1FFFFFFF : P.surface, 14));
        search.setPadding(Ui.dp(this, 14), Ui.dp(this, 11), Ui.dp(this, 14), Ui.dp(this, 11));
        if (!query.isEmpty()) {
            search.setText(query);
            search.setSelection(query.length());
        }
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable e) { scheduleSearch(e.toString()); }
        });

        LinearLayout holder = Ui.column(this);
        holder.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 8));
        holder.addView(search, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(holder);
        if (searchHadFocus) {
            search.requestFocus();
            search.setSelection(search.getText().length());
        }
    }

    private void scheduleSearch(final String q) {
        if (pendingSearch != null) ui.removeCallbacks(pendingSearch);
        pendingSearch = new Runnable() {
            public void run() {
                query = q == null ? "" : q.trim();
                if (body != null && body.getParent() != null) fillBody(body);
            }
        };
        ui.postDelayed(pendingSearch, 220);
    }

    // ------------------------------------------------------------- body

    private void fillBody(LinearLayout body) {
        body.removeAllViews();
        if (!query.isEmpty()) {
            fillResults(body);
            return;
        }
        Store s = Store.get(this);

        if (!Data.userWordsReady) {
            LinearLayout loading = Ui.card(this, P, 20, true);
            loading.addView(Ui.tv(this, Lang.s("جارٍ تجهيز المفردات..."), 15, P.ink, true));
            loading.addView(Ui.tv(this, Data.wordCount() + Lang.s(" كلمة حتى الآن"), 12, P.muted, false));
            body.addView(loading);
            body.addView(Ui.gap(this, 12));
            if (waitTicks++ < 40) {
                ui.postDelayed(new Runnable() {
                    public void run() { if (!isFinishing()) render(); }
                }, 350);
            }
            return;
        }

        int total = Data.wordCount();
        int learned = s.countWords(null, 1);
        LinearLayout head = Ui.card(this, P, 20, true);
        LinearLayout hr = Ui.row(this);
        hr.addView(Ui.icon(this, R.drawable.ic_book, 24, P.primary));
        LinearLayout ht = Ui.column(this);
        LinearLayout.LayoutParams htlp = Ui.lpW(1f);
        htlp.setMarginStart(Ui.dp(this, 10));
        ht.setLayoutParams(htlp);
        ht.addView(Ui.tv(this, total + Lang.s(" كلمة"), 16, P.ink, true));
        ht.addView(Ui.tv(this, Lang.s("محفوظ ") + learned + Lang.s(" من ") + total, 12, P.muted, false));
        hr.addView(ht);
        head.addView(hr);
        BarView bar = new BarView(this, P.divider, P.primary);
        bar.setFraction(total == 0 ? 0 : (float) learned / total);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 7));
        blp.topMargin = Ui.dp(this, 12);
        bar.setLayoutParams(blp);
        head.addView(bar);
        body.addView(head);
        body.addView(Ui.gap(this, 12));

        LinearLayout toggle = Ui.row(this);
        TextView tTopic = segButton(Lang.s("حسب الموضوع"), byTopic, new View.OnClickListener() {
            public void onClick(View v) { byTopic = true; render(); }
        });
        tTopic.setLayoutParams(halfLp(true));
        TextView tLevel = segButton(Lang.s("حسب المستوى"), !byTopic, new View.OnClickListener() {
            public void onClick(View v) { byTopic = false; render(); }
        });
        tLevel.setLayoutParams(halfLp(false));
        toggle.addView(tTopic);
        toggle.addView(tLevel);
        body.addView(toggle);
        body.addView(Ui.gap(this, 12));

        TextView all = Ui.button(this, P, Lang.s("عرض كل الكلمات"), P.surfaceAlt, P.primary, 14);
        all.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openGroup("all"); }
        });
        body.addView(all);
        body.addView(Ui.gap(this, 14));

        if (byTopic) {
            List<String> topics = Data.topics();
            if (topics.isEmpty()) {
                emptyState(body);
                return;
            }
            for (String t : topics) {
                body.addView(topicCard(t, s));
                body.addView(Ui.gap(this, 12));
            }
            TextView note2 = Ui.tv(this, "التصنيف مبني على حقول JMdict وعلى مجموعات محددة عدّها المصدر. ما لم يصنفه مصدر يبقى في «غير مصنف».", 10, P.muted, false);
            body.addView(note2);
            return;
        }

        List<Group> groups = Data.groups();
        if (groups.isEmpty() || total == 0) {
            LinearLayout empty = Ui.card(this, P, 20, true);
            empty.addView(Ui.tv(this, Lang.s("لا مفردات بعد"), 15, P.ink, true));
            empty.addView(Ui.tv(this, Lang.s("لم تُحمَّل مفردات على هذا الجهاز. أعد المحاولة، أو استورد ملفا."), 12, P.muted, false));
            body.addView(empty);
            body.addView(Ui.gap(this, 12));
            TextView retry = Ui.button(this, P, Lang.s("أعد المحاولة"), P.primary, P.onPrimary, 14);
            retry.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { render(); }
            });
            body.addView(retry);
            body.addView(Ui.gap(this, 10));
            TextView imp = Ui.button(this, P, Lang.s("استيراد المفردات"), P.surfaceAlt, P.primary, 14);
            imp.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { open(ImportActivity.class); }
            });
            body.addView(imp);
            return;
        }

        for (Group g : groups) {
            body.addView(groupCard(g, s));
            body.addView(Ui.gap(this, 12));
        }

        TextView note = Ui.tv(this, Lang.s("كل كلمة فيها حقل «المصدر». الكلمات التجريبية مصدرها «تجريبي - يحتاج مراجعة»، فاستبدلها بكلماتك من شاشة الاستيراد."), 11, P.muted, false);
        body.addView(note);
    }

    // ------------------------------------------------------------- results

    private void fillResults(LinearLayout body) {
        List<Word> all = Data.words();
        matches.clear();
        for (Word w : all) if (matchesQuery(w)) matches.add(w);
        shown = 0;

        countLine = Ui.tv(this, matches.size() + Lang.s(" نتيجة من ") + all.size(), 11, P.muted, false);
        body.addView(countLine);
        body.addView(Ui.gap(this, 8));

        if (matches.isEmpty()) {
            LinearLayout empty = Ui.card(this, P, 20, true);
            empty.addView(Ui.tv(this, Lang.s("لا نتائج"), 15, P.ink, true));
            empty.addView(Ui.tv(this, Lang.s("لا كلمة مطابقة لـ«") + query + Lang.s("». جرّب يابانية أقل أو معنى عربيا."), 12, P.muted, false));
            body.addView(empty);
            return;
        }

        resultsBox = Ui.column(this);
        body.addView(resultsBox);
        resultsFooter = Ui.column(this);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.topMargin = Ui.dp(this, 10);
        resultsFooter.setLayoutParams(flp);
        body.addView(resultsFooter);
        renderNextPage();
    }

    private boolean matchesQuery(Word w) {
        if (query.isEmpty()) return true;
        String q = query.toLowerCase();
        return w.japanese.contains(query)
                || w.readingJa.contains(query)
                || w.readingAr.contains(query)
                || w.romaji.toLowerCase().contains(q)
                || w.meaningAr.contains(query)
                || w.meaningEn.toLowerCase().contains(q)
                || w.kind.contains(query)
                || w.topic.contains(query);
    }

    private void renderNextPage() {
        resultsFooter.removeAllViews();
        int added = 0;
        while (shown < matches.size() && added < PAGE) {
            resultsBox.addView(resultRow(matches.get(shown++)));
            added++;
        }
        int rest = matches.size() - shown;
        if (rest <= 0) return;
        TextView more = Ui.button(this, P, Lang.s("المزيد (") + rest + ")", P.surfaceAlt, P.primary, 13);
        more.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { renderNextPage(); }
        });
        resultsFooter.addView(more);
    }

    private LinearLayout resultRow(final Word w) {
        LinearLayout card = Ui.card(this, P, 14, false);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(this, 8);
        card.setLayoutParams(clp);

        LinearLayout row = Ui.row(this);
        LinearLayout wt = Ui.column(this);
        wt.setLayoutParams(Ui.lpW(1f));
        wt.addView(Ui.jp(this, w.japanese, 21, P.ink));
        String main = w.reading();
        String sub = w.readingSub();
        if (!main.isEmpty()) wt.addView(Ui.tv(this, main, 13, P.primary, true));
        if (!sub.isEmpty()) wt.addView(Ui.tv(this, sub, 11, P.muted, false));
        wt.addView(Ui.tv(this, w.meaningAr, 13, P.ink, false));
        StringBuilder tags = new StringBuilder();
        if (!w.level.isEmpty()) tags.append(w.level.toUpperCase());
        if (!w.topic.isEmpty()) tags.append(tags.length() > 0 ? "  •  " : "").append(w.topic);
        if (tags.length() > 0) wt.addView(Ui.tv(this, tags.toString(), 10, P.muted, false));
        row.addView(wt);
        card.addView(row);

        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String src = w.source.isEmpty() ? "—" : w.source;
                String text = w.japanese
                        + (w.readingJa.isEmpty() ? "" : "\n" + w.readingJa)
                        + (w.romaji.isEmpty() ? "" : "  •  " + w.romaji)
                        + (w.readingAr.isEmpty() ? "" : "\n" + w.readingAr)
                        + "\n\n" + w.meaningAr
                        + (w.meaningEn.isEmpty() ? "" : "\n" + w.meaningEn)
                        + (w.pos.isEmpty() ? "" : "\n\n" + w.pos)
                        + "\n" + Lang.s("المصدر: ") + src;
                info(w.japanese, text);
            }
        });
        return card;
    }

    // ------------------------------------------------------------- cards

    private LinearLayout.LayoutParams halfLp(boolean first) {
        LinearLayout.LayoutParams lp = Ui.lpW(1f);
        if (first) lp.setMarginEnd(Ui.dp(this, 5));
        else lp.setMarginStart(Ui.dp(this, 5));
        return lp;
    }

    private TextView segButton(String label, boolean active, View.OnClickListener l) {
        int bg = P.scene ? (active ? 0xFF17255E : 0x26FFFFFF) : (active ? P.primary : P.surfaceAlt);
        TextView t = Ui.tv(this, label, 13, active ? 0xFFFFFFFF : (P.scene ? 0xE6FFFFFF : P.ink), true);
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(Ui.dp(this, 8), Ui.dp(this, 11), Ui.dp(this, 8), Ui.dp(this, 11));
        t.setBackground(Ui.ripple(this, Ui.rr(this, bg, 14), Ui.alpha(0xFFFFFFFF, 0.10f)));
        t.setOnClickListener(l);
        return t;
    }

    private void emptyState(LinearLayout body) {
        LinearLayout empty = Ui.card(this, P, 20, true);
        empty.addView(Ui.tv(this, Lang.s("لا مفردات بعد"), 15, P.ink, true));
        empty.addView(Ui.tv(this, Lang.s("لم تُحمَّل مفردات على هذا الجهاز. أعد المحاولة، أو استورد ملفا."), 12, P.muted, false));
        body.addView(empty);
    }

    private LinearLayout topicCard(final String topic, Store s) {
        LinearLayout card = Ui.card(this, P, 20, true);
        List<Word> words = Data.wordsOfTopic(topic);
        int total = words.size();
        int learned = 0;
        for (Word w : words) if (s.learned(w.id)) learned++;

        LinearLayout head = Ui.row(this);
        LinearLayout texts = Ui.column(this);
        texts.setLayoutParams(Ui.lpW(1f));
        texts.addView(Ui.tv(this, topic, 16, P.ink, true));
        texts.addView(Ui.tv(this, total + " كلمة   •   محفوظ " + learned, 11, P.muted, false));
        head.addView(texts);
        View go = Ui.iconButton(this, P, R.drawable.ic_back, 16, P.ink, P.surfaceAlt);
        go.setScaleX(-1f);
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openTopic(topic); }
        });
        head.addView(go);
        card.addView(head);

        BarView bar = new BarView(this, P.divider, P.primary);
        bar.setFraction(total == 0 ? 0 : (float) learned / total);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 6));
        blp.topMargin = Ui.dp(this, 10);
        bar.setLayoutParams(blp);
        card.addView(bar);

        LinearLayout row = Ui.row(this);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 12);
        row.setLayoutParams(rlp);
        TextView view = Ui.button(this, P, Lang.s("عرض الكلمات"), P.primary, P.onPrimary, 13);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        vlp.weight = 1f;
        view.setLayoutParams(vlp);
        view.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openTopic(topic); }
        });
        row.addView(view);
        TextView add = Ui.button(this, P, Lang.s("أضف للمراجعة"), P.surfaceAlt, P.primary, 13);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.weight = 1f;
        alp.setMarginStart(Ui.dp(this, 8));
        add.setLayoutParams(alp);
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { addTopic(topic); }
        });
        row.addView(add);
        card.addView(row);
        return card;
    }

    private void openTopic(String topic) {
        open(WordsActivity.class, "topic", topic);
    }

    private void addTopic(final String topic) {
        final int n = Data.wordsOfTopic(topic).size();
        if (n == 0) return;
        confirm("أضف «" + topic + "» للمراجعة",
                n + Lang.s(" كلمة في قائمة المراجعة الآن. هل تريد المتابعة؟"), "أضف", new Runnable() {
                    public void run() {
                        List<String> ids = new ArrayList<String>();
                        for (Word w : Data.wordsOfTopic(topic)) ids.add(w.id);
                        int added = Store.get(VocabActivity.this).addToReviewBatch(ids);
                        info("تم", "أُضيفت " + added + " كلمة إلى المراجعة.");
                    }
                });
    }

    private LinearLayout groupCard(final Group g, Store s) {
        LinearLayout card = Ui.card(this, P, 20, true);
        List<Word> words = Data.wordsOf(g.id);
        int total = words.size();
        int learned = 0;
        for (Word w : words) if (s.learned(w.id)) learned++;

        LinearLayout head = Ui.row(this);
        LinearLayout texts = Ui.column(this);
        texts.setLayoutParams(Ui.lpW(1f));
        texts.addView(Ui.tv(this, g.ar, 16, P.ink, true));
        texts.addView(Ui.tv(this, total + (total == 1 ? Lang.s(" كلمة") : Lang.s(" كلمة")) + Lang.s("   •   محفوظ ") + learned, 12, P.muted, false));
        head.addView(texts);
        View go = Ui.iconButton(this, P, R.drawable.ic_back, 16, P.ink, P.surfaceAlt);
        go.setScaleX(-1f);
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openGroup(g.id); }
        });
        head.addView(go);
        card.addView(head);

        BarView bar = new BarView(this, P.divider, P.primary);
        bar.setFraction(total == 0 ? 0 : (float) learned / total);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 6));
        blp.topMargin = Ui.dp(this, 10);
        bar.setLayoutParams(blp);
        card.addView(bar);

        if (total == 0) {
            TextView empty = Ui.tv(this, Lang.s("لا كلمات في هذه المجموعة بعد. استورد ملفا من زر الاستيراد أعلى الشاشة."), 12, P.muted, false);
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            elp.topMargin = Ui.dp(this, 12);
            empty.setLayoutParams(elp);
            card.addView(empty);
            return card;
        }

        LinearLayout row = Ui.row(this);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 12);
        row.setLayoutParams(rlp);

        TextView view = Ui.button(this, P, Lang.s("عرض الكلمات"), P.primary, P.onPrimary, 13);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        vlp.weight = 1f;
        view.setLayoutParams(vlp);
        view.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openGroup(g.id); }
        });
        row.addView(view);

        TextView add = Ui.button(this, P, Lang.s("أضف للمراجعة"), P.surfaceAlt, P.primary, 13);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.weight = 1f;
        alp.setMarginStart(Ui.dp(this, 8));
        add.setLayoutParams(alp);
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { addGroup(g); }
        });
        row.addView(add);
        card.addView(row);
        return card;
    }

    private void openGroup(String id) {
        open(WordsActivity.class, "group", id);
    }

    private void addGroup(final Group g) {
        final int total = Data.wordsOf(g.id).size();
        if (total == 0) return;
        confirm(Lang.s("أضف «") + g.ar + Lang.s("» للمراجعة"),
                Lang.s("ستدخل ") + total + Lang.s(" كلمة في قائمة المراجعة الآن. هل تريد المتابعة؟"),
                Lang.s("أضف"), new Runnable() {
                    public void run() {
                        List<String> ids = new ArrayList<String>();
                        for (Word w : Data.wordsOf(g.id)) ids.add(w.id);
                        int n = Store.get(VocabActivity.this).addToReviewBatch(ids);
                        info(Lang.s("تم"), Lang.s("أُضيفت ") + n + (n == 1 ? Lang.s(" كلمة") : Lang.s(" كلمة")) + Lang.s(" من «") + g.ar + Lang.s("» إلى المراجعة."));
                    }
                });
    }
}
