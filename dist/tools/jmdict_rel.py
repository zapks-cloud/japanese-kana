import json, urllib.request, os

def get(url, timeout=60):
    req = urllib.request.Request(url, headers={'User-Agent': 'nihongo-build'})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return r.read()

rel = json.loads(get('https://api.github.com/repos/scriptin/jmdict-simplified/releases/latest').decode('utf-8'))
print('tag', rel['tag_name'])
for a in rel['assets']:
    if 'eng' in a['name']:
        print(a['name'], round(a['size'] / 1e6, 1), 'MB', a['browser_download_url'])
