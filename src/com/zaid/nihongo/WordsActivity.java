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
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One level of words (or every word), grouped into sections by kind (nouns, verbs, adjectives,
 * expressions and adverbs, then the smaller kinds), 40 rows at a time so thousands of words
 * never turn into thousands of views. The search box filters across everything in the screen.
 */
public class WordsActivity extends BaseActivity {

    private static final int PAGE = 40;

    private String groupId = "all";
    private String topicId = "";
    private String title = "الكلمات";
    private Tts tts;

    private List<Word> source = new ArrayList<Word>();
    /** Rows to draw: a String is a section header, a Word is a word. */
    private final List<Object> rows = new ArrayList<Object>();
    private final Map<String, Integer> kindCounts = new LinkedHashMap<String, Integer>();
    private LinearLayout listBox;
    private LinearLayout footer;
    private TextView countLine;
    private String query = "";
    private int shown = 0;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Runnable pendingFilter;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String g = getIntent().getStringExtra("group");
        if (g != null && !g.isEmpty()) groupId = g;
        String t = getIntent().getStringExtra("topic");
        if (t != null && !t.isEmpty()) topicId = t;
        if (!topicId.isEmpty()) title = topicId;
        else title = "all".equals(groupId) ? Lang.s("كل الكلمات") : Data.groupName(groupId);
        tts = new Tts(this);
        render();
    }

    @Override
    protected void onDestroy() {
        if (pendingFilter != null) ui.removeCallbacks(pendingFilter);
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
        topBar(title, 1);
        LinearLayout body = scrollBody();

        if (!topicId.isEmpty()) source = Data.wordsOfTopic(topicId);
        else source = "all".equals(groupId) ? new ArrayList<Word>(Data.words()) : Data.wordsOf(groupId);

        final EditText search = new EditText(this);
        search.setHint("ابحث باليابانية أو الكانا أو المعنى");
        search.setHintTextColor(P.muted);
        search.setTextColor(P.ink);
        search.setTextSize(13);
        search.setSingleLine(true);
        search.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        search.setBackground(Ui.rr(this, P.scene ? 0x1FFFFFFF : P.surface, 14));
        search.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        search.setTextDirection(View.TEXT_DIRECTION_RTL);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable e) { scheduleFilter(e.toString()); }
        });
        body.addView(search);
        body.addView(Ui.gap(this, 10));

        countLine = Ui.tv(this, "", 11, P.muted, false);
        body.addView(countLine);
        body.addView(Ui.gap(this, 8));

        listBox = Ui.column(this);
        body.addView(listBox);

        footer = Ui.column(this);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.topMargin = Ui.dp(this, 10);
        footer.setLayoutParams(flp);
        body.addView(footer);

        applyFilter("");
    }

    private void scheduleFilter(final String q) {
        if (pendingFilter != null) ui.removeCallbacks(pendingFilter);
        pendingFilter = new Runnable() {
            public void run() { applyFilter(q); }
        };
        ui.postDelayed(pendingFilter, 220);
    }

    private void applyFilter(String q) {
        query = q == null ? "" : q.trim();
        rows.clear();
        kindCounts.clear();
        listBox.removeAllViews();
        footer.removeAllViews();
        shown = 0;

        List<Word> matches = new ArrayList<Word>();
        for (Word w : source) if (matchesQuery(w)) matches.add(w);

        Collections.sort(matches, new Comparator<Word>() {
            public int compare(Word a, Word b) {
                int ka = sectionOrder(a), kb = sectionOrder(b);
                if (ka != kb) return ka - kb;
                String ra = a.readingJa.isEmpty() ? a.romaji : a.readingJa;
                String rb = b.readingJa.isEmpty() ? b.romaji : b.readingJa;
                int c = ra.compareTo(rb);
                return c != 0 ? c : a.japanese.compareTo(b.japanese);
            }
        });

        for (Word w : matches) {
            Integer n = kindCounts.get(sectionOf(w));
            kindCounts.put(sectionOf(w), n == null ? 1 : n + 1);
        }
        String last = null;
        for (Word w : matches) {
            String sec = sectionOf(w);
            if (!sec.equals(last)) {
                rows.add(sec);
                last = sec;
            }
            rows.add(w);
        }

        countLine.setText(source.isEmpty()
                ? Lang.s("لا كلمات في هذه المجموعة")
                : (query.isEmpty() ? source.size() + Lang.s(" كلمة") + "   •   " + kindCounts.size()
                        + Lang.s(" أقسام")
                        : matches.size() + Lang.s(" نتيجة من ") + source.size()));
        renderNextPage();
    }

    /** Inside a topic the sections are the levels; inside a level they are the topics. */
    private String sectionOf(Word w) {
        return topicId.isEmpty() ? w.topic : (w.level.isEmpty() ? "—" : w.level.toUpperCase());
    }

    private int sectionOrder(Word w) {
        return topicId.isEmpty() ? Word.topicOrder(w.topic) : levelOrder(w.level);
    }

    private int levelOrder(String level) {
        if (level == null || level.length() != 2) return 50;
        char c = level.toLowerCase().charAt(1);
        return Character.isDigit(c) ? c - '0' : 50;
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
        footer.removeAllViews();
        int added = 0;
        while (shown < rows.size() && added < PAGE) {
            Object row = rows.get(shown++);
            if (row instanceof String) listBox.addView(sectionHeader((String) row));
            else listBox.addView(row((Word) row));
            added++;
        }
        int rest = rows.size() - shown;
        if (rest <= 0) return;
        TextView more = Ui.button(this, P, Lang.s("المزيد (") + rest + ")", P.surfaceAlt, P.primary, 13);
        more.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { renderNextPage(); }
        });
        footer.addView(more);
    }

    private LinearLayout sectionHeader(String kind) {
        Integer n = kindCounts.get(kind);
        LinearLayout box = Ui.row(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(this, 10);
        blp.bottomMargin = Ui.dp(this, 6);
        box.setLayoutParams(blp);

        TextView t = Ui.tv(this, kind, 14, P.ink, true);
        t.setShadowLayer(6f, 0f, 1f, 0x66000000);
        box.addView(t);
        TextView c = Ui.pill(this, P, String.valueOf(n == null ? 0 : n),
                P.scene ? 0x26FFFFFF : P.chipBg, P.scene ? 0xE6FFFFFF : P.primary, 11);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.setMarginStart(Ui.dp(this, 8));
        c.setLayoutParams(clp);
        box.addView(c);
        return box;
    }

    private LinearLayout row(final Word w) {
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
        if (!w.pos.isEmpty()) tags.append(tags.length() > 0 ? "  •  " : "").append(w.pos);
        if (tags.length() > 0) wt.addView(Ui.tv(this, tags.toString(), 10, P.muted, false));
        row.addView(wt);

        View sp = Ui.iconButton(this, P, R.drawable.ic_speaker, 16, P.ink,
                P.scene ? 0x26FFFFFF : P.surfaceAlt);
        sp.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { tts.speakText(w.ttsJa); }
        });
        row.addView(sp);
        card.addView(row);

        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String src = w.source.isEmpty() ? "—" : w.source;
                String body = w.japanese
                        + (w.readingJa.isEmpty() ? "" : "\n" + w.readingJa)
                        + (w.romaji.isEmpty() ? "" : "  •  " + w.romaji)
                        + (w.readingAr.isEmpty() ? "" : "\n" + w.readingAr)
                        + "\n\n" + w.meaningAr
                        + (w.meaningEn.isEmpty() ? "" : "\n" + w.meaningEn)
                        + (w.pos.isEmpty() ? "" : "\n\n" + w.pos)
                        + "\n" + Lang.s("المصدر: ") + src;
                info(w.japanese, body);
            }
        });
        return card;
    }
}
