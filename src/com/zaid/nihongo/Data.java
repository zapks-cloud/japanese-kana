package com.zaid.nihongo;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kana (assets/kana.json) + vocabulary (assets/vocabulary.json) + words the user imported.
 *
 * Imported words live in files/user_words.jsonl, one JSON object per line, so adding a few
 * thousand words appends instead of rewriting. The word list is published as a fresh
 * immutable snapshot whenever it changes, so a screen that is already drawing an old list
 * never sees it mutate, and lookups go through an id map instead of scanning every word.
 */
public class Data {

    public static final List<Kana> ALL = new ArrayList<Kana>();
    public static final List<Group> GROUPS = new ArrayList<Group>();
    public static String metaNote = "";

    private static final Object LOCK = new Object();
    private static final List<Word> BUILD = new ArrayList<Word>();
    private static volatile List<Word> PUB = new ArrayList<Word>();
    private static final Map<String, Word> BY_ID = new ConcurrentHashMap<String, Word>();
    private static final Map<String, List<Word>> BY_GROUP = new HashMap<String, List<Word>>();
    private static final Map<String, List<Word>> BY_TOPIC = new HashMap<String, List<Word>>();
    /** Ids that come from the bundled files, so a restore knows which words to drop and re-read. */
    private static final java.util.Set<String> ASSET_IDS = new java.util.HashSet<String>();

    private static boolean loaded = false;
    /** True once the imported words have been read off the disk. */
    public static volatile boolean userWordsReady = false;
    private static volatile boolean userWordsStarted = false;

    // ------------------------------------------------------------ loading

    public static void load(Context c) {
        if (loaded) return;
        loaded = true;
        loadKana(c);
        loadVocab(c);
    }

    /** Reads imported words on a background thread; safe to call from any activity. */
    public static void loadUserWordsAsync(final Context c) {
        if (userWordsStarted) return;
        userWordsStarted = true;
        final Context app = c.getApplicationContext();
        Thread t = new Thread(new Runnable() {
            public void run() {
                try {
                    seedBundled(app);
                } catch (Throwable e) {
                    Log.e("Data", "seed", e);
                }
                try {
                    loadUserWords(app);
                } catch (Throwable e) {
                    Log.e("Data", "user words", e);
                }
                userWordsReady = true;
            }
        }, "user-words");
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    private static String readAsset(Context c, String name) {
        try {
            InputStream in = c.getAssets().open(name);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            return new String(bos.toByteArray(), "UTF-8");
        } catch (Exception e) {
            Log.e("Data", "asset " + name, e);
            return null;
        }
    }

    private static void loadKana(Context c) {
        String json = readAsset(c, "kana.json");
        if (json == null) return;
        try {
            JSONObject root = new JSONObject(json);
            JSONArray arr = root.getJSONArray("kana");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Kana k = new Kana();
                k.id = o.optString("id", "");
                k.script = o.optString("script", "");
                k.kind = o.optString("kind", "");
                k.row = o.optString("row", "");
                k.rowAr = o.optString("row_ar", "");
                k.ch = o.optString("char", "");
                k.romaji = o.optString("romaji", "");
                k.ar = o.optString("ar", "");
                k.ttsJa = o.optString("tts_ja", k.ch);
                k.ttsEn = o.optString("tts_en", k.romaji);
                k.note = o.optString("note", "");
                k.source = o.optString("المصدر", "");
                if (k.id.isEmpty() || k.ch.isEmpty()) continue;
                ALL.add(k);
            }
            JSONObject meta = root.optJSONObject("meta");
            if (meta != null) metaNote = meta.optString("note_ar", "");
        } catch (Exception e) {
            Log.e("Data", "kana.json", e);
        }
    }

    private static void loadVocab(Context c) {
        String json = readAsset(c, "vocabulary.json");
        if (json == null) return;
        try {
            JSONObject root = new JSONObject(json);
            addGroups(root.optJSONArray("groups"));
            JSONArray ws = root.optJSONArray("words");
            if (ws != null) {
                synchronized (LOCK) {
                    for (int i = 0; i < ws.length(); i++) {
                        Word w = word(ws.getJSONObject(i));
                        if (w != null) {
                            putLocked(w);
                            ASSET_IDS.add(w.id);
                        }
                    }
                    publishLocked();
                }
            }
        } catch (Exception e) {
            Log.e("Data", "vocabulary.json", e);
        }
    }

    private static void addGroups(JSONArray gs) {
        if (gs == null) return;
        synchronized (LOCK) {
        for (int i = 0; i < gs.length(); i++) {
            JSONObject o = gs.optJSONObject(i);
            if (o == null) continue;
            String id = o.optString("id", "");
            if (id.isEmpty()) continue;
            String ar = o.optString("ar", id);
            int order = o.optInt("order", 50);
            Group existing = null;
            for (Group g : GROUPS) if (g.id.equals(id)) existing = g;
            if (existing == null) GROUPS.add(new Group(id, ar, order));
            else { existing.ar = ar; existing.order = order; }
        }
        }
    }

    private static Word word(JSONObject o) {
        Word w = new Word();
        w.japanese = o.optString("japanese", "");
        w.readingAr = o.optString("reading_ar", "");
        w.readingJa = o.optString("reading_ja", o.optString("kana", ""));
        w.romaji = o.optString("romaji", "");
        w.meaningAr = o.optString("meaning_ar", o.optString("meaning", ""));
        w.meaningEn = o.optString("meaning_en", "");
        w.pos = o.optString("pos", "");
        w.kind = Word.kindOf(w.pos);
        w.topic = o.optString("topic", "");
        if (w.topic.isEmpty()) w.topic = "غير مصنف";
        w.level = o.optString("level", "");
        w.group = o.optString("group", "");
        w.source = o.optString("source", "");
        w.ttsJa = o.optString("tts_ja", w.japanese);
        w.id = o.optString("id", "");
        if (w.group.isEmpty()) w.group = w.level.isEmpty() ? "imported" : w.level;
        if (w.id.isEmpty()) {
            w.id = "w-" + Integer.toHexString((w.japanese + "|" + w.meaningAr).hashCode());
        }
        return w.japanese.isEmpty() ? null : w;
    }

    // ------------------------------------------------------------ word store

    private static void putLocked(Word w) {
        if (w.id.isEmpty() || BY_ID.containsKey(w.id)) return;
        BUILD.add(w);
        BY_ID.put(w.id, w);
        List<Word> g = BY_GROUP.get(w.group);
        if (g == null) {
            g = new ArrayList<Word>();
            BY_GROUP.put(w.group, g);
        }
        g.add(w);
        List<Word> t = BY_TOPIC.get(w.topic);
        if (t == null) {
            t = new ArrayList<Word>();
            BY_TOPIC.put(w.topic, t);
        }
        t.add(w);
    }

    private static void publishLocked() {
        PUB = Collections.unmodifiableList(new ArrayList<Word>(BUILD));
    }

    private static File userFile(Context c) {
        return new File(c.getFilesDir(), "user_words.jsonl");
    }

    private static File legacyFile(Context c) {
        return new File(c.getFilesDir(), "user_words.json");
    }

    private static void loadUserWords(Context c) {
        File f = userFile(c);
        List<Word> rows = new ArrayList<Word>();
        if (f.exists()) {
            BufferedReader r = null;
            try {
                r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"), 32768);
                String line;
                while ((line = r.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.charAt(0) != '{') continue;
                    Word w = word(new JSONObject(line));
                    if (w != null) rows.add(w);
                }
            } catch (Exception e) {
                Log.e("Data", "user_words.jsonl", e);
            } finally {
                if (r != null) try { r.close(); } catch (Exception ignored) { }
            }
        }
        File old = legacyFile(c);
        if (old.exists()) {
            try {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                FileInputStream in = new FileInputStream(old);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
                in.close();
                JSONArray arr = new JSONArray(new String(bos.toByteArray(), "UTF-8"));
                for (int i = 0; i < arr.length(); i++) {
                    Word w = word(arr.getJSONObject(i));
                    if (w != null) rows.add(w);
                }
                old.renameTo(new File(c.getFilesDir(), "user_words.json.bak"));
            } catch (Exception e) {
                Log.e("Data", "legacy user_words.json", e);
            }
        }
        synchronized (LOCK) {
            for (Word w : rows) {
                putLocked(w);
                ensureGroup(w.group);
            }
            publishLocked();
        }
    }

    /**
     * Puts the bundled vocabulary into the user's words the first time the app runs, so a fresh
     * install opens with the full list. Runs on the loader thread; a word already present is not
     * added twice, which is what makes a later import of the same file a no-op.
     */
    public static void seedBundled(Context c) {
        if (Store.get(c).seeded()) return;
        String json = readAsset(c, "vocabulary-jlpt-full.json");
        if (json == null) return;
        VocabFile.Result r = VocabFile.parseJson(json, new java.util.HashSet<String>(BY_ID.keySet()));
        for (Map.Entry<String, String> e : r.groups.entrySet()) {
            ensureGroup(e.getKey(), e.getValue(), orderOfLevel(e.getKey()));
        }
        for (Word w : r.words) ensureGroup(w.group, w.group, orderOfLevel(w.group));
        int added = addUserWords(c, r.words);
        Log.i("Data", "seeded " + added + " words, skipped " + r.skipped);
        Store.get(c).setSeeded(true);
    }

    private static int orderOfLevel(String id) {
        if (id == null) return 50;
        String s = id.toLowerCase();
        if (s.length() == 2 && s.charAt(0) == 'n' && Character.isDigit(s.charAt(1))) {
            return 10 + (6 - (s.charAt(1) - '0'));
        }
        return 50;
    }

    /** Drops every imported word and reads the user file again (used after a restore). */
    public static void reloadUserWords(Context c) {
        synchronized (LOCK) {
            java.util.Iterator<Word> it = BUILD.iterator();
            while (it.hasNext()) {
                Word w = it.next();
                if (ASSET_IDS.contains(w.id)) continue;
                it.remove();
                BY_ID.remove(w.id);
                List<Word> g = BY_GROUP.get(w.group);
                if (g != null) {
                    g.remove(w);
                    if (g.isEmpty()) BY_GROUP.remove(w.group);
                }
                List<Word> t = BY_TOPIC.get(w.topic);
                if (t != null) {
                    t.remove(w);
                    if (t.isEmpty()) BY_TOPIC.remove(w.topic);
                }
            }
            publishLocked();
        }
        loadUserWords(c);
        userWordsReady = true;
    }

    /** Appends words to the user file and to memory. Returns the number added. */
    public static int addUserWords(Context c, List<Word> incoming) {
        List<Word> toSave = new ArrayList<Word>();
        synchronized (LOCK) {
            for (Word w : incoming) {
                if (BY_ID.containsKey(w.id)) continue;
                putLocked(w);
                ensureGroup(w.group);
                toSave.add(w);
            }
            if (!toSave.isEmpty()) publishLocked();
        }
        if (toSave.isEmpty()) return 0;
        OutputStreamWriter out = null;
        try {
            out = new OutputStreamWriter(new FileOutputStream(userFile(c), true), "UTF-8");
            StringBuilder sb = new StringBuilder(64 * 1024);
            for (Word w : toSave) {
                sb.append(json(w)).append('\n');
                if (sb.length() > 48 * 1024) {
                    out.write(sb.toString());
                    sb.setLength(0);
                }
            }
            if (sb.length() > 0) out.write(sb.toString());
            out.flush();
        } catch (Exception e) {
            Log.e("Data", "save user words", e);
        } finally {
            if (out != null) try { out.close(); } catch (Exception ignored) { }
        }
        return toSave.size();
    }

    private static String json(Word w) {
        try {
            JSONObject o = new JSONObject();
            o.put("id", w.id);
            o.put("japanese", w.japanese);
            if (!w.readingAr.isEmpty()) o.put("reading_ar", w.readingAr);
            if (!w.readingJa.isEmpty()) o.put("reading_ja", w.readingJa);
            if (!w.romaji.isEmpty()) o.put("romaji", w.romaji);
            o.put("meaning_ar", w.meaningAr);
            if (!w.meaningEn.isEmpty()) o.put("meaning_en", w.meaningEn);
            if (!w.pos.isEmpty()) o.put("pos", w.pos);
            if (!w.level.isEmpty()) o.put("level", w.level);
            o.put("group", w.group);
            o.put("source", w.source);
            o.put("tts_ja", w.ttsJa);
            return o.toString();
        } catch (Exception e) {
            return "{}";
        }
    }

    // ------------------------------------------------------------ lookups

    public static List<Kana> all() { return ALL; }

    /** A snapshot of every word; it never changes under a screen that is drawing it. */
    public static List<Word> words() { return PUB; }

    public static int wordCount() { return PUB.size(); }

    public static boolean hasWord(String id) { return id != null && BY_ID.containsKey(id); }

    public static List<Group> groups() {
        List<Group> gs;
        synchronized (LOCK) {
            gs = new ArrayList<Group>(GROUPS);
        }
        Collections.sort(gs, new Comparator<Group>() {
            public int compare(Group a, Group b) { return a.order - b.order; }
        });
        return gs;
    }

    public static Group groupOf(String id) {
        synchronized (LOCK) {
            for (Group g : GROUPS) if (g.id.equals(id)) return g;
        }
        return null;
    }

    public static String groupName(String id) {
        if ("imported".equals(id)) return "مستوردة";
        Group g = groupOf(id);
        return g == null ? id : g.ar;
    }

    public static List<Word> wordsOf(String group) {
        synchronized (LOCK) {
            List<Word> g = BY_GROUP.get(group);
            return g == null ? new ArrayList<Word>() : new ArrayList<Word>(g);
        }
    }

    public static List<Word> wordsOfTopic(String topic) {
        synchronized (LOCK) {
            List<Word> t = BY_TOPIC.get(topic);
            return t == null ? new ArrayList<Word>() : new ArrayList<Word>(t);
        }
    }

    /** The topics that actually hold words, in the screen's order. */
    public static List<String> topics() {
        List<String> out = new ArrayList<String>();
        synchronized (LOCK) {
            for (String t : Word.TOPICS) {
                List<Word> l = BY_TOPIC.get(t);
                if (l != null && !l.isEmpty()) out.add(t);
            }
            for (String t : BY_TOPIC.keySet()) if (!out.contains(t) && !BY_TOPIC.get(t).isEmpty()) out.add(t);
        }
        return out;
    }

    public static int topicCount(String topic) {
        synchronized (LOCK) {
            List<Word> t = BY_TOPIC.get(topic);
            return t == null ? 0 : t.size();
        }
    }

    public static Kana byId(String id) {
        for (Kana k : ALL) if (k.id.equals(id)) return k;
        return null;
    }

    public static Word wordById(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static List<Kana> of(String script, String kind) {
        List<Kana> out = new ArrayList<Kana>();
        for (Kana k : ALL) {
            if (!k.script.equals(script)) continue;
            if (kind != null && !kind.equals("all") && !k.kind.equals(kind)) continue;
            out.add(k);
        }
        return out;
    }

    /** Adds a group id that exists in the file but is missing from the group list. */
    public static void ensureGroup(String id) {
        ensureGroup(id, id, 50);
    }

    public static void ensureGroup(String id, String ar, int order) {
        if (id == null || id.isEmpty()) return;
        synchronized (LOCK) {
            for (Group g : GROUPS) if (g.id.equals(id)) return;
            GROUPS.add(new Group(id, ar == null || ar.isEmpty() ? id : ar, order));
        }
    }
}
