# -*- coding: utf-8 -*-
"""Converts KanjiVG stroke paths for the kana used by this app into a compact JSON.
Source: KanjiVG (https://kanjivg.tagaini.net), release r20260714, files kanji/0xxxx.svg
Licence: Creative Commons Attribution-Share Alike 3.0 (CC BY-SA 3.0), (C) Ulrich Apel."""
import json, os, re, xml.etree.ElementTree as ET

VENDOR = os.path.expanduser('~/nihongo/vendor/kanji')
OUT = os.path.expanduser('~/nihongo/app/assets/strokes.json')

def tokenize(d):
    return re.findall(r'[MmLlHhVvCcSsQqTtAaZz]|-?\d*\.?\d+(?:[eE][-+]?\d+)?', d)

def to_abs(d):
    """Returns a list of segments: ['M',x,y] ['L',x,y] ['C',x1,y1,x2,y2,x,y] ['Z']"""
    t = tokenize(d)
    i = 0
    segs = []
    cx = cy = 0.0
    start = (0.0, 0.0)
    last_ctrl = None
    cmd = None
    while i < len(t):
        if re.match(r'[A-Za-z]', t[i]):
            cmd = t[i]; i += 1
        def num():
            nonlocal i
            v = float(t[i]); i += 1
            return v
        if cmd in ('M', 'm'):
            x = num(); y = num()
            if cmd == 'm':
                x += cx; y += cy
            segs.append(['M', round(x,1), round(y,1)])
            cx, cy = x, y; start = (x, y); last_ctrl = None
            cmd = 'l' if cmd == 'm' else 'L'
        elif cmd in ('L', 'l'):
            x = num(); y = num()
            if cmd == 'l':
                x += cx; y += cy
            segs.append(['L', round(x,1), round(y,1)])
            cx, cy = x, y; last_ctrl = None
        elif cmd in ('H', 'h'):
            x = num()
            if cmd == 'h': x += cx
            segs.append(['L', round(x,1), round(cy,1)]); cx = x; last_ctrl = None
        elif cmd in ('V', 'v'):
            y = num()
            if cmd == 'v': y += cy
            segs.append(['L', round(cx,1), round(y,1)]); cy = y; last_ctrl = None
        elif cmd in ('C', 'c'):
            x1 = num(); y1 = num(); x2 = num(); y2 = num(); x = num(); y = num()
            if cmd == 'c':
                x1 += cx; y1 += cy; x2 += cx; y2 += cy; x += cx; y += cy
            segs.append(['C', round(x1,1), round(y1,1), round(x2,1), round(y2,1), round(x,1), round(y,1)])
            last_ctrl = (x2, y2); cx, cy = x, y
        elif cmd in ('S', 's'):
            x2 = num(); y2 = num(); x = num(); y = num()
            if cmd == 's':
                x2 += cx; y2 += cy; x += cx; y += cy
            if last_ctrl:
                x1 = 2*cx - last_ctrl[0]; y1 = 2*cy - last_ctrl[1]
            else:
                x1, y1 = cx, cy
            segs.append(['C', round(x1,1), round(y1,1), round(x2,1), round(y2,1), round(x,1), round(y,1)])
            last_ctrl = (x2, y2); cx, cy = x, y
        elif cmd in ('Q', 'q'):
            x1 = num(); y1 = num(); x = num(); y = num()
            if cmd == 'q':
                x1 += cx; y1 += cy; x += cx; y += cy
            c1 = (cx + 2.0/3*(x1-cx), cy + 2.0/3*(y1-cy))
            c2 = (x + 2.0/3*(x1-x), y + 2.0/3*(y1-y))
            segs.append(['C', round(c1[0],1), round(c1[1],1), round(c2[0],1), round(c2[1],1), round(x,1), round(y,1)])
            last_ctrl = (x1, y1); cx, cy = x, y
        elif cmd in ('T', 't'):
            x = num(); y = num()
            if cmd == 't':
                x += cx; y += cy
            if last_ctrl:
                x1 = 2*cx - last_ctrl[0]; y1 = 2*cy - last_ctrl[1]
            else:
                x1, y1 = cx, cy
            c1 = (cx + 2.0/3*(x1-cx), cy + 2.0/3*(y1-cy))
            c2 = (x + 2.0/3*(x1-x), y + 2.0/3*(y1-y))
            segs.append(['C', round(c1[0],1), round(c1[1],1), round(c2[0],1), round(c2[1],1), round(x,1), round(y,1)])
            last_ctrl = (x1, y1); cx, cy = x, y
        elif cmd in ('Z', 'z'):
            segs.append(['Z']); cx, cy = start; last_ctrl = None
        elif cmd in ('A', 'a'):
            # arcs are not used by KanjiVG kana; skip the parameters defensively
            raise SystemExit('arc command found in ' + d)
        else:
            raise SystemExit('unexpected token ' + str(t[i-1:i+2]))
    return segs

data = json.load(open(os.path.expanduser('~/nihongo/app/assets/kana.json'), encoding='utf-8'))
chars = []
for k in data['kana']:
    if len(k['char']) == 1 and k['char'] not in chars:
        chars.append(k['char'])

out = {}
strokes_total = 0
for ch in chars:
    fn = os.path.join(VENDOR, '%05x.svg' % ord(ch))
    tree = ET.parse(fn)
    paths = [el.get('d') for el in tree.iter() if el.tag.endswith('path')]
    strokes = []
    for d in paths:
        segs = to_abs(d)
        if segs:
            strokes.append(segs)
    out[ch] = strokes
    strokes_total += len(strokes)

doc = {
    "meta": {
        "source": "KanjiVG",
        "url": "https://kanjivg.tagaini.net",
        "release": "r20260714",
        "licence": "CC BY-SA 3.0",
        "copyright": "Copyright (C) 2009-2026 Ulrich Apel",
        "files_used": "kanji/%05x.svg for each single-character kana in kana.json (hiragana 0x3040-0x309f, katakana 0x30a0-0x30ff)",
        "note_ar": "بيانات ترتيب الضربات من مشروع KanjiVG مفتوح المصدر، رخصة CC BY-SA 3.0.",
        "viewbox": 109,
    },
    "strokes": out,
}
json.dump(doc, open(OUT, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
size = os.path.getsize(OUT)
print('chars', len(out), 'strokes', strokes_total, 'bytes', size)
for probe in ['あ', 'か', 'し', 'つ', 'ん', 'ア', 'ヲ']:
    print(probe, len(out[probe]), 'strokes; first segs', out[probe][0][:2])
