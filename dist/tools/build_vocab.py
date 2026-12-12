import json, os, collections, re

JLPT = '/home/sandbox/nihongo/vendor/jlpt/JLPT_vocab_ALL.json'
INDEX = '/home/sandbox/nihongo/vendor/jmdict/index.json'
OUT = '/home/sandbox/nihongo/vendor/vocab_base.json'

jlpt = json.load(open(JLPT, encoding='utf-8'))
idx = json.load(open(INDEX, encoding='utf-8'))
print('jlpt words', len(jlpt), 'jmdict keys', len(idx))

# kana -> romaji, built from the app's own kana table so the two stay consistent
kana_data = json.load(open('/home/sandbox/nihongo/app/assets/kana.json', encoding='utf-8'))
mora = {}
for k in kana_data['kana']:
    if k['script'] != 'hiragana':
        continue
    mora[k['char']] = k['romaji']
mora['っ'] = 'Q'   # sokuon marker
mora['ー'] = '-'   # long vowel mark
mora['ゃ'] = 'ya'
mora['ゅ'] = 'yu'
mora['ょ'] = 'yo'
mora['ぁ'] = 'a'
mora['ぃ'] = 'i'
mora['ぅ'] = 'u'
mora['ぇ'] = 'e'
mora['ぉ'] = 'o'
for small, full in (('ゃ', 'や'), ('ゅ', 'ゆ'), ('ょ', 'よ')):
    mora[small] = mora[full]
mora.pop('っ', None)
mora['っ'] = 'Q'

def katakana_to_hiragana(text):
    out = []
    for ch in text:
        o = ord(ch)
        if 0x30A1 <= o <= 0x30F6:
            out.append(chr(o - 0x60))
        else:
            out.append(ch)
    return ''.join(out)


def romaji(reading):
    reading = katakana_to_hiragana(reading)
    out = []
    i = 0
    n = len(reading)
    while i < n:
        ch = reading[i]
        if ch == 'っ':
            out.append('Q')
            i += 1
            continue
        if ch == 'ー':
            out.append('-')
            i += 1
            continue
        if ch in ('ゃ', 'ゅ', 'ょ'):
            # small ya/yu/yo attached to the previous mora
            prev = out.pop() if out else ''
            base = {'ゃ': 'a', 'ゅ': 'u', 'ょ': 'o'}[ch]
            if prev.endswith('i'):
                out.append(prev[:-1] + 'y' + base)
            else:
                out.append(prev + 'y' + base)
            i += 1
            continue
        two = reading[i:i + 2]
        if two in mora and len(two) == 2 and two[0] in 'きしちにひみりぎじびぴ':
            out.append(mora[two])
            i += 2
            continue
        if ch in mora:
            out.append(mora[ch])
            i += 1
        else:
            out.append('')
            i += 1
    s = ''.join(out)
    # sokuon: double the next consonant
    res = []
    for j, c in enumerate(s):
        if c == 'Q':
            nxt = s[j + 1] if j + 1 < len(s) else ''
            if nxt and nxt not in 'aeiouy':
                res.append(nxt)
            continue
        res.append(c)
    final = []
    for c in ''.join(res):
        if c == '-':
            # long vowel mark: repeat the previous vowel
            for k in range(len(final) - 1, -1, -1):
                if final[k] in 'aeiou':
                    final.append(final[k])
                    break
            continue
        final.append(c)
    return ''.join(final)

POS_AR = [
    (('vs', 'n'), 'اسم وفعل'),
    (('n',), 'اسم'),
    (('v1', 'v2', 'v5', 'vk', 'vz', 'vi', 'vt'), 'فعل'),
    (('adj-i', 'adj-na', 'adj-no', 'adj-pn', 'adj-f'), 'صفة'),
    (('adv',), 'ظرف'),
    (('exp',), 'تعبير'),
    (('prt',), 'أداة'),
    (('ctr',), 'عداد'),
    (('conj',), 'حرف ربط'),
    (('int',), 'تعبير نداء'),
    (('pn',), 'ضمير'),
    (('num',), 'عدد'),
    (('pref', 'suf'), 'سابقة/لاحقة'),
]

def pos_ar(tags):
    s = set(tags)
    for keys, label in POS_AR:
        if s & set(keys):
            return label
    return ''

LEVEL_GROUP = {5: 'n5', 4: 'n4', 3: 'n3', 2: 'n2', 1: 'n1'}
LEVEL_LABEL = {'n5': 'N5', 'n4': 'N4', 'n3': 'N3', 'n2': 'N2', 'n1': 'N1'}

rows = []
miss = []
for word, entries in jlpt.items():
    if not isinstance(entries, list) or not entries:
        continue
    e = entries[0]
    reading = e.get('reading', '')
    lvl = LEVEL_GROUP.get(e.get('level'), 'n1')
    rec = idx.get(word) or idx.get(reading)
    if not rec:
        miss.append((word, reading, lvl))
        continue
    gloss, pos = rec[0], rec[1]
    if not gloss:
        miss.append((word, reading, lvl))
        continue
    rows.append({
        'japanese': word,
        'reading_ja': reading,
        'romaji': romaji(reading),
        'meaning_en': gloss,
        'pos': pos_ar(pos),
        'level': lvl,
        'group': lvl,
        'source': 'https://www.tanos.co.uk/jlpt/jlpt%s/vocab/' % lvl[1],
    })

print('built', len(rows), 'miss', len(miss))
print('miss sample', miss[:10])
c = collections.Counter(r['level'] for r in rows)
print('per level', sorted(c.items()))
print('empty romaji', sum(1 for r in rows if not r['romaji']))
print('empty pos', sum(1 for r in rows if not r['pos']))
json.dump(rows, open(OUT, 'w', encoding='utf-8'), ensure_ascii=False, indent=0)
print('wrote', OUT, os.path.getsize(OUT))
for r in rows[:5]:
    print(r)
