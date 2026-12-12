import json, collections, re, sys

BASE='/home/sandbox/nihongo/vendor/vocab_base.json'
CACHE='/home/sandbox/nihongo/vendor/ar_cache.json'
VCACHE='/home/sandbox/nihongo/vendor/ar_cache_verb.json'
OUT='/home/sandbox/nihongo/app/assets/vocabulary-jlpt-full.json'

rows=json.load(open(BASE,encoding='utf-8'))
TOPICS={r['japanese']:r['topic'] for r in json.load(open('/home/sandbox/nihongo/vendor/vocab_topics.json',encoding='utf-8'))}
cache=json.load(open(CACHE,encoding='utf-8'))
vcache=json.load(open(VCACHE,encoding='utf-8'))

def prep(g):
    g=(g or '').strip()
    if g.lower().startswith('to '): g=g[3:]
    return g

ORDER={'n5':1,'n4':2,'n3':3,'n2':4,'n1':5}
LABEL={'n5':'N5','n4':'N4','n3':'N3','n2':'N2','n1':'N1'}

seen=set(); words=[]; dropped=collections.Counter(); drop_reason=collections.Counter()
for r in rows:
    ja=(r.get('japanese') or '').strip()
    rd=(r.get('reading_ja') or '').strip()
    lvl=(r.get('level') or '').lower()
    en=(r.get('meaning_en') or '').strip()
    ar=cache.get(prep(en))
    if en.lower().startswith('to '):
        v=(vcache.get(en) or '').strip()
        if v and not v.startswith('\u0644\u0644'):
            ar=v
    if not ja or not rd:
        dropped[lvl]+=1; drop_reason['no japanese or no kana reading']+=1; continue
    if not ar:
        dropped[lvl]+=1; drop_reason['no arabic gloss']+=1; continue
    key=(ja,rd)
    if key in seen:
        dropped[lvl]+=1; drop_reason['duplicate']+=1; continue
    seen.add(key)
    words.append({
        'id':'j-%s-%d'%(lvl,len(words)+1),
        'japanese':ja,
        'reading_ja':rd,
        'romaji':(r.get('romaji') or '').strip(),
        'meaning_ar':ar.strip(),
        'meaning_en':(r.get('meaning_en') or '').strip(),
        'pos':(r.get('pos') or '').strip(),
        'topic':TOPICS.get(ja,'غير مصنف'),
        'level':lvl,
        'group':lvl,
        'source':r.get('source') or 'https://www.tanos.co.uk/jlpt/jlpt%s/vocab/'%lvl[1],
    })

words.sort(key=lambda w:(ORDER.get(w['level'],9), w['reading_ja'], w['japanese']))
counts=collections.Counter(w['level'] for w in words)
groups=[{'id':k,'ar':LABEL[k],'order':ORDER[k]} for k in ['n5','n4','n3','n2','n1']]

doc={
 'meta':{
   'version':1,
   'name_ar':'مفردات JLPT كاملة (N5 إلى N1)',
   'note_ar':'كل كلمة فيها: japanese (الكتابة اليابانية)، reading_ja (النطق بالكانا)، romaji (النطق بالحروف اللاتينية)، meaning_ar (المعنى بالعربية)، pos (نوع الكلمة)، level (مستوى JLPT)، group (معرّف المجموعة)، source (المصدر).',
   'arabic_note_ar':'المعاني العربية مترجمة آليا من شرح JMdict الإنجليزي، فهي مسودة تحتاج مراجعة بشرية عند الاستخدام الجاد.',
   'count':len(words),
   'levels':{k:counts[k] for k in ['n5','n4','n3','n2','n1']},
   'generated':'2026-12-12',
   'sources':[
     {'name':'JLPT vocabulary lists (tanos.co.uk)','url':'https://www.tanos.co.uk/jlpt/','license':'free for personal study'},
     {'name':'Bluskyo/JLPT_Vocabulary','url':'https://github.com/Bluskyo/JLPT_Vocabulary','license':'MIT'},
     {'name':'JMdict (scriptin/jmdict-simplified)','url':'https://github.com/scriptin/jmdict-simplified','license':'CC BY-SA 4.0'},
   ],
   'topics_note_ar':'التصنيف الموضوعي مبني على حقول JMdict وعلى مجموعات محددة عدّها المصدر، وما لم يصنفه مصدر يبقى في «غير مصنف».',
   'schema':{'topic':'الموضوع','japanese':'الكتابة اليابانية','reading_ja':'النطق بالكانا','romaji':'النطق بالحروف اللاتينية','meaning_ar':'المعنى بالعربية','pos':'نوع الكلمة','level':'مستوى JLPT','group':'معرّف المجموعة','source':'المصدر'},
 },
 'groups':groups,
 'words':words,
}
json.dump(doc,open(OUT,'w',encoding='utf-8'),ensure_ascii=False,indent=1)
print('written',OUT)
print('total words',len(words),dict(counts))
print('dropped',dict(dropped),dict(drop_reason))
print('unique ar glosses used',len(set(w['meaning_ar'] for w in words)))
