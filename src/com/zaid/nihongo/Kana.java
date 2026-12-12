package com.zaid.nihongo;

public class Kana {
    public String id = "";
    public String script = "";
    public String kind = "";
    public String row = "";
    public String rowAr = "";
    public String ch = "";
    public String romaji = "";
    public String ar = "";
    public String ttsJa = "";
    public String ttsEn = "";
    public String note = "";
    public String source = "";

    public boolean isHiragana() { return "hiragana".equals(script); }
}
