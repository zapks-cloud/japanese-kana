import json, urllib.request, collections, os

url = 'https://raw.githubusercontent.com/Bluskyo/JLPT_Vocabulary/main/data/vocab/results/JLPT_vocab_ALL.json'
req = urllib.request.Request(url, headers={'User-Agent': 'nihongo-build'})
raw = urllib.request.urlopen(req, timeout=60).read()
os.makedirs('/home/sandbox/nihongo/vendor/jlpt', exist_ok=True)
open('/home/sandbox/nihongo/vendor/jlpt/JLPT_vocab_ALL.json', 'wb').write(raw)
print('bytes', len(raw))
d = json.loads(raw.decode('utf-8'))
print('type', type(d), 'len', len(d) if isinstance(d, list) else list(d.keys())[:5])
sample = d[:3] if isinstance(d, list) else d[list(d.keys())[0]][:3]
print(json.dumps(sample, ensure_ascii=False, indent=1)[:1200])
if isinstance(d, list):
    keys = collections.Counter()
    for r in d:
        keys.update(r.keys())
    print('fields', keys)
    print('levels', collections.Counter(r.get('level') or r.get('jlpt') for r in d))
