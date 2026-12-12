import json, urllib.request, os, tarfile, io, collections

os.makedirs('/home/sandbox/nihongo/vendor/jmdict', exist_ok=True)
url = 'https://github.com/scriptin/jmdict-simplified/releases/download/3.6.2%2B20261208010459/jmdict-eng-common-3.6.2%2B20261208010459.json.tgz'
path = '/home/sandbox/nihongo/vendor/jmdict/common.tgz'
if not os.path.exists(path):
    req = urllib.request.Request(url, headers={'User-Agent': 'nihongo-build'})
    data = urllib.request.urlopen(req, timeout=120).read()
    open(path, 'wb').write(data)
print('tgz bytes', os.path.getsize(path))

with tarfile.open(path, 'r:gz') as tf:
    names = tf.getnames()
    print(names)
    member = [n for n in names if n.endswith('.json')][0]
    raw = tf.extractfile(member).read()
print('json bytes', len(raw))
d = json.loads(raw.decode('utf-8'))
words = d['words']
print('entries', len(words))
print(json.dumps(words[0], ensure_ascii=False)[:600])
