package com.zaid.nihongo;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

public class Tts implements TextToSpeech.OnInitListener {

    private TextToSpeech tts;
    private boolean ready = false;
    private boolean japanese = false;

    public Tts(Context c) {
        try {
            tts = new TextToSpeech(c.getApplicationContext(), this);
        } catch (Exception e) {
            tts = null;
        }
    }

    @Override
    public void onInit(int status) {
        if (tts == null) return;
        if (status == TextToSpeech.SUCCESS) {
            ready = true;
            try {
                japanese = tts.isLanguageAvailable(Locale.JAPANESE) >= TextToSpeech.LANG_AVAILABLE;
            } catch (Exception e) {
                japanese = false;
            }
        }
    }

    public boolean ready() { return ready; }

    public boolean japanese() { return japanese; }

    public String statusLabel() {
        if (!ready) return Lang.s("لا يوجد محرك نطق على هذا الجهاز");
        if (japanese) return Lang.s("النطق: صوت ياباني");
        return Lang.s("النطق: صوت إنجليزي (لا يوجد صوت ياباني مثبت)");
    }

    public void speak(Kana k) {
        if (!ready || k == null) return;
        try {
            if (japanese) {
                tts.setLanguage(Locale.JAPANESE);
                tts.speak(k.ttsJa, TextToSpeech.QUEUE_FLUSH, null, "kana");
            } else {
                tts.setLanguage(Locale.ENGLISH);
                tts.speak(k.ttsEn, TextToSpeech.QUEUE_FLUSH, null, "kana");
            }
        } catch (Exception ignored) {
        }
    }

    /** Speaks Japanese text (a word). Needs a Japanese voice; silent otherwise. */
    public void speakText(String ja) {
        if (!ready || tts == null || ja == null || ja.isEmpty()) return;
        if (!japanese) return;
        try {
            tts.setLanguage(Locale.JAPANESE);
            tts.speak(ja, TextToSpeech.QUEUE_FLUSH, null, "word");
        } catch (Exception ignored) {
        }
    }

    public void shutdown() {
        if (tts == null) return;
        try {
            tts.stop();
            tts.shutdown();
        } catch (Exception ignored) {
        }
    }
}
