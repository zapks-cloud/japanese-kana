# -*- coding: utf-8 -*-
"""Regenerates kana.json with the Arabic-letter reading scheme requested by the user:
   し = شي، ち = تشي، つ = تسُو (damma only where it separates u from o)."""
import json, collections, os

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

ONSET = {
 "k":"ك","g":"گ","s":"س","z":"ز","t":"ت","d":"د","n":"ن","h":"ه","b":"ب","p":"پ",
 "m":"م","y":"ي","r":"ر","w":"و","j":"ج","f":"ف","sh":"ش","ch":"تش","ts":"تس",
 "ky":"كْي","gy":"گْي","ny":"نْي","hy":"هْي","my":"مْي","ry":"رْي","by":"بْي","py":"پْي",
}
VOWEL = {"a":"ا","i":"ي","u":"ُو","e":"يه","o":"و"}
CARRIER = {"a":"آ","i":"إي","u":"أُو","e":"إيه","o":"أو"}
SPECIAL = {"dji":"جي","dzu":"زُو"}

def translit(romaji):
    if romaji in SPECIAL:
        return SPECIAL[romaji]
    if romaji == "n":
        return "ن"
    if romaji == "wo":
        return "أو"
    v = romaji[-1]
    o = romaji[:-1]
    if o == "":
        return CARRIER[v]
    return ONSET[o] + VOWEL[v]

notes = {
 "dji": "تُنطق اليوم مثل じ (جي)، ويُفرّق بينهما في الكتابة فقط.",
 "dzu": "تُنطق اليوم مثل ず (زُو)، ويُفرّق بينهما في الكتابة فقط.",
 "wo": "تُنطق «أو»، وتُكتب を فقط كأداة في الجملة.",
 "n": "نون مستقلة تُنطق «ن».",
 "ji": "نفس نطق ぢ (جي).",
 "zu": "نفس نطق づ (زُو).",
 "shi": "تُنطق «شي» لا «سي».",
 "chi": "تُنطق «تشي» لا «تي».",
 "tsu": "تُنطق «تسُو»، بصوت تس.",
 "fu": "بين الفاء والهاء، أقرب إلى «فو».",
}

kana = []
def add(script, kind, row_id, row_ar, items):
    for romaji, hira, kata in items:
        ch = hira if script == "hiragana" else kata
        kana.append({
            "id": ("h-" if script == "hiragana" else "k-") + row_id + "-" + romaji,
            "script": script, "kind": kind, "row": row_id, "row_ar": row_ar,
            "char": ch, "romaji": romaji, "ar": translit(romaji),
            "tts_ja": ch, "tts_en": ("n" if romaji == "n" else romaji),
            "note": notes.get(romaji, ""),
            "المصدر": "الجدول القياسي (五十音)" if kind != "yoon" else "الجدول القياسي (拗音)",
        })

for script in ("hiragana", "katakana"):
    for rid, rar, items in base_rows: add(script, "base", rid, rar, items)
    for rid, rar, items in dakuten_rows: add(script, "dakuten", rid, rar, items)
    for rid, rar, items in yoon_rows: add(script, "yoon", rid, rar, items)

ids = [k["id"] for k in kana]
assert len(ids) == len(set(ids))
for k in kana:
    assert k["char"] and k["romaji"] and k["ar"]

data = json.load(open('app/assets/kana.json', encoding='utf-8'))
data["kana"] = kana
data["meta"]["updated"] = "2026-12-11"
data["meta"]["reading_scheme_ar"] = ("النطق بالحروف العربية: a=ا، i=ي، u=ُو، e=يه، o=و. الضمة في «ُو» وحدها "
    "لفصل u عن o، لأن العربية لا تملك حرفا مستقلا للصوت o. گ للجيم الصلبة وپ للباء المهموسة.")
json.dump(data, open('app/assets/kana.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=1)

print("regenerated", len(kana))
for probe in ["h-sa-shi", "h-ta-chi", "h-ta-tsu", "h-ka-ku", "h-ka-ko", "h-a-u", "h-a-o",
              "h-ha-fu", "h-ya-yo", "h-kya-kyu", "h-kya-kyo", "h-sha-sha", "h-ta-to", "h-n-n"]:
    k = [x for x in kana if x["id"] == probe][0]
    print(probe, k["char"], k["romaji"], k["ar"])
dups = collections.Counter((k["script"], k["ar"]) for k in kana)
print("collisions per script:", {s: sum(1 for (sc, a), n in dups.items() if sc == s and n > 1) for s in ("hiragana", "katakana")})
