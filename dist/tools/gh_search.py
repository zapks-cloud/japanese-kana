import json, urllib.request, sys

def get(url):
    req = urllib.request.Request(url, headers={'User-Agent': 'nihongo-build'})
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.loads(r.read().decode('utf-8'))

d = get('https://api.github.com/search/repositories?q=jlpt+vocabulary+in:name&sort=stars&per_page=12')
for r in d.get('items', []):
    lic = (r.get('license') or {}).get('spdx_id')
    print(r['full_name'], '|', r['stargazers_count'], '|', lic, '|', (r.get('description') or '')[:80])
print('--- jmdict-simplified ---')
try:
    j = get('https://api.github.com/repos/scriptin/jmdict-simplified')
    print(j['full_name'], (j.get('license') or {}).get('spdx_id'), (j.get('description') or '')[:140])
except Exception as e:
    print('err', e)
