import json, os, time, urllib.request, urllib.parse
BASE='/home/sandbox/nihongo/vendor/vocab_base.json'
CACHE='/home/sandbox/nihongo/vendor/ar_cache_verb.json'
BATCH=25
TIME_LIMIT=float(os.environ.get('TIME_LIMIT','95'))
rows=json.load(open(BASE,encoding='utf-8'))
cache=json.load(open(CACHE,encoding='utf-8')) if os.path.exists(CACHE) else {}
todo=[];seen=set()
for r in rows:
    g=(r.get('meaning_en') or '').strip()
    if g.lower().startswith('to ') and g not in cache and g not in seen:
        seen.add(g); todo.append(g)
print('verb glosses to translate:',len(todo),'cached:',len(cache))
def tr_batch(items):
    text='\n'.join('%d. %s'%(i+1,w) for i,w in enumerate(items))
    url=('https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ar&dt=t&q='+urllib.parse.quote(text))
    req=urllib.request.Request(url,headers={'User-Agent':'Mozilla/5.0'})
    d=json.loads(urllib.request.urlopen(req,timeout=40).read().decode('utf-8'))
    out=''.join(seg[0] for seg in d[0] if seg and seg[0])
    res={}
    for line in [l.strip() for l in out.split('\n') if l.strip()]:
        if '. ' not in line: continue
        num,val=line.split('. ',1)
        try: i=int(num)-1
        except ValueError: continue
        if 0<=i<len(items): res[items[i]]=val.strip()
    return res
t0=time.time();done=0
while todo and time.time()-t0<TIME_LIMIT:
    chunk=todo[:BATCH]
    try: got=tr_batch(chunk)
    except Exception as e:
        print('batch error',e); time.sleep(3); continue
    if len(got)<len(chunk):
        for w in chunk:
            if w in got: continue
            try:
                s=tr_batch([w])
                if w in s: got[w]=s[w]
                time.sleep(0.15)
            except Exception: pass
    for w in chunk:
        cache[w]=got.get(w,'') or ''
        done+=1
    todo=todo[BATCH:]
    json.dump(cache,open(CACHE,'w',encoding='utf-8'),ensure_ascii=False)
    print('progress left',len(todo),int(time.time()-t0),'s',flush=True)
print('translated this run',done,'cache size',len(cache),'left',len(todo))
