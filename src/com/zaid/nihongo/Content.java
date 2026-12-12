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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sentences and grammar tools. Both come from JSON files inside the app (sentences.json and
 * particles.json) and are read from there, never from code. Imported sentences live in
 * files/user_sentences.jsonl, and the user's corrections to any sentence live in
 * files/sentence_edits.json, which is applied on top and survives app updates.
 */
public final class Content {

    private static final Object LOCK = new Object();

    private static final List<Sentence> BUILD = new ArrayList<Sentence>();
    private static volatile List<Sentence> PUB = new ArrayList<Sentence>();
    private static final Map<String, Sentence> BY_ID = new HashMap<String, Sentence>();
    private static final Map<String, String> GROUP_ORDER = new LinkedHashMap<String, String>();

    private static final List<Particle> PARTICLES = new ArrayList<Particle>();

    public static volatile boolean ready = false;
    private static volatile boolean started = false;

    private Content() { }

    // ------------------------------------------------------------ loading

    public static void loadAsync(final Context c) {
        if (started) return;
        started = true;
        final Context app = c.getApplicationContext();
        Thread t = new Thread(new Runnable() {
            public void run() {
                try {
                    loadBundled(app);
                    loadUser(app);
                } catch (Throwable e) {
                    Log.e("Content", "load", e);
                }
                ready = true;
            }
        }, "content");
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    /** Runs on the caller's thread; used by the harness and by a restore. */
    public static void loadBlocking(Context c) {
        loadBundled(c);
        loadUser(c);
        ready = true;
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
            Log.e("Content", "asset " + name, e);
            return null;
        }
    }

    private static void loadBundled(Context c) {
        String json = readAsset(c, "sentences.json");
        if (json != null) {
            try {
                JSONObject root = new JSONObject(json);
                JSONArray gs = root.optJSONArray("groups");
                if (gs != null) {
                    for (int i = 0; i < gs.length(); i++) {
                        JSONObject g = gs.optJSONObject(i);
                        if (g == null) continue;
                        GROUP_ORDER.put(g.optString("id", ""), g.optString("ar", ""));
                    }
                }
                JSONArray arr = root.optJSONArray("sentences");
                synchronized (LOCK) {
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            Sentence s = sentence(arr.optJSONObject(i), true);
                            if (s != null) put(s);
                        }
                    }
                    publish();
                }
            } catch (Exception e) {
                Log.e("Content", "sentences.json", e);
            }
        }

        String pj = readAsset(c, "particles.json");
        if (pj != null) {
            try {
                JSONArray arr = new JSONObject(pj).optJSONArray("particles");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o == null) continue;
                        Particle p = new Particle();
                        p.id = o.optString("id", "p" + i);
                        p.ch = o.optString("char", "");
                        p.readingAr = o.optString("reading_ar", "");
                        p.nameAr = o.optString("name_ar", "");
                        p.explanationAr = o.optString("explanation_ar", "");
                        p.source = o.optString("source", "");
                        JSONArray ex = o.optJSONArray("examples");
                        if (ex != null) {
                            for (int k = 0; k < ex.length(); k++) {
                                JSONObject e = ex.optJSONObject(k);
                                if (e == null) continue;
                                Particle.Example pe = new Particle.Example();
                                pe.japanese = e.optString("japanese", "");
                                pe.readingAr = e.optString("reading_ar", "");
                                pe.meaningAr = e.optString("meaning_ar", "");
                                p.examples.add(pe);
                            }
                        }
                        if (!p.ch.isEmpty()) PARTICLES.add(p);
                    }
                }
            } catch (Exception e) {
                Log.e("Content", "particles.json", e);
            }
        }
    }

    private static Sentence sentence(JSONObject o, boolean bundled) {
        if (o == null) return null;
        String japanese = o.optString("japanese", "").trim();
        if (japanese.isEmpty()) return null;
        Sentence s = new Sentence();
        s.japanese = japanese;
        s.id = o.optString("id", "");
        if (s.id.isEmpty()) s.id = Sentence.idFor(japanese);
        s.readingAr = o.optString("reading_ar", "").trim();
        s.meaningAr = o.optString("meaning_ar", "").trim();
        s.group = o.optString("group", "imported");
        if (s.group.isEmpty()) s.group = "imported";
        s.source = o.optString("source", "").trim();
        s.bundled = bundled;
        JSONArray w = o.optJSONArray("words");
        if (w != null && w.length() > 0) {
            List<String> ws = new ArrayList<String>();
            for (int i = 0; i < w.length(); i++) {
                String v = w.optString(i, "").trim();
                if (!v.isEmpty()) ws.add(v);
            }
            s.words = ws.toArray(new String[0]);
        }
        if (s.words.length == 0) s.words = splitWords(japanese);
        return s;
    }

    /** Fallback for imported sentences without a words field: split on particles and spaces. */
    private static String[] splitWords(String japanese) {
        String t = japanese.replace("。", "").replace("、", " ").replace("？", "").trim();
        if (t.isEmpty()) return new String[0];
        List<String> out = new ArrayList<String>();
        for (String part : t.split("\\s+")) if (!part.isEmpty()) out.add(part);
        return out.toArray(new String[0]);
    }

    private static void put(Sentence s) {
        if (s.id.isEmpty() || BY_ID.containsKey(s.id)) return;
        BUILD.add(s);
        BY_ID.put(s.id, s);
    }

    private static void publish() {
        PUB = Collections.unmodifiableList(new ArrayList<Sentence>(BUILD));
    }

    private static File userFile(Context c) { return new File(c.getFilesDir(), "user_sentences.jsonl"); }

    private static File editsFile(Context c) { return new File(c.getFilesDir(), "sentence_edits.json"); }

    private static void loadUser(Context c) {
        File f = userFile(c);
        if (f.exists()) {
            BufferedReader r = null;
            try {
                r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"), 16384);
                String line;
                synchronized (LOCK) {
                    while ((line = r.readLine()) != null) {
                        line = line.trim();
                        if (!line.startsWith("{")) continue;
                        try {
                            Sentence s = sentence(new JSONObject(line), false);
                            if (s != null) put(s);
                        } catch (Exception ignored) {
                        }
                    }
                    publish();
                }
            } catch (Exception e) {
                Log.e("Content", "user_sentences", e);
            } finally {
                if (r != null) try { r.close(); } catch (Exception ignored) { }
            }
        }
        applyEdits(c);
    }

    private static void applyEdits(Context c) {
        File f = editsFile(c);
        if (!f.exists()) return;
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            FileInputStream in = new FileInputStream(f);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            JSONObject root = new JSONObject(new String(bos.toByteArray(), "UTF-8"));
            synchronized (LOCK) {
                JSONArray names = root.names();
                if (names == null) return;
                for (int i = 0; i < names.length(); i++) {
                    String id = names.getString(i);
                    Sentence s = BY_ID.get(id);
                    if (s == null) continue;
                    JSONObject o = root.optJSONObject(id);
                    if (o == null) continue;
                    String r = o.optString("reading_ar", "");
                    String m = o.optString("meaning_ar", "");
                    if (!r.isEmpty()) s.readingAr = r;
                    if (!m.isEmpty()) s.meaningAr = m;
                    s.edited = true;
                }
            }
        } catch (Exception e) {
            Log.e("Content", "sentence_edits", e);
        }
    }

    /** Saves the user's correction for one sentence and applies it right away. */
    public static void saveEdit(Context c, String id, String readingAr, String meaningAr) {
        Sentence s = byId(id);
        if (s != null) {
            if (readingAr != null && !readingAr.trim().isEmpty()) s.readingAr = readingAr.trim();
            if (meaningAr != null && !meaningAr.trim().isEmpty()) s.meaningAr = meaningAr.trim();
            s.edited = true;
        }
        File f = editsFile(c);
        try {
            JSONObject root = new JSONObject();
            if (f.exists()) {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                FileInputStream in = new FileInputStream(f);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
                in.close();
                root = new JSONObject(new String(bos.toByteArray(), "UTF-8"));
            }
            JSONObject o = new JSONObject();
            o.put("reading_ar", readingAr == null ? "" : readingAr.trim());
            o.put("meaning_ar", meaningAr == null ? "" : meaningAr.trim());
            root.put(id, o);
            FileOutputStream out = new FileOutputStream(f);
            out.write(root.toString().getBytes("UTF-8"));
            out.close();
        } catch (Exception e) {
            Log.e("Content", "save edit", e);
        }
    }

    /** Appends imported sentences. Returns how many were added. */
    public static int addUserSentences(Context c, List<Sentence> incoming) {
        List<Sentence> toSave = new ArrayList<Sentence>();
        synchronized (LOCK) {
            for (Sentence s : incoming) {
                if (BY_ID.containsKey(s.id)) continue;
                s.bundled = false;
                put(s);
                toSave.add(s);
            }
            if (!toSave.isEmpty()) publish();
        }
        if (toSave.isEmpty()) return 0;
        OutputStreamWriter out = null;
        try {
            out = new OutputStreamWriter(new FileOutputStream(userFile(c), true), "UTF-8");
            for (Sentence s : toSave) {
                out.write(json(s));
                out.write("\n");
            }
            out.flush();
        } catch (Exception e) {
            Log.e("Content", "save sentences", e);
        } finally {
            if (out != null) try { out.close(); } catch (Exception ignored) { }
        }
        return toSave.size();
    }

    private static String json(Sentence s) {
        try {
            JSONObject o = new JSONObject();
            o.put("id", s.id);
            o.put("japanese", s.japanese);
            o.put("reading_ar", s.readingAr);
            o.put("meaning_ar", s.meaningAr);
            o.put("group", s.group);
            o.put("source", s.source);
            JSONArray w = new JSONArray();
            for (String x : s.words) w.put(x);
            o.put("words", w);
            return o.toString();
        } catch (Exception e) {
            return "{}";
        }
    }

    /** Drops imported sentences and reads the files again (used after a restore). */
    public static void reload(Context c) {
        synchronized (LOCK) {
            java.util.Iterator<Sentence> it = BUILD.iterator();
            while (it.hasNext()) {
                Sentence s = it.next();
                if (s.bundled) continue;
                it.remove();
                BY_ID.remove(s.id);
            }
            publish();
        }
        loadUser(c);
        ready = true;
    }

    // ------------------------------------------------------------ lookups

    public static List<Sentence> sentences() { return PUB; }

    public static Sentence byId(String id) {
        synchronized (LOCK) {
            return BY_ID.get(id);
        }
    }

    public static List<Particle> particles() { return PARTICLES; }

    public static int count() { return PUB.size(); }

    public static List<String> groups() {
        List<String> out = new ArrayList<String>();
        synchronized (LOCK) {
            for (Sentence s : BUILD) if (!out.contains(s.group)) out.add(s.group);
        }
        final Map<String, Integer> order = new HashMap<String, Integer>();
        int i = 0;
        for (String g : GROUP_ORDER.keySet()) order.put(g, i++);
        Collections.sort(out, new Comparator<String>() {
            public int compare(String a, String b) {
                Integer oa = order.get(a), ob = order.get(b);
                if (oa == null) oa = 50;
                if (ob == null) ob = 50;
                if (oa.intValue() != ob.intValue()) return oa - ob;
                return a.compareTo(b);
            }
        });
        return out;
    }

    public static List<Sentence> of(String group) {
        List<Sentence> out = new ArrayList<Sentence>();
        for (Sentence s : PUB) if (s.group.equals(group)) out.add(s);
        return out;
    }

    public static String groupName(String id) {
        String ar = GROUP_ORDER.get(id);
        if (ar != null && !ar.isEmpty()) return ar;
        if ("imported".equals(id)) return "مستوردة";
        return id;
    }
}
