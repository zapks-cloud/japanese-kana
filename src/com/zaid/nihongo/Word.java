package com.zaid.nihongo;

public class Word {
    public String id = "";
    public String japanese = "";
    /** النطق بالحروف العربية، إن وُجد. */
    public String readingAr = "";
    /** النطق بالكانا. */
    public String readingJa = "";
    /** النطق بالحروف اللاتينية. */
    public String romaji = "";
    public String meaningAr = "";
    /** الشرح الإنجليزي الأصلي، للمراجعة. */
    public String meaningEn = "";
    public String pos = "";
    /** The section a word belongs to when the screen is grouped by part of speech. */
    public String kind = "";
    /** The topic the word was placed in by the sources (JMdict fields, closed sets, or none). */
    public String topic = "";

    /** Topic order on the vocabulary screen; only the ones with words are shown. */
    public static final String[] TOPICS = {
            "الطعام", "العائلة", "الأرقام", "الأيام والوقت", "التحيات والتعارف",
            "الجسم والصحة", "المنزل", "المدرسة والعمل", "السفر والمواصلات",
            "الطبيعة والطقس", "الحيوانات", "الألوان والأشكال", "الأفعال اليومية",
            "الصفات", "غير مصنف"
    };

    public static int topicOrder(String t) {
        for (int i = 0; i < TOPICS.length; i++) if (TOPICS[i].equals(t)) return i;
        return TOPICS.length;
    }
    public String level = "";
    public String group = "";
    public String source = "";
    public String ttsJa = "";

    /** السطر الأول من النطق: عربي إن وُجد، ثم كانا، ثم روماجي. */
    public String reading() {
        if (!readingAr.isEmpty()) return readingAr;
        if (!readingJa.isEmpty()) return readingJa;
        return romaji;
    }

    /** سطر ثانوي للنطق (الكانا والروماجي) حين يكون السطر الأول عربيا. */
    public String readingSub() {
        if (!readingAr.isEmpty()) {
            if (!readingJa.isEmpty() && !romaji.isEmpty()) return readingJa + "  •  " + romaji;
            if (!readingJa.isEmpty()) return readingJa;
            return romaji;
        }
        if (!readingJa.isEmpty() && !romaji.isEmpty()) return romaji;
        return "";
    }

    /** Section order on the vocabulary screen: the four the design asks for, then the rest. */
    public static final String[] KINDS = {
            "أسماء", "أفعال", "صفات", "تعبيرات وظروف", "أعداد", "ضمائر",
            "أدوات وروابط", "سوابق ولاحق", "أخرى"
    };

    /** Maps the part of speech JMdict gave us to one of the sections above. */
    public static String kindOf(String pos) {
        if (pos == null) return "أخرى";
        String p = pos.trim();
        if (p.isEmpty()) return "أخرى";
        if (p.startsWith("اسم")) return "أسماء";
        if (p.startsWith("فعل")) return "أفعال";
        if (p.startsWith("صفة")) return "صفات";
        if (p.startsWith("ظرف") || p.startsWith("تعبير")) return "تعبيرات وظروف";
        if (p.startsWith("عدد") || p.startsWith("عداد")) return "أعداد";
        if (p.startsWith("ضمير")) return "ضمائر";
        if (p.startsWith("حرف") || p.startsWith("أداة")) return "أدوات وروابط";
        if (p.startsWith("سابقة") || p.startsWith("لاحقة")) return "سوابق ولاحق";
        return "أخرى";
    }

    public static int kindOrder(String kind) {
        for (int i = 0; i < KINDS.length; i++) if (KINDS[i].equals(kind)) return i;
        return KINDS.length;
    }

    /** نوع الكلمة ومستواها في سطر واحد. */
    public String tags() {
        if (!pos.isEmpty() && !level.isEmpty()) return pos + "  •  " + level.toUpperCase();
        if (!pos.isEmpty()) return pos;
        return level.isEmpty() ? "" : level.toUpperCase();
    }
}
