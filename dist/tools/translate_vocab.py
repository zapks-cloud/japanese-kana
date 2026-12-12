import json, os, time, urllib.request, urllib.parse, sys, random

BASE = '/home/sandbox/nihongo/vendor/vocab_base.json'
CACHE = '/home/sandbox/nihongo/vendor/ar_cache.json'
BATCH = 25
TIME_LIMIT = float(os.environ.get('TIME_LIMIT', '95'))

rows = json.load(open(BASE, encoding='utf-8'))
cache = json.load(open(CACHE, encoding='utf-8')) if os.path.exists(CACHE) else {}


def prep(gloss):
    g = gloss.strip()
    low = g.lower()
    if low.startswith('to '):
        g = g[3:]
    return g


todo = []
seen = set()
for r in rows:
    g = prep(r['meaning_en'])
    if g and g not in cache and g not in seen:
        seen.add(g)
        todo.append(g)
print('unique glosses to translate:', len(todo), 'cached:', len(cache))


def tr_batch(items):
    text = '\n'.join('%d. %s' % (i + 1, w) for i, w in enumerate(items))
    url = ('https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ar&dt=t&q='
           + urllib.parse.quote(text))
    req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
    raw = urllib.request.urlopen(req, timeout=40).read()
    d = json.loads(raw.decode('utf-8'))
    out = ''.join(seg[0] for seg in d[0] if seg and seg[0])
    lines = [l.strip() for l in out.split('\n') if l.strip()]
    res = {}
    for line in lines:
        if '. ' not in line:
            continue
        num, val = line.split('. ', 1)
        try:
            i = int(num) - 1
        except ValueError:
            continue
        if 0 <= i < len(items):
            res[items[i]] = val.strip()
    return res


t0 = time.time()
done = 0
while todo and time.time() - t0 < TIME_LIMIT:
    chunk = todo[:BATCH]
    try:
        got = tr_batch(chunk)
    except Exception as e:
        print('batch error', e)
        time.sleep(3)
        continue
    if len(got) < len(chunk):
        # fall back to one-by-one for the missing ones
        for w in chunk:
            if w in got:
                continue
            try:
                single = tr_batch([w])
                if w in single:
                    got[w] = single[w]
                time.sleep(0.15)
            except Exception:
                pass
    for w in chunk:
        if w in got and got[w]:
            cache[w] = got[w]
            done += 1
        else:
            cache[w] = ''
    todo = [w for w in todo if w not in cache]
    json.dump(cache, open(CACHE, 'w', encoding='utf-8'), ensure_ascii=False)
    if done % 250 < BATCH:
        print('progress', len(cache), 'left', len(todo), round(time.time() - t0), 's', flush=True)

print('translated this run', done, 'cache size', len(cache), 'left', len(todo))
