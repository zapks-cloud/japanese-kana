import json, urllib.request, urllib.parse

def tr(text):
    url = 'https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ar&dt=t&q=' + urllib.parse.quote(text)
    req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
    raw = urllib.request.urlopen(req, timeout=30).read()
    d = json.loads(raw.decode('utf-8'))
    return ''.join(seg[0] for seg in d[0] if seg and seg[0])

tests = ['eat', 'to eat', 'go', 'to go', 'read', 'to read', 'write', 'to write', 'see', 'to see',
         'come', 'to come', 'speak', 'to speak', 'study', 'to study', 'big', 'big (size)',
         'water', 'a water', 'book', 'school', 'friend', 'morning']
for t in tests:
    print(repr(t), '->', tr(t))
