import json, urllib.request, urllib.parse

def batch(words):
    params = []
    for w in words:
        params.append(('q', w))
    qs = urllib.parse.urlencode(params)
    url = 'https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ar&dt=t&' + qs
    req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
    raw = urllib.request.urlopen(req, timeout=30).read()
    return json.loads(raw.decode('utf-8'))

for n in (1, 5, 20):
    words = ['water', 'to eat', 'person', 'book', 'to go', 'friend', 'school', 'big', 'to study', 'cat',
             'dog', 'house', 'car', 'money', 'time', 'hand', 'eye', 'head', 'to read', 'to write'][:n]
    try:
        r = batch(words)
        print(n, 'ok ->', json.dumps(r, ensure_ascii=False)[:300])
    except Exception as e:
        print(n, 'err', e)
