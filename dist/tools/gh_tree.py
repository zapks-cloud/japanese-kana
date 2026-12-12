import json, urllib.request

def get(url):
    req = urllib.request.Request(url, headers={'User-Agent': 'nihongo-build'})
    with urllib.request.urlopen(req, timeout=40) as r:
        return r.read()

repo = json.loads(get('https://api.github.com/repos/Bluskyo/JLPT_Vocabulary').decode('utf-8'))
branch = repo.get('default_branch', 'main')
print('branch', branch)
tree = json.loads(get('https://api.github.com/repos/Bluskyo/JLPT_Vocabulary/git/trees/%s?recursive=1' % branch).decode('utf-8'))
for t in tree.get('tree', []):
    if t['type'] == 'blob':
        print(t['path'], t.get('size'))
