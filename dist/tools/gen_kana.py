# -*- coding: utf-8 -*-
import json, sys, collections

# --- standard gojuon rows: (row_id, row_ar, [(romaji, hira, kata), ...]) ---
base_rows = [
 ("a", "حروف العلة", [("a","あ","ア"),("i","い","イ"),("u","う","ウ"),("e","え","エ"),("o","お","オ")]),
 ("ka","صف الكاف (ك)", [("ka","か","カ"),("ki","き","キ"),("ku","く","ク"),("ke","け","ケ"),("ko","こ","コ")]),
 ("sa","صف السين (س)", [("sa","さ","サ"),("shi","し","シ"),("su","す","ス"),("se","せ","セ"),("so","そ","ソ")]),
 ("ta","صف التاء (ت)", [("ta","た","タ"),("chi","ち","チ"),("tsu","つ","ツ"),("te","て","テ"),("to","と","ト")]),
 ("na","صف النون (ن)", [("na","な","ナ"),("ni","に","ニ"),("nu","ぬ","ヌ"),("ne","ね","ネ"),("no","の","ノ")]),
 ("ha","صف الهاء (ه)", [("ha","は","ハ"),("hi","ひ","ヒ"),("fu","ふ","フ"),("he","へ","ヘ"),("ho","ほ","ホ")]),
 ("ma","صف الميم (م)", [("ma","ま","マ"),("mi","み","ミ"),("mu","む","ム"),("me","め","メ"),("mo","も","モ")]),
 ("ya","صف الياء (ي)", [("ya","や","ヤ"),("yu","ゆ","ユ"),("yo","よ","ヨ")]),
 ("ra","صف الراء (ر)", [("ra","ら","ラ"),("ri","り","リ"),("ru","る","ル"),("re","れ","レ"),("ro","ろ","ロ")]),
 ("wa","صف الواو (و)", [("wa","わ","ワ"),("wo","を","ヲ")]),
 ("n","حرف النون المستقل (ん)", [("n","ん","ン")]),
]

dakuten_rows = [
 ("ga","صف الگاف المفوّتة (が)", [("ga","が","ガ"),("gi","ぎ","ギ"),("gu","ぐ","グ"),("ge","げ","ゲ"),("go","ご","ゴ")]),
 ("za","صف الزاي المفوّتة (ざ)", [("za","ざ","ザ"),("ji","じ","ジ"),("zu","ず","ズ"),("ze","ぜ","ゼ"),("zo","ぞ","ゾ")]),
 ("da","صف الدال المفوّتة (だ)", [("da","だ","ダ"),("dji","ぢ","ヂ"),("dzu","づ","ヅ"),("de","で","デ"),("do","ど","ド")]),
 ("ba","صف الباء المفوّتة (ば)", [("ba","ば","バ"),("bi","び","ビ"),("bu","ぶ","ブ"),("be","べ","ベ"),("bo","ぼ","ボ")]),
 ("pa","صف الباء المهموسة (ぱ)", [("pa","ぱ","パ"),("pi","ぴ","ピ"),("pu","ぷ","プ"),("pe","ぺ","ペ"),("po","ぽ","ポ")]),
]

yoon_rows = [
 ("kya","الكاف المركّبة (きゃ)", [("kya","きゃ","キャ"),("kyu","きゅ","キュ"),("kyo","きょ","キョ")]),
 ("sha","السين المركّبة (しゃ)", [("sha","しゃ","シャ"),("shu","しゅ","シュ"),("sho","しょ","ショ")]),
 ("cha","التاء المركّبة (ちゃ)", [("cha","ちゃ","チャ"),("chu","ちゅ","チュ"),("cho","ちょ","チョ")]),
 ("nya","النون المركّبة (にゃ)", [("nya","にゃ","ニャ"),("nyu","にゅ","ニュ"),("nyo","にょ","ニョ")]),
 ("hya","الهاء المركّبة (ひゃ)", [("hya","ひゃ","ヒャ"),("hyu","ひゅ","ヒュ"),("hyo","ひょ","ヒョ")]),
 ("mya","الميم المركّبة (みゃ)", [("mya","みゃ","ミャ"),("myu","みゅ","ミュ"),("myo","みょ","ミョ")]),
 ("rya","الراء المركّبة (りゃ)", [("rya","りゃ","リャ"),("ryu","りゅ","リュ"),("ryo","りょ","リョ")]),
 ("gya","الگاف المركّبة (ぎゃ)", [("gya","ぎゃ","ギャ"),("gyu","ぎゅ","ギュ"),("gyo","ぎょ","ギョ")]),
 ("ja","الجيم المركّبة (じゃ)", [("ja","じゃ","ジャ"),("ju","じゅ","ジュ"),("jo","じょ","ジョ")]),
 ("bya","الباء المركّبة (びゃ)", [("bya","びゃ","ビャ"),("byu","びゅ","ビュ"),("byo","びょ","ビョ")]),
 ("pya","الباء المهموسة المركّبة (ぴゃ)", [("pya","ぴゃ","ピャ"),("pyu","ぴゅ","ピュ"),("pyo","ぴょ","ピョ")]),
]

onset = {
 "": "", "k":"ك","g":"گ","s":"س","z":"ز","t":"ت","d":"د","n":"ن","h":"ه","b":"ب","p":"پ",
 "m":"م","y":"ي","r":"ر","w":"و","j":"ج","f":"ف","sh":"ش","ch":"تْش","ts":"تْس",
 "dji":"ج","dzu":"ز",
 "ky":"كْي","gy":"گْي","ny":"نْي","hy":"هْي","my":"مْي","ry":"رْي","by":"بْي","py":"پْي",
}
vowel = {"a":"َ","i":"ِ","u":"ُ","e":"ِيه","o":"ُو"}
carrier = {"a":"أَ","i":"إِ","u":"أُ","e":"إِيه","o":"أُو"}

SPECIAL = {"dji":"جِي","dzu":"زُ"}

def translit(romaji):
    if romaji in SPECIAL:
        return SPECIAL[romaji]
    if romaji == "n":
        return "نْ"
    if romaji == "wo":
        return "أُو"
    v = romaji[-1]
    o = romaji[:-1]
    if o == "":
        return carrier[v]
    if o not in onset:
        raise SystemExit("no onset for " + romaji)
    return onset[o] + vowel[v]

notes = {
 "dji": "تُنطق اليوم مثل じ (جِي)، ويُفرّق بينهما في الكتابة فقط.",
 "dzu": "تُنطق اليوم مثل ず (زُ)، ويُفرّق بينهما في الكتابة فقط.",
 "wo": "تُنطق «أُو» (o)، وتُكتب を فقط كأداة في الجملة.",
 "n": "نون مستقلة، تُنطق «نْ».",
 "ji": "نفس نطق ぢ (جِي).",
 "zu": "نفس نطق づ (زُ).",
}

kana = []
def add(script, kind, row_id, row_ar, items):
    for romaji, hira, kata in items:
        ch = hira if script == "hiragana" else kata
        kana.append({
            "id": ("h-" if script == "hiragana" else "k-") + row_id + "-" + romaji,
            "script": script,
            "kind": kind,
            "row": row_id,
            "row_ar": row_ar,
            "char": ch,
            "romaji": romaji,
            "ar": translit(romaji),
            "tts_ja": ch,
            "tts_en": ("n" if romaji=="n" else romaji),
            "note": notes.get(romaji, ""),
            "المصدر": "الجدول القياسي (五十音)" if kind != "yoon" else "الجدول القياسي (拗音)",
        })

for script in ("hiragana","katakana"):
    for rid, rar, items in base_rows: add(script,"base",rid,rar,items)
    for rid, rar, items in dakuten_rows: add(script,"dakuten",rid,rar,items)
    for rid, rar, items in yoon_rows: add(script,"yoon",rid,rar,items)

# integrity checks
ids = [k["id"] for k in kana]
assert len(ids) == len(set(ids)), "duplicate ids"
for k in kana:
    assert k["char"] and k["romaji"] and k["ar"], k
    assert len(k["char"]) in (1,2), k
    assert all(ord(c) > 0x2000 for c in k["char"]), k

by_script = collections.Counter(k["script"] for k in kana)
by_kind = collections.Counter((k["script"], k["kind"]) for k in kana)

data = {
  "meta": {
    "app": "حروفي اليابانية",
    "version": 1,
    "schema": "kana + words",
    "updated": "2026-12-11",
    "note_ar": ("كل الحروف من جدول الغوجوؤن الياباني القياسي (هيراغانا وكاتاكانا) بما فيه الحروف المفوّتة "
                "(が، ざ…) والمركّبة (きゃ، しゃ…). لا توجد كلمات في هذا الملف بعد: أضفها في مصفوفة words "
                "وامنأ الحقول كما في المثال أدناه. كل عنصر فيه حقل «المصدر» لتكتب فيه اسم الدرس أو القناة."),
    "word_schema_ar": ("كل كلمة: {\"id\": \"w-001\", \"char\": \"水\", \"reading\": \"みず\", \"romaji\": \"mizu\", "
                       "\"ar\": \"ماء\", \"ar_reading\": \"مِيزُو\", \"group\": \"n5-1\", \"group_ar\": \"المجموعة الأولى\", "
                       "\"tts_ja\": \"みず\", \"المصدر\": \"اسم الدرس أو القناة\"}"),
  },
  "kana": kana,
  "words": [],
}

out = sys.argv[1]
with open(out, "w", encoding="utf-8") as f:
    json.dump(data, f, ensure_ascii=False, indent=1)
print("total", len(kana), dict(by_script))
for k,v in sorted(by_kind.items()): print(" ", k, v)
print("empty-ar:", [k["id"] for k in kana if not k["ar"]])
