package com.zaid.nihongo;

import android.content.Context;

import java.util.HashMap;
import java.util.Map;

/**
 * Interface language. Arabic is the app's own text; English is a translation table keyed by
 * that same text, so any string that has no entry simply stays as it is instead of breaking.
 */
public final class Lang {

    private static String lang = "ar";
    private static final Map<String, String> EN = new HashMap<String, String>();

    private Lang() { }

    public static void init(Context c) {
        lang = Store.get(c).lang();
        fill();
    }

    public static boolean en() { return "en".equals(lang); }

    public static String name() { return en() ? "English" : "العربية"; }

    public static void set(Context c, String code) {
        lang = code;
        Store.get(c).setLang(code);
    }

    /** The text in the chosen language. */
    public static String s(String ar) {
        if (ar == null || !en()) return ar;
        fill();
        String t = EN.get(ar);
        return t == null ? ar : t;
    }

    /** Arabic and English names of the days, for the weekly chart. */
    public static String[] weekdayInitials() {
        return en() ? new String[]{"S", "M", "T", "W", "T", "F", "S"}
                : new String[]{"س", "ح", "ن", "ث", "ر", "خ", "ج"};
    }

    private static synchronized void fill() {
        if (!EN.isEmpty()) return;
        put("   •   محفوظ ", "   •   saved ");
        put(" أخرى", " more");
        put(" أيام", " days");
        put(" أيام متتالية", " days in a row");
        put(" إلى المراجعة.", " to review.");
        put(" الآن", " now");
        put(" بالترتيب", " in order");
        put(" بطاقات", " cards");
        put(" بطاقة", " card");
        put(" بطاقة بانتظارك", " cards waiting");
        put(" بطاقة مستحقة اليوم", " card due today");
        put(" تنبها آخر", " more warnings");
        put(" حرفا (هيراغانا وكاتاكانا)", " characters (hiragana and katakana)");
        put(" خطوات", " steps");
        put(" خطوة", " step");
        put(" سطرا (ناقص أو مكرر)", " lines skipped (missing or duplicate)");
        put(" سطرا.", " lines.");
        put(" كلمة", " words");
        put(" أقسام", " sections");
        put("الجمل", "Sentences");
        put("القواعد", "Grammar");
        put("جملة", "sentence");
        put(" جملة", " sentences");
        put("جمل محفوظة", "Sentences learned");
        put("إجمالي الجمل", "Total sentences");
        put("الموضوعات", "Topics");
        put("المستويات", "Levels");
        put("غير مصنف", "Unsorted");
        put("تمرين ترتيب الجملة", "Sentence ordering drill");
        put("ترتيب الجملة", "Sentence order");
        put("مضمّن", "Built in");
        put("مستورد", "Imported");
        put("تعديل", "Edit");
        put("تصدير التقدم", "Export progress");
        put("يتوفر تحديث جديد", "A new update is available");
        put("تنزيل", "Download");
        put("لاحقًا", "Later");
        put("تحقق من التحديثات", "Check for updates");
        put("التحديثات", "Updates");
        put("تعذر التحقق", "Could not check");
        put("لم أستطع الوصول إلى خادم التحديثات. تحقق من اتصالك ثم أعد المحاولة.", "I could not reach the update server. Check your connection and try again.");
        put("التطبيق محدَّث. الإصدار الحالي ", "The app is up to date. Current version ");
        put("الإصدار الجديد: ", "New version: ");
        put("التنزيل يفتح الرابط في المتصفح، ثم تثبّت الملف فوق النسخة الحالية.", "Download opens the link in the browser, then you install the file over the current version.");
        put("استيراد نسخة احتياطية", "Import a backup");
        put("أسماء", "Nouns");
        put("أفعال", "Verbs");
        put("صفات", "Adjectives");
        put("تعبيرات وظروف", "Expressions and adverbs");
        put("أعداد", "Numbers and counters");
        put("ضمائر", "Pronouns");
        put("أدوات وروابط", "Particles and conjunctions");
        put("سوابق ولاحق", "Prefixes and suffixes");
        put("أخرى", "Other");
        put(" كلمة في ", " words in ");
        put(" كلمة في قائمة المراجعة الآن. هل تريد المتابعة؟", " words will enter the review queue now. Continue?");
        put(" كلمة من ", " words of ");
        put(" كلمة. تجدها في شاشة المفردات، وأضفها للمراجعة من هناك.", " words saved. Find them in the vocabulary screen and add them to review from there.");
        put(" كلمة...", " words...");
        put(" كيلوبايت...", " KB...");
        put(" مجموعات", " groups");
        put(" مجموعة", " group");
        put(" من ", " of ");
        put(" من «", " of «");
        put(" نتيجة من ", " results of ");
        put(" يوم متتالي", " day in a row");
        put(" يوم متتالٍ", " day in a row");
        put(" يوما", " days");
        put("10 أسئلة", "10 questions");
        put("KanjiVG، رخصة CC BY-SA 3.0", "KanjiVG, CC BY-SA 3.0");
        put("kana.json داخل التطبيق", "kana.json inside the app");
        put("vocabulary.json داخل التطبيق", "vocabulary.json inside the app");
        put("» إلى المراجعة.", "» to review.");
        put("» للمراجعة", "» for review");
        put("، ", ", ");
        put("، وكل تقدمك في البطاقات.", ", and all your card progress.");
        put("أحسنت جدًا! لقد حققت نتيجة رائعة", "Well done! That is a great result");
        put("أحسنت! نتيجة رائعة", "Nice! A great result");
        put("أساسي", "basic");
        put("أضف", "Add");
        put("أضف «", "Add «");
        put("أضف إلى المراجعة", "Add to review");
        put("أضف كلمات إلى المراجعة أولا", "Add some words to review first");
        put("أضف للمراجعة", "Add to review");
        put("أعد المحاولة", "Try again");
        put("ألوان داكنة مريحة للعين", "Dark, easy-on-the-eye colours");
        put("أمس", "yesterday");
        put("أنهيت الجلسة", "Session finished");
        put("أي واحدة تقابل هذا المعنى؟", "Which one matches this meaning?");
        put("أيام متتالية", "days in a row");
        put("أُضيف ", "Added ");
        put("أُضيفت ", "Added ");
        put("إجابة خاطئة — الصحيحة: ", "Wrong — the right answer: ");
        put("إجابة صحيحة! أحسنت!", "Correct! Well done!");
        put("إجابتك:", "Your answer:");
        put("إعادة تعيين التقدم", "Reset progress");
        put("إلغاء", "Cancel");
        put("ابحث باليابانية أو الكانا أو المعنى", "Search Japanese, kana or meaning");
        put("ابحث في كل الكلمات", "Search all words");
        put("ابدأ المراجعة", "Start reviewing");
        put("احفظ ", "Save ");
        put("احفظ تقدمك ومفرداتك في ملف، أو استعده من ملف", "Save your progress and words to a file, or restore them");
        put("اختبار الحروف", "Kana quiz");
        put("اختبار المفردات", "Vocabulary quiz");
        put("اختبار اليوم", "Today's quiz");
        put("اختبار جديد", "New quiz");
        put("اختبار نقاط الضعف", "Weak points quiz");
        put("اختبر معرفتك بالبطاقات", "Test what you know");
        put("اختر ملفا من الجهاز", "Choose a file from this device");
        put("استعادة نسخة", "Restore a backup");
        put("استعادة نسخة من ملف", "Restore a backup from a file");
        put("استعد", "Restore");
        put("استورد ملف المفردات من زر الاستيراد أعلى الشاشة.", "Import a vocabulary file from the import button at the top.");
        put("استيراد المفردات", "Import vocabulary");
        put("استُعيدت النسخة: ", "Backup restored: ");
        put("اضغط الحرف لتفاصيله", "Tap a character for details");
        put("اضغط لإظهار الإجابة", "Tap to show the answer");
        put("اكتب الحرف بإصبعك", "Write the character with your finger");
        put("اكتب الحرف بإصبعك أولا، ثم اضغط تحقق.", "Write the character first, then tap check.");
        put("الأبجدية", "Alphabet");
        put("الأبجدية والمفردات بالتكرار المتباعد", "Alphabet and vocabulary with spaced repetition");
        put("الأخطاء", "Mistakes");
        put("الأساسية", "Basic");
        put("الإصدار r20260714، حقوق Ulrich Apel، برخصة CC BY-SA 3.0. التطبيق بلا إنترنت.", "Release r20260714, copyright Ulrich Apel, CC BY-SA 3.0. The app works offline.");
        put("الإعدادات", "Settings");
        put("التذكير اليومي", "Daily reminder");
        put("التقدم", "Progress");
        put("الجلسة", "Session");
        put("الحرف", "Character");
        put("الحرف الصحيح", "The correct character");
        put("الحروف", "Characters");
        put("الحقول: japanese، reading_ar أو reading_ja و romaji، meaning_ar، pos، level، group، source.", "Fields: japanese, reading_ar or reading_ja and romaji, meaning_ar, pos, level, group, source.");
        put("الرئيسية", "Home");
        put("الصحيحة:", "Right answer:");
        put("العربية", "العربية");
        put("العودة للرئيسية", "Back to home");
        put("الكاتاكانا", "Katakana");
        put("الكل", "All");
        put("الكلمات", "Words");
        put("اللغة والتطبيق", "Language and app");
        put("المجموعات: ", "Groups: ");
        put("المجموعة", "Group");
        put("المدغمة", "Voiced");
        put("المراجعة", "Review");
        put("المركبة", "Combined");
        put("المزيد (", "More (");
        put("المصدر", "Source");
        put("المصدر: ", "Source: ");
        put("المفردات", "Vocabulary");
        put("الملف ليس نسخة صالحة: ", "That file is not a valid backup: ");
        put("الملفات الكبيرة تأخذ لحظات. لا تغلق الشاشة.", "Large files take a moment. Keep this screen open.");
        put("النتيجة", "Result");
        put("النسخ الاحتياطي", "Backup");
        put("النسخة", "Version");
        put("النطق: صوت إنجليزي (لا يوجد صوت ياباني مثبت)", "Voice: English (no Japanese voice installed)");
        put("النطق: صوت ياباني", "Voice: Japanese");
        put("النوع", "Type");
        put("الهيراغانا", "Hiragana");
        put("الوضع الليلي", "Night mode");
        put("اليوم", "today");
        put("امسح", "Clear");
        put("بطاقات جديدة يوميا", "New cards per day");
        put("بعد ", "after ");
        put("بعد يوم", "after a day");
        put("بعد يومين", "after two days");
        put("بلا مصدر: ", "No source: ");
        put("بلا نطق: ", "No reading: ");
        put("بيانات ترتيب الضربات من مشروع KanjiVG (kanjivg.tagaini.net)، ", "Stroke data from the KanjiVG project (kanjivg.tagaini.net), ");
        put("تأكد من وجود الحقلين japanese و meaning_ar في كل سطر.", "Make sure every row has japanese and meaning_ar.");
        put("تحتاج 4 عناصر متعلمة على الأقل", "You need at least 4 studied items");
        put("تحتاج مراجعة", "Needs review");
        put("تحقق", "Check");
        put("تدرّب على الكتابة", "Practise writing");
        put("تذكير لمراجعة الحروف والمفردات", "A reminder to review kana and vocabulary");
        put("تذكير يومي بمراجعة الحروف اليابانية", "A daily reminder to review your Japanese kana");
        put("ترتيب الضربات", "Stroke order");
        put("ترتيب الضربات من KanjiVG (CC BY-SA 3.0). لا تقييم آلي، قارن بعينك.", "Stroke order from KanjiVG (CC BY-SA 3.0). No automatic scoring, compare by eye.");
        put("ترتيب الكتابة", "Stroke order");
        put("تصدير نسخة إلى ملف", "Export a backup to a file");
        put("تعذر", "Could not");
        put("تعذر الاستعادة", "Could not restore");
        put("تعذر التصدير", "Could not export");
        put("تعذر القراءة", "Could not read");
        put("تعذر تحليل الملف: ", "Could not read the file: ");
        put("تم", "Done");
        put("تم تجاهل ", "Skipped ");
        put("تمارين الكتابة", "Writing practice");
        put("تنبيهات", "Warnings");
        put("جارٍ تحليل ", "Reading ");
        put("جارٍ حفظ ", "Saving ");
        put("جارٍ قراءة الملف...", "Reading the file...");
        put("المفردات الكاملة مدمجة في التطبيق", "The full vocabulary is built in");
        put("٨٬١٠٧ كلمة من N5 إلى N1 مثبتة مسبقا. الاستيراد لإضافة ملفك الخاص، والمكرر يُرفض.", "8,107 words from N5 to N1 are already installed. Import is for your own files, and duplicates are refused.");
        put("كلمة", "word");
        put("جارٍ تجهيز المفردات...", "Preparing the vocabulary...");
        put(" كلمة حتى الآن", " words so far");
        put("لم تُحمَّل مفردات على هذا الجهاز. أعد المحاولة، أو استورد ملفا.", "No vocabulary is loaded on this device. Try again, or import a file.");
        put("تم تجهيز المفردات", "Vocabulary ready");
        put("جديدة", "new");
        put("جلسة أخرى", "Another session");
        put("جيد، راجع الأخطاء", "Good, review the mistakes");
        put("جيدة", "Good");
        put("حذف", "Delete");
        put("حروف جديدة تدخل المراجعة كل يوم", "New characters enter review each day");
        put("حروفي اليابانية", "My Japanese Letters");
        put("حسنا", "OK");
        put("حُفظت ", "Saved ");
        put("حُفظت النسخة في الملف الذي اخترته.", "The backup was written to the file you chose.");
        put("خطوة واحدة", "one step");
        put("خطوتان", "two steps");
        put("راجع الأخطاء", "Review the mistakes");
        put("راجع بضع بطاقات أو أضف مجموعة مفردات، ثم عد للاختبار.", "Review a few cards or add a vocabulary group, then come back to the quiz.");
        put("راجعت ", "Reviewed ");
        put("راجعت كل ما هو مستحق اليوم. يمكنك إضافة كلمات من المفردات أو دراسة حروف جديدة.", "You have reviewed everything due today. You can add words from the vocabulary or study new characters.");
        put("رجوع للرئيسية", "Back to home");
        put("رحلة ألف ميل تبدأ بخطوة", "A journey of a thousand miles begins with one step");
        put("ستدخل ", "");
        put("سهلة", "Easy");
        put("سيتم حذف جميع بياناتك", "All your data will be deleted");
        put("سيُحذف تقدم البطاقات والسلسلة ونتائج الاختبارات. لا يمكن التراجع.", "Card progress, the streak and quiz results will be deleted. This cannot be undone.");
        put("سيُستبدل تقدمك الحالي ومفرداتك المستوردة بمحتوى الملف. لا يمكن التراجع.", "Your current progress and imported words will be replaced by the file. This cannot be undone.");
        put("شاهد", "Watch");
        put("شهر أو أكثر", "a month or more");
        put("صعبة", "Hard");
        put("عدد البطاقات الجديدة يوميا", "New cards per day");
        put("عدد الخطوات", "Number of strokes");
        put("عرض الكلمات", "Show the words");
        put("غدا", "tomorrow");
        put("قارن بالدليل", "Compare with the guide");
        put("قبل ", "before ");
        put("كاتاكانا", "Katakana");
        put("كتابتي", "My writing");
        put("كل الكلمات", "All words");
        put("كل كلمة فيها حقل «المصدر». الكلمات التجريبية مصدرها «تجريبي - يحتاج مراجعة»، فاستبدلها بكلماتك من شاشة الاستيراد.", "Every word carries a «source». The demo words are marked «demo - needs review», replace them with your own from the import screen.");
        put("كلمات محفوظة", "Words learned");
        put("كيف كانت؟ التقييم يحدد موعدها التالي", "How was it? The rating sets when it comes back");
        put("كيف يكون الملف", "What the file looks like");
        put("لا اختبارات بعد", "No quizzes yet");
        put("لا بطاقات مستحقة، ومراجعة قصيرة تكفي للحفاظ على السلسلة", "Nothing is due, and a short review keeps the streak alive");
        put("لا توجد بيانات حروف.", "No character data.");
        put("لا توجد بيانات ضربات لهذا الحرف.", "No stroke data for this character.");
        put("لا شيء مستحق الآن", "Nothing is due now");
        put("لا كلمات في هذه المجموعة", "No words in this group");
        put("لا كلمات في هذه المجموعة بعد. استورد ملفا من زر الاستيراد أعلى الشاشة.", "No words in this group yet. Import a file from the import button at the top.");
        put("لا مفردات بعد", "No vocabulary yet");
        put("لا نقاط ضعف مسجلة بعد. أخطاؤك في الاختبار تظهر هنا.", "No weak points recorded yet. Your quiz mistakes appear here.");
        put("لا يوجد تطبيق لاختيار الملفات على هذا الجهاز.", "There is no file picker on this device.");
        put("لا يوجد تطبيق لحفظ الملفات على هذا الجهاز.", "There is no file saver on this device.");
        put("لا يوجد رسم", "No drawing");
        put("لا يوجد محرك نطق على هذا الجهاز", "No speech engine on this device");
        put("لاحقاً", "Later");
        put("لديك ", "You have ");
        put("لديك بطاقة واحدة مستحقة اليوم", "You have one card due today");
        put("لغة الواجهة", "Interface language");
        put("لغة الواجهة: ", "Interface language: ");
        put("لم أجد كلمات صالحة", "I found no usable words");
        put("لم أستطع قراءة الملف. جرّب ملفا نصيا صغيرا بترميز UTF-8.", "I could not read that file. Try a small UTF-8 text file.");
        put("لم أستطع كتابة الملف: ", "I could not write the file: ");
        put("ما معناه أو نطقه بالعربية؟", "What does it mean in Arabic?");
        put("محفوظ ", "saved ");
        put("مراجعة اليوم", "Today's review");
        put("مراجعة هذا الأسبوع", "This week's reviews");
        put("مرحبًا،", "Hello,");
        put("مركّب", "combined");
        put("معاينة ", "Preview of ");
        put("معدّل", "voiced");
        put("مكررة مع كلمات موجودة: ", "Already in your words: ");
        put("ملاحظة", "Note");
        put("ملف الحروف", "Kana file");
        put("ملف المفردات", "Vocabulary file");
        put("من شاشة المفردات اضغط «أضف المجموعة إلى المراجعة»، ثم عد للاختبار.", "On the vocabulary screen tap «Add to review», then come back to the quiz.");
        put("من ملف JSON أو CSV على الجهاز", "From a JSON or CSV file on this device");
        put("نتائج الاختبارات", "Quiz results");
        put("نسبة الإتقان", "Mastery");
        put("نسيتها", "Forgot it");
        put("نفس الكتابة اليابانية تكررت: ", "The same Japanese spelling repeats: ");
        put("نقاط الضعف", "Weak points");
        put("نوع الاختبار", "Quiz type");
        put("هيا نتعلم اليابانية", "Let's learn Japanese");
        put("هيراغانا", "Hiragana");
        put("و ", "and ");
        put("وقت التذكير", "Reminder time");
        put("وقت مراجعة الحروف اليابانية", "Time to review your Japanese kana");
        put("يومان", "two days");
        put("يُعد الحرف أو الكلمة محفوظا عندما تصبح مراجعته القادمة بعد 6 أيام أو أكثر.", "A character or word counts as learned when its next review is 6 days away or more.");
    }

    private static void put(String ar, String en) {
        EN.put(ar, en);
    }
}
