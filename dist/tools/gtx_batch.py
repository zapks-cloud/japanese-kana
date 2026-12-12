import json, urllib.request, urllib.parse

def tr(text):
    url = 'https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ar&dt=t&q=' + urllib.parse.quote(text)
    req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
    raw = urllib.request.urlopen(req, timeout=30).read()
    d = json.loads(raw.decode('utf-8'))
    out = ''
    for seg in d[0]:
        if seg and seg[0]:
            out += seg[0]
    return out

words = ['water', 'to eat', 'person', 'book', 'to go', 'friend', 'school', 'big', 'to study', 'cat',
         'dog', 'house', 'car', 'money', 'time', 'hand', 'eye', 'head', 'to read', 'to write',
         'morning', 'evening', 'teacher', 'student', 'to speak', 'to listen', 'to see', 'to come',
         'small', 'new']

for n in (10, 30):
    chunk = words[:n]
    text = '\n'.join('%d. %s' % (i + 1, w) for i, w in enumerate(chunk))
    out = tr(text)
    lines = [l.strip() for l in out.split('\n') if l.strip()]
    print('in', n, 'out lines', len(lines))
    for l in lines[:5]:
        print('   ', l)
