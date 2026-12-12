package com.zaid.nihongo;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Calendar;
import java.util.Locale;

public class ProgressActivity extends BaseActivity {

    private int monthOffset = 0;
    private LinearLayout calendarBox;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        render();
    }

    private void render() {
        root.removeAllViews();
        setScene(R.drawable.bg_night_result, R.drawable.bg_light_result);
        topBar(Lang.s("التقدم"), 0);
        LinearLayout body = scrollBody();
        Store s = Store.get(this);

        // ---------------- calendar
        LinearLayout cal = Ui.card(this, P, 22, true);
        LinearLayout head = Ui.row(this);
        View prev = Ui.iconButton(this, P, R.drawable.ic_back, 16, P.ink, P.surfaceAlt);
        prev.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { monthOffset--; render(); }
        });
        prev.setScaleX(-1f);
        View next = Ui.iconButton(this, P, R.drawable.ic_back, 16, P.ink, P.surfaceAlt);
        next.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { if (monthOffset < 0) { monthOffset++; render(); } }
        });
        TextView month = Ui.tv(this, monthLabel(), 15, P.ink, true);
        month.setGravity(Gravity.CENTER);
        month.setLayoutParams(Ui.lpW(1f));
        head.addView(prev);
        head.addView(month);
        head.addView(next);
        cal.addView(head);
        cal.addView(Ui.gap(this, 10));

        calendarBox = Ui.column(this);
        buildCalendar(calendarBox, s);
        cal.addView(calendarBox);
        body.addView(cal);
        body.addView(Ui.gap(this, 12));

        // ---------------- stats
        LinearLayout stats = Ui.row(this);
        stats.addView(statCard(s.masteryPercent() + "%", Lang.s("نسبة الإتقان"), P.primary, R.drawable.ic_star),
                third(true, false));
        stats.addView(statCard(String.valueOf(s.streak()), Lang.s("أيام متتالية"), P.accent, R.drawable.ic_flame),
                third(false, true));
        stats.addView(statCard(String.valueOf(s.countWords(null, 1)), Lang.s("كلمات محفوظة"), P.gold, R.drawable.ic_book),
                third(false, false));
        body.addView(stats);
        body.addView(Ui.gap(this, 10));

        LinearLayout stats2 = Ui.row(this);
        stats2.addView(statCard(String.valueOf(s.countSentences(1)), Lang.s("جمل محفوظة"), P.purple, R.drawable.ic_book),
                third(true, false));
        stats2.addView(statCard(String.valueOf(Content.count()), Lang.s("إجمالي الجمل"), P.blue, R.drawable.ic_layers),
                third(false, false));
        body.addView(stats2);
        body.addView(stats);
        body.addView(Ui.gap(this, 12));

        // ---------------- weekly bars
        LinearLayout week = Ui.card(this, P, 22, true);
        week.addView(Ui.tv(this, Lang.s("مراجعة البطاقات هذا الأسبوع"), 14, P.ink, true));
        LinearLayout bars = Ui.row(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 96));
        blp.topMargin = Ui.dp(this, 12);
        bars.setLayoutParams(blp);
        bars.setGravity(Gravity.BOTTOM);

        long today = s.today();
        int[] counts = new int[7];
        int max = 1;
        for (int i = 0; i < 7; i++) {
            counts[i] = s.reviewsOn(today - 6 + i);
            if (counts[i] > max) max = counts[i];
        }
        String[] days = weekdayInitials();
        for (int i = 0; i < 7; i++) {
            LinearLayout col = Ui.column(this);
            col.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            col.setLayoutParams(Ui.lpW(1f));
            View bar = new View(this);
            int h = Math.max(Ui.dp(this, 4), Math.round(Ui.dp(this, 64) * counts[i] / (float) max));
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(Ui.dp(this, 18), h);
            bar.setLayoutParams(barLp);
            bar.setBackground(Ui.rr(this, counts[i] > 0 ? P.primary : P.divider, 6));
            col.addView(bar);
            TextView lbl = Ui.tv(this, days[i], 10, P.muted, false);
            lbl.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            llp.topMargin = Ui.dp(this, 6);
            lbl.setLayoutParams(llp);
            col.addView(lbl);
            bars.addView(col);
        }
        week.addView(bars);
        body.addView(week);
        body.addView(Ui.gap(this, 12));

        // ---------------- weak points
        LinearLayout weak = Ui.card(this, P, 22, true);
        weak.addView(Ui.tv(this, Lang.s("نقاط الضعف"), 14, P.ink, true));
        List<String> weakIds = s.weakIds(8);
        if (weakIds.isEmpty()) {
            TextView none = Ui.tv(this, Lang.s("لا نقاط ضعف مسجلة بعد. أخطاؤك في الاختبار تظهر هنا."), 11, P.muted, false);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            nlp.topMargin = Ui.dp(this, 8);
            none.setLayoutParams(nlp);
            weak.addView(none);
        } else {
            LinearLayout row = Ui.row(this);
            row.setPadding(0, Ui.dp(this, 10), 0, 0);
            int inRow = 0;
            for (final String id : weakIds) {
                Kana k = Data.byId(id);
                Word w = Data.wordById(id);
                String label = k != null ? k.ch : (w != null ? w.japanese : "");
                if (label.isEmpty()) continue;
                TextView chip = Ui.tv(this, label, k != null ? 16 : 13, P.ink, false);
                if (k != null) chip.setTypeface(Ui.serif == null
                        ? android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL)
                        : Ui.serif);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
                chip.setBackground(Ui.ripple(this, Ui.rr(this, P.surfaceAlt, 12), Ui.alpha(P.ink, 0.08f)));
                chip.setClickable(true);
                if (k != null) {
                    chip.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) { open(KanaDetailActivity.class, "kana", id); }
                    });
                } else if (w != null) {
                    chip.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {
                            Word word = Data.wordById(id);
                            if (word != null) {
                                info(word.japanese, word.reading() + "\n" + word.meaningAr
                                        + (word.source.isEmpty() ? "" : "\nالمصدر: " + word.source));
                            }
                        }
                    });
                }
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                clp.setMarginEnd(Ui.dp(this, 8));
                clp.bottomMargin = Ui.dp(this, 8);
                chip.setLayoutParams(clp);
                row.addView(chip);
                if (++inRow == 4) {
                    weak.addView(row);
                    row = Ui.row(this);
                    inRow = 0;
                }
            }
            if (inRow > 0) weak.addView(row);
        }
        body.addView(weak);
        body.addView(Ui.gap(this, 12));

        // ---------------- quiz history
        LinearLayout hist = Ui.card(this, P, 22, true);
        hist.addView(Ui.tv(this, Lang.s("نتائج الاختبارات"), 14, P.ink, true));
        org.json.JSONArray arr = s.quizHistory();
        if (arr.length() == 0) {
            TextView none = Ui.tv(this, Lang.s("لا اختبارات بعد"), 12, P.muted, false);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            nlp.topMargin = Ui.dp(this, 8);
            none.setLayoutParams(nlp);
            hist.addView(none);
        } else {
            for (int i = 0; i < arr.length() && i < 5; i++) {
                try {
                    org.json.JSONObject o = arr.getJSONObject(i);
                    LinearLayout row = Ui.row(this);
                    row.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
                    TextView v = Ui.tv(this, o.optInt("s") + Lang.s(" من ") + o.optInt("t"), 13, P.ink, true);
                    v.setLayoutParams(Ui.lpW(1f));
                    row.addView(v);
                    row.addView(Ui.tv(this, whenText(o.optLong("d")), 11, P.muted, false));
                    hist.addView(row);
                } catch (Exception ignored) {
                }
            }
        }
        body.addView(hist);

        TextView legend = Ui.tv(this, Lang.s("يُعد الحرف أو الكلمة محفوظا عندما تصبح مراجعته القادمة بعد 6 أيام أو أكثر."), 11, P.muted, false);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        llp.topMargin = Ui.dp(this, 12);
        legend.setLayoutParams(llp);
        body.addView(legend);

        bottomNav(3);
    }

    private LinearLayout.LayoutParams third(boolean first, boolean middle) {
        LinearLayout.LayoutParams lp = Ui.lpW(1f);
        if (first) lp.setMarginEnd(Ui.dp(this, 5));
        else if (middle) {
            lp.setMarginStart(Ui.dp(this, 5));
            lp.setMarginEnd(Ui.dp(this, 5));
        } else lp.setMarginStart(Ui.dp(this, 5));
        return lp;
    }

    private LinearLayout statCard(String value, String label, int color, int icon) {
        LinearLayout c = Ui.card(this, P, 18, true);
        c.setGravity(Gravity.CENTER);
        c.addView(Ui.icon(this, icon, 16, color));
        TextView v = Ui.tv(this, value, 18, color, true);
        v.setGravity(Gravity.CENTER);
        c.addView(v);
        TextView l = Ui.tv(this, label, 11, P.muted, false);
        l.setGravity(Gravity.CENTER);
        c.addView(l);
        return c;
    }

    private String monthLabel() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MONTH, monthOffset);
        return new SimpleDateFormat("MMMM yyyy", new Locale("ar")).format(cal.getTime());
    }

    private String[] weekdayInitials() {
        return Lang.weekdayInitials();
    }

    private void buildCalendar(LinearLayout box, Store s) {
        LinearLayout head = Ui.row(this);
        for (String d : weekdayInitials()) {
            TextView t = Ui.tv(this, d, 10, P.muted, true);
            t.setGravity(Gravity.CENTER);
            t.setLayoutParams(Ui.lpW(1f));
            head.addView(t);
        }
        box.addView(head);
        box.addView(Ui.gap(this, 4));

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MONTH, monthOffset);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        int firstCol = cal.get(Calendar.DAY_OF_WEEK) % 7;   // Saturday = 0
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        Calendar now = Calendar.getInstance();
        long today = s.today();
        int todayDom = now.get(Calendar.DAY_OF_MONTH);
        boolean currentMonth = monthOffset == 0;

        int col = 0;
        LinearLayout row = Ui.row(this);
        for (int i = 0; i < firstCol; i++) {
            row.addView(emptyCell(), cellLp());
            col++;
        }
        for (int d = 1; d <= daysInMonth; d++) {
            long epoch;
            if (currentMonth) {
                epoch = today - (todayDom - d);
            } else {
                Calendar c2 = Calendar.getInstance();
                c2.add(Calendar.MONTH, monthOffset);
                c2.set(Calendar.DAY_OF_MONTH, d);
                c2.set(Calendar.HOUR_OF_DAY, 12);
                c2.set(Calendar.MINUTE, 0);
                c2.set(Calendar.SECOND, 0);
                long millis = c2.getTimeInMillis();
                int off = java.util.TimeZone.getDefault().getOffset(millis);
                epoch = (millis + off) / 86400000L;
            }
            int count = s.reviewsOn(epoch);
            row.addView(dayCell(d, count, currentMonth && d == todayDom), cellLp());
            col++;
            if (col % 7 == 0) {
                box.addView(row);
                row = Ui.row(this);
            }
        }
        if (col % 7 != 0) {
            while (col % 7 != 0) {
                row.addView(emptyCell(), cellLp());
                col++;
            }
            box.addView(row);
        }
    }

    private LinearLayout.LayoutParams cellLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 30));
        lp.weight = 1f;
        lp.setMargins(Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2));
        return lp;
    }

    private View emptyCell() {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(this, 30)));
        return v;
    }

    private TextView dayCell(int day, int count, boolean isToday) {
        TextView t = Ui.tv(this, String.valueOf(day), 11, P.ink, false);
        t.setGravity(Gravity.CENTER);
        int bg;
        if (count <= 0) {
            bg = P.surfaceAlt;
            t.setTextColor(P.muted);
        } else if (count < 5) {
            bg = Ui.blend(P.surface, P.primary, 0.22f);
        } else if (count < 12) {
            bg = Ui.blend(P.surface, P.primary, 0.42f);
        } else if (count < 25) {
            bg = Ui.blend(P.surface, P.primary, 0.65f);
            t.setTextColor(0xFFFFFFFF);
        } else {
            bg = P.primary;
            t.setTextColor(0xFFFFFFFF);
        }
        t.setBackground(isToday ? Ui.rrStroke(this, bg, 10, P.orange, 2) : Ui.rr(this, bg, 10));
        return t;
    }

    private String whenText(long day) {
        long today = Store.get(this).today();
        if (day == today) return Lang.s("اليوم");
        if (day == today - 1) return Lang.s("أمس");
        long diff = today - day;
        if (diff > 0 && diff < 30) return Lang.s("قبل ") + diff + Lang.s(" أيام");
        return new SimpleDateFormat("d MMM", new Locale("ar")).format(new java.util.Date(day * 86400000L));
    }
}
