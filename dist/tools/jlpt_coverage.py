import json, tarfile, collections

J = '/home/sandbox/nihongo/vendor/jlpt/JLPT_vocab_ALL.json'
T = '/home/sandbox/nihongo/vendor/jmdict/common.tgz'

jlpt = json.load(open(J, encoding='utf-8'))
lv = collections.Counter()
multi = 0
for word, entries in jlpt.items():
    if not isinstance(entries, list):
        print('non-list', word, entries)
        continue
    if len(entries) > 1:
        multi += 1
    for e in entries:
        lv[e.get('level')] += 1
print('words', len(jlpt), 'multi-entry words', multi)
print('levels', sorted(lv.items()))
for probe in ['水', '食べる', '学校', '会議']:
    print(probe, jlpt.get(probe))

with tarfile.open(T, 'r:gz') as tf:
    name = [n for n in tf.getnames() if n.endswith('.json')][0]
    d = json.loads(tf.extractfile(name).read().decode('utf-8'))

by_kanji, by_kana = {}, {}
for w in d['words']:
    pos, gloss = [], None
    if w.get('sense'):
        s0 = w['sense'][0]
        pos = s0.get('partOfSpeech', [])
        if s0.get('gloss'):
            gloss = s0['gloss'][0]['text']
    rec = (gloss, pos)
    for k in w.get('kanji', []):
        by_kanji.setdefault(k['text'], rec)
    for k in w.get('kana', []):
        by_kana.setdefault(k['text'], rec)

hit = 0
per_hit = collections.Counter()
per_tot = collections.Counter()
miss = []
for word, entries in jlpt.items():
    e = entries[0] if isinstance(entries, list) and entries else {}
    lvl = e.get('level')
    reading = e.get('reading', '')
    per_tot[lvl] += 1
    rec = by_kanji.get(word) or by_kana.get(word) or by_kana.get(reading)
    if rec and rec[0]:
        hit += 1
        per_hit[lvl] += 1
    else:
        miss.append((word, reading, lvl))
print('coverage', hit, '/', len(jlpt), round(100.0 * hit / len(jlpt), 1), '%')
for l in sorted(per_tot):
    print(' level', l, per_hit[l], '/', per_tot[l], round(100.0 * per_hit[l] / per_tot[l], 1), '%')
print('miss sample', miss[:12])
