import json, urllib.request, os, tarfile, gc, time

V = '/home/sandbox/nihongo/vendor/jmdict'
os.makedirs(V, exist_ok=True)
tgz = os.path.join(V, 'full.tgz')
url = 'https://github.com/scriptin/jmdict-simplified/releases/download/3.6.2%2B20261208010459/jmdict-eng-3.6.2%2B20261208010459.json.tgz'
if not os.path.exists(tgz):
    req = urllib.request.Request(url, headers={'User-Agent': 'nihongo-build'})
    with urllib.request.urlopen(req, timeout=300) as r, open(tgz, 'wb') as f:
        while True:
            chunk = r.read(1 << 20)
            if not chunk:
                break
            f.write(chunk)
print('tgz', os.path.getsize(tgz))

jsonpath = os.path.join(V, 'full.json')
if not os.path.exists(jsonpath):
    with tarfile.open(tgz, 'r:gz') as tf:
        name = [n for n in tf.getnames() if n.endswith('.json')][0]
        with tf.extractfile(name) as src, open(jsonpath, 'wb') as out:
            while True:
                chunk = src.read(1 << 20)
                if not chunk:
                    break
                out.write(chunk)
print('json', os.path.getsize(jsonpath) / 1e6, 'MB')

text = open(jsonpath, encoding='utf-8').read()
print('loaded text', len(text) / 1e6, 'MB')

dec = json.JSONDecoder()
i = text.find('"words"')
i = text.find('[', i) + 1
n = 0
index = {}
t0 = time.time()
while True:
    j = text.find('{', i)
    if j < 0:
        break
    try:
        obj, end = dec.raw_decode(text, j)
    except Exception:
        i = j + 1
        continue
    i = end
    n += 1
    pos = []
    gloss = None
    senses = obj.get('sense') or []
    if senses:
        pos = senses[0].get('partOfSpeech', [])
        for g in senses[0].get('gloss', []):
            if g.get('lang', 'eng') == 'eng':
                gloss = g['text']
                break
    if not gloss:
        continue
    rec = [gloss, pos]
    for k in obj.get('kanji', []):
        index.setdefault(k['text'], rec)
    for k in obj.get('kana', []):
        index.setdefault(k['text'], rec)
    if n % 50000 == 0:
        gc.collect()
        print(' ...', n, 'entries', round(time.time() - t0), 's', len(index), 'keys')

print('entries', n, 'keys', len(index), 'secs', round(time.time() - t0))
out = os.path.join(V, 'index.json')
json.dump(index, open(out, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('index bytes', os.path.getsize(out))
