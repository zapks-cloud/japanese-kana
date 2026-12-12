package com.zaid.nihongo;

/** A sentence: what it says, how it sounds, what it means, and its words for the ordering drill. */
public class Sentence {
    public String id = "";
    public String japanese = "";
    public String readingAr = "";
    public String meaningAr = "";
    public String group = "";
    public String source = "";
    public String[] words = new String[0];
    /** True when the sentence came with the app, false when it was imported. */
    public boolean bundled = false;
    /** The user's own correction, when they fixed the reading or the meaning. */
    public boolean edited = false;

    public static String idFor(String japanese) {
        return "s-" + Integer.toHexString((japanese == null ? "" : japanese).hashCode());
    }

    public String tts() { return japanese; }
}
