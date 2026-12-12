# -*- coding: utf-8 -*-
import json, os, re

ASSETS = os.path.expanduser('~/nihongo/app/assets')
kana = json.load(open(os.path.join(ASSETS, 'kana.json'), encoding='utf-8'))['kana']
AR = {}
ROMAJI = {}
for k in kana:
    AR[k['char']] = k['ar']
    ROMAJI[k['char']] = k['romaji']

def vowel_of(romaji):
    for v in 'aiueo':
        if romaji.endswith(v):
            return v
    return ''

# words whose reading is not in the bundled JMdict index (standard, elementary readings)
WORD_READING = {
    'こんにちは': 'こんにちわ',
    'こんばんは': 'こんばんわ',
}

OVERRIDE = {
    '何時': 'なんじ',
    '日本人': 'にほんじん', 'モロッコ人': 'モロッコじん', '田中': 'たなか',
    '飲みます': 'のみます', '食べます': 'たべます', '行きます': 'いきます',
    '帰ります': 'かえります', '日本語': 'にほんご', '勉強します': 'べんきょうします',
    '見ます': 'みます', '読みます': 'よみます', '七時': 'しちじ', '起きます': 'おきます',
    '十一時': 'じゅういちじ', '寝ます': 'ねます', '朝ごはん': 'あさごはん',
    '来ます': 'きます', '分かります': 'わかります',
}

# kana the table does not cover on its own
AR.update({'っ': '', 'ー': '', 'ん': 'ن', 'ッ': '', 'ン': 'ن', '　': ' '})

VOWELS = set('اويآإأى')

# kana that lengthen the vowel before them instead of adding a syllable
LONG_PAIRS = {
    'う': 'ou', 'ウ': 'ou',
    'い': 'ei', 'イ': 'ei',
    'あ': 'a', 'ア': 'a',
    'え': 'e', 'エ': 'e',
    'お': 'o', 'オ': 'o',
}

# readings for words that contain kanji, taken from the bundled JMdict vocabulary
_vocab = json.load(open(os.path.join(ASSETS, 'vocabulary-jlpt-full.json'), encoding='utf-8'))['words']
KANJI_READING = {}
for _w in _vocab:
    KANJI_READING.setdefault(_w['japanese'], _w['reading_ja'])

def translit_word(w):
    out = ''
    geminate = False
    prev_vowel = ''
    i = 0
    while i < len(w):
        ch = w[i]
        if ch in ('っ', 'ッ'):
            geminate = True
            i += 1
            continue
        if ch in ('ー', '－'):
            for back in range(len(out) - 1, -1, -1):
                if out[back] in VOWELS:
                    out += out[back]
                    break
            i += 1
            continue
        two = w[i:i + 2]
        if two in AR and len(two) == 2:
            piece, rom, used = AR[two], ROMAJI.get(two, ''), 2
        elif ch in AR:
            piece, rom, used = AR[ch], ROMAJI.get(ch, ''), 1
        else:
            piece, rom, used = '', '', 1
        v = vowel_of(rom)
        # a long vowel: the same vowel written again after a vowel of that colour
        if ch in LONG_PAIRS and prev_vowel and prev_vowel in LONG_PAIRS[ch]:
            out = out
            i += used
            prev_vowel = v
            continue
        if geminate and piece:
            piece = piece[0] + piece
            geminate = False
        out += piece
        prev_vowel = v
        i += used
    return out

PARTICLE = {'は': 'وا', 'を': 'أو', 'へ': 'إي'}

KANA_ONLY = re.compile(r'^[\u3040-\u30ffー]+$')

def reading(words):
    parts = []
    missing = []
    for w in words:
        if w in PARTICLE:
            parts.append(PARTICLE[w])
            continue
        src = w
        if w in WORD_READING:
            src = WORD_READING[w]
        elif not KANA_ONLY.match(w):
            src = OVERRIDE.get(w, '') or KANJI_READING.get(w, '')
            if not src:
                missing.append(w)
        parts.append(translit_word(src) if src else '')
    if missing:
        print('  no reading for:', missing)
    return ' '.join(p for p in parts if p)

S = []
def add(group, japanese, words, meaning_ar):
    S.append({
        'japanese': japanese,
        'words': words,
        'reading_ar': reading(words),
        'meaning_ar': meaning_ar,
        'group': group,
        'source': 'مضمّن - يحتاج مراجعة',
    })

# ---------------- التعارف
add('introductions', 'わたしは学生です', ['わたし', 'は', '学生', 'です'], 'أنا طالب.')
add('introductions', 'わたしは日本人です', ['わたし', 'は', '日本人', 'です'], 'أنا ياباني.')
add('introductions', 'はじめまして', ['はじめまして'], 'تشرفنا بلقائك (في أول لقاء).')
add('introductions', 'わたしの名前はアリです', ['わたし', 'の', '名前', 'は', 'アリ', 'です'], 'اسمي علي.')
add('introductions', 'どうぞよろしく', ['どうぞ', 'よろしく'], 'أرجو أن نكون على وفاق (تحية في أول لقاء).')
add('introductions', 'これはわたしの友達です', ['これ', 'は', 'わたし', 'の', '友達', 'です'], 'هذا صديقي.')
add('introductions', 'わたしは先生です', ['わたし', 'は', '先生', 'です'], 'أنا مدرّس.')
add('introductions', 'あの人はだれですか', ['あの', '人', 'は', 'だれ', 'です', 'か'], 'من ذلك الشخص؟')
add('introductions', 'わたしはモロッコ人です', ['わたし', 'は', 'モロッコ人', 'です'], 'أنا مغربي.')
add('introductions', 'こちらは田中さんです', ['こちら', 'は', '田中', 'さん', 'です'], 'هذا السيد تاناكا.')

# ---------------- التحيات
add('greetings', 'おはようございます', ['おはよう', 'ございます'], 'صباح الخير.')
add('greetings', 'こんにちは', ['こんにちは'], 'مرحبًا (تحية النهار).')
add('greetings', 'こんばんは', ['こんばんは'], 'مساء الخير.')
add('greetings', 'おやすみなさい', ['おやすみ', 'なさい'], 'تصبح على خير.')
add('greetings', 'ありがとうございます', ['ありがとう', 'ございます'], 'شكرًا جزيلا.')
add('greetings', 'すみません', ['すみません'], 'عفوًا / المعذرة.')
add('greetings', 'さようなら', ['さようなら'], 'إلى اللقاء.')
add('greetings', 'いただきます', ['いただきます'], 'بسم الله (تُقال قبل الأكل).')
add('greetings', 'ごちそうさまでした', ['ごちそう', 'さまでした'], 'شكرًا على الطعام (بعد الأكل).')
add('greetings', 'おげんきですか', ['おげんき', 'です', 'か'], 'كيف حالك؟')

# ---------------- الحياة اليومية
add('daily', '水を飲みます', ['水', 'を', '飲みます'], 'أشرب الماء.')
add('daily', 'ごはんを食べます', ['ごはん', 'を', '食べます'], 'آكل الطعام.')
add('daily', '学校へ行きます', ['学校', 'へ', '行きます'], 'أذهب إلى المدرسة.')
add('daily', 'うちへ帰ります', ['うち', 'へ', '帰ります'], 'أعود إلى البيت.')
add('daily', '日本語を勉強します', ['日本語', 'を', '勉強します'], 'أدرس اللغة اليابانية.')
add('daily', 'テレビを見ます', ['テレビ', 'を', '見ます'], 'أشاهد التلفاز.')
add('daily', '本を読みます', ['本', 'を', '読みます'], 'أقرأ كتابًا.')
add('daily', '七時に起きます', ['七時', 'に', '起きます'], 'أستيقظ في الساعة السابعة.')
add('daily', '十一時に寝ます', ['十一時', 'に', '寝ます'], 'أنام في الساعة الحادية عشرة.')
add('daily', '朝ごはんを食べます', ['朝ごはん', 'を', '食べます'], 'آكل الفطور.')

# ---------------- الأسئلة البسيطة
add('questions', 'これは何ですか', ['これ', 'は', '何', 'です', 'か'], 'ما هذا؟')
add('questions', 'あれは何ですか', ['あれ', 'は', '何', 'です', 'か'], 'ما ذاك؟')
add('questions', 'あなたは学生ですか', ['あなた', 'は', '学生', 'です', 'か'], 'هل أنت طالب؟')
add('questions', 'トイレはどこですか', ['トイレ', 'は', 'どこ', 'です', 'か'], 'أين الحمام؟')
add('questions', 'これはいくらですか', ['これ', 'は', 'いくら', 'です', 'か'], 'بكم هذا؟')
add('questions', 'だれですか', ['だれ', 'です', 'か'], 'من؟')
add('questions', 'いつ来ますか', ['いつ', '来ます', 'か'], 'متى ستأتي؟')
add('questions', '何時ですか', ['何時', 'です', 'か'], 'كم الساعة؟')
add('questions', '水はありますか', ['水', 'は', 'あります', 'か'], 'هل يوجد ماء؟')
add('questions', '日本語が分かりますか', ['日本語', 'が', '分かります', 'か'], 'هل تفهم اليابانية؟')

doc = {
    'meta': {
        'version': 1,
        'name_ar': 'جمل مضمّنة',
        'note_ar': 'جمل بسيطة جدا ومتفق عليها، موزعة على أربع مجموعات. كل جملة: japanese و words (كلمات الجملة بالترتيب) و reading_ar و meaning_ar و group و source. كل جملة مضمّنة مصدرها «مضمّن - يحتاج مراجعة»، ويمكنك تعديل النطق أو المعنى من داخل التطبيق.',
        'count': len(S),
        'schema': {'japanese': 'الكتابة اليابانية', 'words': 'كلمات الجملة بالترتيب', 'reading_ar': 'النطق بالحروف العربية', 'meaning_ar': 'المعنى بالعربية', 'group': 'معرّف المجموعة', 'source': 'المصدر'},
    },
    'groups': [
        {'id': 'introductions', 'ar': 'التعارف', 'order': 1},
        {'id': 'greetings', 'ar': 'التحيات', 'order': 2},
        {'id': 'daily', 'ar': 'الحياة اليومية', 'order': 3},
        {'id': 'questions', 'ar': 'الأسئلة البسيطة', 'order': 4},
    ],
    'sentences': S,
}
json.dump(doc, open(os.path.join(ASSETS, 'sentences.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print('sentences', len(S))
for s in S[:6]:
    print(s['japanese'], '|', s['reading_ar'], '|', s['meaning_ar'])

# ---------------- particles (grammar) ----------------
def ex(japanese, words, meaning):
    return {'japanese': japanese, 'reading_ar': reading(words), 'meaning_ar': meaning}

P = [
    {'id': 'p-wa', 'char': 'は', 'reading_ar': 'وا', 'name_ar': 'علامة الموضوع',
     'explanation_ar': 'توضع بعد الكلمة التي نتحدث عنها في الجملة، فتجعلها موضوع الكلام. تُنطق «وا» ولا تُنطق «ها» عندما تكون أداة.',
     'examples': [ex('わたしは学生です', ['わたし', 'は', '学生', 'です'], 'أنا طالب.'),
                  ex('これは本です', ['これ', 'は', '本', 'です'], 'هذا كتاب.')]},
    {'id': 'p-wo', 'char': 'を', 'reading_ar': 'أو', 'name_ar': 'علامة المفعول',
     'explanation_ar': 'توضع بعد الكلمة التي يقع عليها الفعل (المفعول به). تُنطق «أو».',
     'examples': [ex('水を飲みます', ['水', 'を', '飲みます'], 'أشرب الماء.'),
                  ex('本を読みます', ['本', 'を', '読みます'], 'أقرأ كتابًا.')]},
    {'id': 'p-ni', 'char': 'に', 'reading_ar': 'ني', 'name_ar': 'الزمان والمكان',
     'explanation_ar': 'تحدد الزمن الذي يقع فيه الفعل، أو الجهة التي نتجه إليها. تقابل «في» و«إلى».',
     'examples': [ex('七時に起きます', ['七時', 'に', '起きます'], 'أستيقظ في الساعة السابعة.'),
                  ex('学校に行きます', ['学校', 'に', '行きます'], 'أذهب إلى المدرسة.')]},
    {'id': 'p-de', 'char': 'で', 'reading_ar': 'ديه', 'name_ar': 'مكان الفعل والوسيلة',
     'explanation_ar': 'تحدد المكان الذي يحدث فيه الفعل، أو الوسيلة التي تم بها. تقابل «في» (مكان الحدث) و«بواسطة».',
     'examples': [ex('うちで食べます', ['うち', 'で', '食べます'], 'آكل في البيت.'),
                  ex('電車で行きます', ['電車', 'で', '行きます'], 'أذهب بالقطار.')]},
    {'id': 'p-no', 'char': 'の', 'reading_ar': 'نو', 'name_ar': 'الإضافة والملكية',
     'explanation_ar': 'تربط اسمين: الأول يملك أو يصف الثاني. تقابل «ال» الإضافة في العربية مثل «كتاب الولد».',
     'examples': [ex('わたしの本', ['わたし', 'の', '本'], 'كتابي.'),
                  ex('日本語の先生', ['日本語', 'の', '先生'], 'مدرّس اللغة اليابانية.')]},
    {'id': 'p-ka', 'char': 'か', 'reading_ar': 'كا', 'name_ar': 'أداة الاستفهام',
     'explanation_ar': 'توضع في آخر الجملة وتحولها إلى سؤال، بدون تغيير ترتيب الكلمات.',
     'examples': [ex('あなたは学生ですか', ['あなた', 'は', '学生', 'です', 'か'], 'هل أنت طالب؟'),
                  ex('これは何ですか', ['これ', 'は', '何', 'です', 'か'], 'ما هذا؟')]},
]

pdoc = {
    'meta': {
        'version': 1,
        'name_ar': 'أدوات الجملة الأساسية',
        'note_ar': 'ست أدوات أساسية، لكل أداة شرح قصير ومثالان. المصدر «مضمّن - يحتاج مراجعة».',
        'count': len(P),
        'schema': {'char': 'الأداة', 'reading_ar': 'نطق الأداة', 'name_ar': 'اسمها', 'explanation_ar': 'شرح قصير', 'examples': 'مثالان فيهما japanese و reading_ar و meaning_ar', 'source': 'المصدر'},
    },
    'particles': P,
}
for _p in pdoc['particles']:
    _p['source'] = 'مضمّن - يحتاج مراجعة'
json.dump(pdoc, open(os.path.join(ASSETS, 'particles.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print('particles', len(P))
for _p in P:
    print(_p['char'], _p['reading_ar'], '|', _p['examples'][0]['reading_ar'])
