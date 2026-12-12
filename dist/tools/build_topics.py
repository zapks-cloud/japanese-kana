# -*- coding: utf-8 -*-
"""Assigns a topic to every bundled word from sources, never from a guess.

Order: numbers and counters (part of speech), the closed sets that can be enumerated exactly
(days and dates, family, greetings, colours and shapes), then JMdict field tags, then the
part of speech for adjectives and verbs. Anything left goes to «غير مصنف».
"""
import json, os, re

V = os.path.expanduser('~/nihongo/vendor')
BASE = os.path.join(V, 'vocab_base.json')
JMD = os.path.join(V, 'jmdict', 'full.json')

# ---- JMdict field tags, per headword
FIELD_TOPIC = {
    'food': 'الطعام',
    'anat': 'الجسم والصحة', 'med': 'الجسم والصحة',
    'zool': 'الحيوانات',
    'bot': 'الطبيعة والطقس', 'geogr': 'الطبيعة والطقس',
    'geol': 'الطبيعة والطقس', 'astron': 'الطبيعة والطقس',
    'archit': 'المنزل',
}

def scan_fields(path):
    """Streams the big JMdict file and keeps the field tags of each headword."""
    data = open(path, encoding='utf-8').read()
    out = {}
    i = 0
    n = len(data)
    while True:
        i = data.find('{"id":', i)
        if i < 0:
            break
        # brace match to the end of this entry
        depth = 0
        j = i
        in_str = False
        esc = False
        while j < n:
            c = data[j]
            if in_str:
                if esc:
                    esc = False
                elif c == '\\':
                    esc = True
                elif c == '"':
                    in_str = False
            else:
                if c == '"':
                    in_str = True
                elif c == '{':
                    depth += 1
                elif c == '}':
                    depth -= 1
                    if depth == 0:
                        j += 1
                        break
            j += 1
        chunk = data[i:j]
        i = j
        if '"field"' not in chunk:
            continue
        try:
            e = json.loads(chunk)
        except Exception:
            continue
        fields = set()
        for s in e.get('sense', []):
            for f in s.get('field', []) or []:
                fields.add(f)
        if not fields:
            continue
        for k in e.get('kanji', []) or []:
            out.setdefault(k['text'], set()).update(fields)
        for k in e.get('kana', []) or []:
            out.setdefault(k['text'], set()).update(fields)
    return out

SCHOOL_WORK = set('学校 学生 先生 教室 授業 宿題 試験 勉強 大学 高校 中学校 小学校 会社 仕事 会議 社長 社員 会社員 銀行 病院 図書館 公園 教室 校長 教授 講義 卒業 入学 就職 給料 職場 事務所 工場 店 店員 客 部長 課長 先輩 後輩 同僚 面接 説明 報告 資料 書類 電話 番号'.split())
TRAVEL = set('電車 車 自動車 自転車 バス タクシー 飛行機 船 駅 空港 切符 旅行 地図 道 通り 交差点 橋 ホテル 荷物 かばん スーツケース 出発 到着 乗る 降りる 乗り換え 時間表 座席 観光 案内 迷う 近い 遠い 着く 出かける 帰る 向かう 港 道路 高速 駐車場'.split())
HOME = set('家 うち 部屋 台所 風呂 お風呂 窓 ドア 机 椅子 ベッド 冷蔵庫 テレビ 電話 電気 水道 ガス 庭 壁 床 屋根 階段 玄関 トイレ 押し入れ 棚 鍵 電気製品 洗濯 掃除 料理 住む 引っ越す 建物 アパート マンション 寮'.split())
BODY_HEALTH = set('体 頭 顔 目 耳 鼻 口 歯 手 足 指 腕 背中 腹 首 心 血 髪 病気 風邪 熱 薬 医者 病院 怪我 痛い 痛み 健康 元気 太る 痩せる 治る 診察 注射 入院 手術 息 声'.split())
ANIMALS = set('犬 猫 鳥 魚 虫 馬 牛 豚 羊 鶏 兎 鼠 熊 猿 象 虎 蛇 蛙 蝶 蚊 蜂 動物 ペット 飼う 羽 匹 動物園'.split())
NATURE = set('山 川 海 空 空気 水 火 土 石 木 花 草 森 林 湖 池 島 星 月 太陽 雨 雪 風 雲 天気 気温 台風 地震 嵐 晴れ 曇り 霧 雷 自然 景色 春 夏 秋 冬 季節'.split())
FOOD = set('ごはん 米 パン 肉 魚 野菜 果物 卵 牛乳 お茶 水 コーヒー ジュース お酒 ビール ワイン 砂糖 塩 醤油 油 バター チーズ りんご みかん バナナ 野菜 料理 朝ごはん 昼ごはん 晩ごはん 弁当 食べ物 飲み物 味 甘い 辛い 塩辛い おいしい まずい 食べる 飲む 料理する 食堂 レストラン カフェ メニュー'.split())

DAYS = set('月曜日 火曜日 水曜日 木曜日 金曜日 土曜日 日曜日 今日 明日 昨日 毎日 毎週 毎月 毎年 今朝 今晩 今週 来週 先週 今年 来年 去年 時 分 秒 時間 日 月 年 週 朝 昼 夜 晩 午前 午後 夕方 夜中 春 夏 秋 冬 季節 誕生日 曜日'.split())
FAMILY = set('家族 母 父 両親 兄 姉 弟 妹 お母さん お父さん お兄さん お姉さん 息子 娘 子供 夫 妻 主人 家内 祖母 祖父 おばあさん おじいさん おじさん おばさん いとこ 親 赤ちゃん 家庭'.split())
GREETING = set('こんにちは こんばんは おはよう ありがとう すみません さようなら はじめまして いただきます ごちそうさま おやすみ もしもし どうぞ どうも はい いいえ ええ おげんき よろしく 失礼 お願い'.split())
COLOR = set('赤 青 白 黒 黄色 緑 茶色 灰色 紫 色 赤い 青い 白い 黒い 丸 四角 三角 形 丸い 四角い'.split())

CURATED = [
    ('الأرقام', None),
    ('الأيام والوقت', DAYS),
    ('العائلة', FAMILY),
    ('التحيات والتعارف', GREETING),
    ('الألوان والأشكال', COLOR),
    ('المدرسة والعمل', SCHOOL_WORK),
    ('السفر والمواصلات', TRAVEL),
    ('المنزل', HOME),
    ('الجسم والصحة', BODY_HEALTH),
    ('الحيوانات', ANIMALS),
    ('الطبيعة والطقس', NATURE),
    ('الطعام', FOOD),
]

def topic_of(row, fields):
    ja = row['japanese']
    pos = (row.get('pos') or '')
    if pos.startswith('عدد') or pos.startswith('عداد'):
        return 'الأرقام'
    for name, words in CURATED:
        if words and ja in words:
            return name
    if ja in DAYS:
        return 'الأيام والوقت'
    if ja in FAMILY:
        return 'العائلة'
    if ja in GREETING:
        return 'التحيات والتعارف'
    if ja in COLOR:
        return 'الألوان والأشكال'
    for f in sorted(fields or []):
        t = FIELD_TOPIC.get(f)
        if t:
            return t
    if pos.startswith('صفة'):
        return 'الصفات'
    if pos.startswith('فعل'):
        return 'الأفعال اليومية'
    return 'غير مصنف'

rows = json.load(open(BASE, encoding='utf-8'))
fields = scan_fields(JMD)
print('headwords with field tags:', len(fields))

for r in rows:
    f = fields.get(r['japanese'])
    if f is None:
        f = fields.get(r.get('reading_ja') or '')
    r['topic'] = topic_of(r, f)

import collections
c = collections.Counter(r['topic'] for r in rows)
for k, v in c.most_common():
    print(k, v)
json.dump(rows, open(os.path.join(V, 'vocab_topics.json'), 'w', encoding='utf-8'), ensure_ascii=False)
print('written vocab_topics.json')
