package com.zaid.nihongo;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Local persistence: SM-2 card states, streak, quiz history, weakness counts, settings. */
public class Store {

    private static Store I;
    private final SharedPreferences p;
    private final Context ctx;
    /** Card states kept in memory, so counting a few thousand words does not re-parse them. */
    private final Map<String, int[]> CARDS = new HashMap<String, int[]>();
    private boolean cardsLoaded = false;

    private Store(Context c) {
        ctx = c.getApplicationContext();
        p = ctx.getSharedPreferences("nihongo", Context.MODE_PRIVATE);
    }

    public static Store get(Context c) {
        if (I == null) I = new Store(c.getApplicationContext());
        return I;
    }

    /** Local day index, so the streak flips at local midnight. */
    public long today() {
        long now = System.currentTimeMillis();
        int off = java.util.TimeZone.getDefault().getOffset(now);
        return (now + off) / 86400000L;
    }

    // ------------------------------------------------------------ cards
    /** Forgets the in-memory copy of the card states, so a restore is read back from disk. */
    public void clearCache() {
        cardsLoaded = false;
        CARDS.clear();
    }

    private void ensureCards() {
        if (cardsLoaded) return;
        cardsLoaded = true;
        try {
            for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
                String k = e.getKey();
                if (k == null || !k.startsWith("c_")) continue;
                Object v = e.getValue();
                if (!(v instanceof String)) continue;
                int[] c = parseCard((String) v);
                if (c != null) CARDS.put(k.substring(2), c);
            }
        } catch (Exception ignored) {
        }
    }

    private static int[] parseCard(String s) {
        if (s == null) return null;
        String[] parts = s.split(";");
        if (parts.length < 5) return null;
        try {
            return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1]),
                    Integer.parseInt(parts[2]), Integer.parseInt(parts[3]), Integer.parseInt(parts[4])};
        } catch (Exception e) {
            return null;
        }
    }

    private static String cardString(int[] s) {
        return s[0] + ";" + s[1] + ";" + s[2] + ";" + s[3] + ";" + s[4];
    }

    public int[] card(String id) {
        if (id == null) return null;
        ensureCards();
        return CARDS.get(id);
    }

    public void saveCard(String id, int[] s) {
        ensureCards();
        CARDS.put(id, s);
        p.edit().putString("c_" + id, cardString(s)).apply();
    }

    public boolean started(String id) { return card(id) != null; }

    public boolean learned(String id) {
        int[] s = card(id);
        return s != null && s[2] >= 6;
    }

    /** Puts an item in the review queue right now (used by "add to review"). */
    public void addToReview(String id) {
        int[] s = card(id);
        long t = today();
        if (s == null) saveCard(id, new int[]{0, 250, 0, (int) t, 0});
        else saveCard(id, new int[]{s[0], s[1], s[2], (int) t, s[4]});
    }

    /** Same as addToReview for many ids, in one write (a whole JLPT level can be thousands). */
    public int addToReviewBatch(List<String> ids) {
        if (ids == null || ids.isEmpty()) return 0;
        ensureCards();
        long t = today();
        SharedPreferences.Editor e = p.edit();
        int n = 0;
        for (String id : ids) {
            if (id == null || id.isEmpty()) continue;
            int[] s = CARDS.get(id);
            int[] out = s == null ? new int[]{0, 250, 0, (int) t, 0}
                    : new int[]{s[0], s[1], s[2], (int) t, s[4]};
            CARDS.put(id, out);
            e.putString("c_" + id, cardString(out));
            n++;
        }
        e.apply();
        return n;
    }

    // ------------------------------------------------------------ queues
    public int dueCount() {
        long t = today();
        int n = 0;
        for (Kana k : Data.all()) {
            int[] s = card(k.id);
            if (s != null && s[3] <= t) n++;
        }
        for (Word w : Data.words()) {
            int[] s = card(w.id);
            if (s != null && s[3] <= t) n++;
        }
        for (Sentence x : Content.sentences()) {
            int[] s = card(x.id);
            if (s != null && s[3] <= t) n++;
        }
        return n;
    }

    /** Sentences that are due today, newest first. */
    public List<Sentence> dueSentences() {
        long t = today();
        List<Sentence> out = new ArrayList<Sentence>();
        for (Sentence x : Content.sentences()) {
            int[] s = card(x.id);
            if (s != null && s[3] <= t) out.add(x);
        }
        Collections.shuffle(out, new Random());
        return out;
    }

    /** what: 0 total, 1 learned, 2 in progress, 3 new, for sentences. */
    public int countSentences(int what) {
        int n = 0;
        for (Sentence x : Content.sentences()) {
            if (what == 0) n++;
            else if (what == 1) { if (learned(x.id)) n++; }
            else if (what == 2) { if (started(x.id) && !learned(x.id)) n++; }
            else if (what == 3) { if (!started(x.id)) n++; }
        }
        return n;
    }

    public List<Kana> dueKana() {
        long t = today();
        List<Kana> out = new ArrayList<Kana>();
        for (Kana k : Data.all()) {
            int[] s = card(k.id);
            if (s != null && s[3] <= t) out.add(k);
        }
        Collections.shuffle(out, new Random());
        return out;
    }

    public List<Word> dueWords() {
        long t = today();
        List<Word> out = new ArrayList<Word>();
        for (Word w : Data.words()) {
            int[] s = card(w.id);
            if (s != null && s[3] <= t) out.add(w);
        }
        Collections.shuffle(out, new Random());
        return out;
    }

    public int newLeftToday() {
        int perDay = newPerDay();
        if (p.getLong("newDay", -1) != today()) return perDay;
        return Math.max(0, perDay - p.getInt("newCount", 0));
    }

    public List<Kana> newKana(int max) {
        int room = Math.min(max, newLeftToday());
        List<Kana> out = new ArrayList<Kana>();
        if (room <= 0) return out;
        for (Kana k : Data.all()) {
            if (card(k.id) == null) out.add(k);
            if (out.size() >= room) break;
        }
        return out;
    }

    public void markNewIntroduced(int n) {
        if (n <= 0) return;
        long t = today();
        if (p.getLong("newDay", -1) != t) {
            p.edit().putLong("newDay", t).putInt("newCount", n).apply();
        } else {
            p.edit().putInt("newCount", p.getInt("newCount", 0) + n).apply();
        }
    }

    // ------------------------------------------------------------ counters
    /** what: 0 total, 1 learned, 2 in progress, 3 new */
    public int countKana(String script, String kind, int what) {
        int n = 0;
        for (Kana k : Data.all()) {
            if (script != null && !k.script.equals(script)) continue;
            if (kind != null && !k.kind.equals(kind)) continue;
            if (what == 0) n++;
            else if (what == 1) { if (learned(k.id)) n++; }
            else if (what == 2) { if (started(k.id) && !learned(k.id)) n++; }
            else if (what == 3) { if (!started(k.id)) n++; }
        }
        return n;
    }

    public int countWords(String group, int what) {
        int n = 0;
        for (Word w : Data.words()) {
            if (group != null && !w.group.equals(group)) continue;
            if (what == 0) n++;
            else if (what == 1) { if (learned(w.id)) n++; }
            else if (what == 2) { if (started(w.id) && !learned(w.id)) n++; }
            else if (what == 3) { if (!started(w.id)) n++; }
        }
        return n;
    }

    public int masteryPercent() {
        int learned = countKana(null, null, 1) + countWords(null, 1);
        int total = countKana(null, null, 0) + countWords(null, 0);
        return total == 0 ? 0 : Math.round(100f * learned / total);
    }

    // ------------------------------------------------------------ streak
    public int streak() { return p.getInt("streak", 0); }

    public int best() { return p.getInt("best", 0); }

    public void touchStudy() {
        long t = today();
        long last = p.getLong("lastDay", -1);
        if (last == t) return;
        int s = (last == t - 1) ? p.getInt("streak", 0) + 1 : 1;
        int best = Math.max(s, p.getInt("best", 0));
        p.edit().putInt("streak", s).putInt("best", best).putLong("lastDay", t).apply();
    }

    public boolean studiedToday() { return p.getLong("lastDay", -1) == today(); }

    // ------------------------------------------------------------ quiz history
    public void addQuiz(int score, int total) {
        try {
            JSONArray arr = new JSONArray(p.getString("quiz", "[]"));
            JSONObject o = new JSONObject();
            o.put("d", today());
            o.put("s", score);
            o.put("t", total);
            JSONArray out = new JSONArray();
            out.put(o);
            for (int i = 0; i < arr.length() && i < 19; i++) out.put(arr.get(i));
            p.edit().putString("quiz", out.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public JSONArray quizHistory() {
        try {
            return new JSONArray(p.getString("quiz", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    // ------------------------------------------------------------ weaknesses
    public void bumpWrong(String id) {
        p.edit().putInt("w_" + id, p.getInt("w_" + id, 0) + 1).apply();
    }

    public void bumpRight(String id) {
        p.edit().putInt("r_" + id, p.getInt("r_" + id, 0) + 1).apply();
    }

    public int wrong(String id) { return p.getInt("w_" + id, 0); }

    public List<String> weakIds(int max) {
        List<String> ids = new ArrayList<String>();
        for (Kana k : Data.all()) if (wrong(k.id) > 0) ids.add(k.id);
        for (Word w : Data.words()) if (wrong(w.id) > 0) ids.add(w.id);
        for (Sentence x : Content.sentences()) if (wrong(x.id) > 0) ids.add(x.id);
        Collections.sort(ids, new java.util.Comparator<String>() {
            public int compare(String a, String b) { return wrong(b) - wrong(a); }
        });
        if (ids.size() > max) ids = new ArrayList<String>(ids.subList(0, max));
        return ids;
    }

    // ------------------------------------------------------------ daily activity
    public void bumpHistory(int n) {
        if (n <= 0) return;
        try {
            JSONObject h = new JSONObject(p.getString("hist", "{}"));
            String key = String.valueOf(today());
            h.put(key, h.optInt(key, 0) + n);
            p.edit().putString("hist", h.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public int reviewsOn(long day) {
        try {
            JSONObject h = new JSONObject(p.getString("hist", "{}"));
            return h.optInt(String.valueOf(day), 0);
        } catch (Exception e) {
            return 0;
        }
    }

    public JSONObject history() {
        try {
            return new JSONObject(p.getString("hist", "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    // ------------------------------------------------------------ settings
    /** The night design is the app's look; the light theme is the opt-out. */
    public boolean darkMode(Context c) {
        if (p.contains("dark")) return p.getBoolean("dark", true);
        return true;
    }

    public void setDarkMode(boolean dark) { p.edit().putBoolean("dark", dark).apply(); }

    public int newPerDay() { return p.getInt("newPerDay", 10); }

    public void setNewPerDay(int n) { p.edit().putInt("newPerDay", n).apply(); }

    public boolean reminderOn() { return p.getBoolean("remOn", true); }

    public int reminderHour() { return p.getInt("remH", 20); }

    public int reminderMin() { return p.getInt("remM", 0); }

    public void setReminder(boolean on, int h, int m) {
        p.edit().putBoolean("remOn", on).putInt("remH", h).putInt("remM", m).apply();
    }

    public boolean seeded() { return p.getBoolean("seeded", false); }

    public void setSeeded(boolean v) { p.edit().putBoolean("seeded", v).apply(); }

    public String updateDismissed() { return p.getString("updDismissed", ""); }

    public void setUpdateDismissed(String version) { p.edit().putString("updDismissed", version).apply(); }

    public String lang() { return p.getString("lang", "ar"); }

    public void setLang(String code) { p.edit().putString("lang", code).apply(); }

    public boolean autoSpeak() { return p.getBoolean("autoSpeak", false); }

    public void setAutoSpeak(boolean on) { p.edit().putBoolean("autoSpeak", on).apply(); }

    public boolean askedNotif() { return p.getBoolean("askedNotif", false); }

    public void setAskedNotif() { p.edit().putBoolean("askedNotif", true).apply(); }

    public void resetProgress() {
        CARDS.clear();
        SharedPreferences.Editor e = p.edit();
        for (Kana k : Data.all()) e.remove("c_" + k.id);
        for (Word w : Data.words()) e.remove("c_" + w.id);
        for (Sentence x : Content.sentences()) e.remove("c_" + x.id);
        for (Kana k : Data.all()) e.remove("w_" + k.id).remove("r_" + k.id);
        for (Word w : Data.words()) e.remove("w_" + w.id).remove("r_" + w.id);
        for (Sentence x : Content.sentences()) e.remove("w_" + x.id).remove("r_" + x.id);
        e.remove("quiz").remove("streak").remove("best").remove("lastDay")
                .remove("hist").remove("newDay").remove("newCount").apply();
    }

    public static String two(int v) { return v < 10 ? "0" + v : "" + v; }
}
