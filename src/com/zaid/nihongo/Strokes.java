package com.zaid.nihongo;

import android.content.Context;
import android.graphics.Path;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Stroke order paths derived from KanjiVG (CC BY-SA 3.0). See assets/strokes.json meta. */
public final class Strokes {

    private static final Map<String, List<Path>> CACHE = new HashMap<String, List<Path>>();
    private static JSONObject doc = null;

    public static void load(Context c) {
        if (doc != null) return;
        try {
            InputStream in = c.getAssets().open("strokes.json");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            doc = new JSONObject(new String(bos.toByteArray(), "UTF-8"));
        } catch (Exception e) {
            Log.e("Strokes", "strokes.json", e);
        }
    }

    public static String attribution() {
        if (doc == null) return "";
        JSONObject meta = doc.optJSONObject("meta");
        return meta == null ? "" : meta.optString("copyright", "");
    }

    public static int count(String ch) {
        return paths(ch).size();
    }

    /** One Path per stroke, in writing order, in a 109x109 coordinate space. */
    public static List<Path> paths(String ch) {
        List<Path> cached = CACHE.get(ch);
        if (cached != null) return cached;
        List<Path> out = new ArrayList<Path>();
        if (doc == null) return out;
        JSONObject all = doc.optJSONObject("strokes");
        if (all == null) return out;
        JSONArray strokes = all.optJSONArray(ch);
        if (strokes == null) return out;
        for (int i = 0; i < strokes.length(); i++) {
            JSONArray segs = strokes.optJSONArray(i);
            if (segs == null) continue;
            Path p = new Path();
            for (int j = 0; j < segs.length(); j++) {
                JSONArray seg = segs.optJSONArray(j);
                if (seg == null || seg.length() == 0) continue;
                String cmd = seg.optString(0);
                try {
                    if ("M".equals(cmd)) {
                        p.moveTo((float) seg.getDouble(1), (float) seg.getDouble(2));
                    } else if ("L".equals(cmd)) {
                        p.lineTo((float) seg.getDouble(1), (float) seg.getDouble(2));
                    } else if ("C".equals(cmd)) {
                        p.cubicTo((float) seg.getDouble(1), (float) seg.getDouble(2),
                                (float) seg.getDouble(3), (float) seg.getDouble(4),
                                (float) seg.getDouble(5), (float) seg.getDouble(6));
                    } else if ("Z".equals(cmd)) {
                        p.close();
                    }
                } catch (Exception ignored) {
                }
            }
            out.add(p);
        }
        CACHE.put(ch, out);
        return out;
    }
}
