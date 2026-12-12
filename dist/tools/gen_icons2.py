from PIL import Image, ImageDraw
import math, os

APP = os.path.expanduser('~/nihongo/app/res')
S = 4

def i_home(d, w, h, c):
    lw = int(w*0.085)
    d.line([(w*0.5, h*0.14), (w*0.88, h*0.44), (w*0.88, h*0.86), (w*0.12, h*0.86), (w*0.12, h*0.44), (w*0.5, h*0.14)], fill=c, width=lw, joint='curve')
    d.line([(w*0.40, h*0.86), (w*0.40, h*0.60), (w*0.60, h*0.60), (w*0.60, h*0.86)], fill=c, width=lw, joint='curve')

def i_book(d, w, h, c):
    lw = int(w*0.075)
    d.line([(w*0.5, h*0.24), (w*0.5, h*0.84)], fill=c, width=lw)
    d.line([(w*0.5, h*0.24), (w*0.16, h*0.18), (w*0.16, h*0.78), (w*0.5, h*0.84)], fill=c, width=lw, joint='curve')
    d.line([(w*0.5, h*0.24), (w*0.84, h*0.18), (w*0.84, h*0.78), (w*0.5, h*0.84)], fill=c, width=lw, joint='curve')

def i_repeat(d, w, h, c):
    lw = int(w*0.085)
    d.arc([w*0.18, h*0.20, w*0.82, h*0.80], 150, 330, fill=c, width=lw)
    d.arc([w*0.18, h*0.20, w*0.82, h*0.80], 330, 510, fill=c, width=lw)
    d.polygon([(w*0.86, h*0.10), (w*0.92, h*0.32), (w*0.70, h*0.30)], fill=c)
    d.polygon([(w*0.14, h*0.90), (w*0.08, h*0.68), (w*0.30, h*0.70)], fill=c)

def i_chart(d, w, h, c):
    lw = int(w*0.09)
    d.line([(w*0.14, h*0.86), (w*0.88, h*0.86)], fill=c, width=lw)
    for i, hh in enumerate([0.34, 0.56, 0.44]):
        x = w*(0.24 + i*0.22)
        d.line([(x, h*0.86), (x, h*(0.86-hh))], fill=c, width=int(w*0.13))

def i_gear(d, w, h, c):
    cx, cy, r = w*0.5, h*0.5, w*0.23
    for i in range(8):
        a = math.pi*2*i/8
        d.line([(cx + math.cos(a)*r, cy + math.sin(a)*r), (cx + math.cos(a)*r*1.6, cy + math.sin(a)*r*1.6)], fill=c, width=int(w*0.13))
    d.ellipse([cx-r, cy-r, cx+r, cy+r], outline=c, width=int(w*0.085))

def i_speaker(d, w, h, c):
    d.polygon([(w*0.12, h*0.36), (w*0.30, h*0.36), (w*0.50, h*0.18), (w*0.50, h*0.82), (w*0.30, h*0.64), (w*0.12, h*0.64)], fill=c)
    for rr in (0.17, 0.30):
        d.arc([w*0.42-rr, h*0.5-rr, w*0.42+rr, h*0.5+rr], -58, 58, fill=c, width=int(w*0.07))

def i_play(d, w, h, c):
    d.polygon([(w*0.36, h*0.20), (w*0.78, h*0.5), (w*0.36, h*0.80)], fill=c)

def i_close(d, w, h, c):
    lw = int(w*0.10)
    d.line([(w*0.24, h*0.24), (w*0.76, h*0.76)], fill=c, width=lw)
    d.line([(w*0.76, h*0.24), (w*0.24, h*0.76)], fill=c, width=lw)

def i_back(d, w, h, c):
    d.line([(w*0.62, h*0.18), (w*0.34, h*0.5), (w*0.62, h*0.82)], fill=c, width=int(w*0.11), joint='curve')

def i_star(d, w, h, c):
    cx, cy, R, r = w*0.5, h*0.52, w*0.44, w*0.19
    pts = []
    for i in range(10):
        a = -math.pi/2 + i*math.pi/5
        rr = R if i % 2 == 0 else r
        pts.append((cx + math.cos(a)*rr, cy + math.sin(a)*rr))
    d.polygon(pts, fill=c)

def i_flame(d, w, h, c):
    pts = [(w*0.5, h*0.06), (w*0.66, h*0.30), (w*0.80, h*0.52), (w*0.78, h*0.74), (w*0.5, h*0.94), (w*0.22, h*0.74), (w*0.20, h*0.52), (w*0.36, h*0.28)]
    d.polygon(pts, fill=c)

def i_check(d, w, h, c):
    d.line([(w*0.20, h*0.52), (w*0.42, h*0.74), (w*0.80, h*0.26)], fill=c, width=int(w*0.13), joint='curve')

def i_clock(d, w, h, c):
    d.ellipse([w*0.12, h*0.12, w*0.88, h*0.88], outline=c, width=int(w*0.08))
    d.line([(w*0.5, h*0.5), (w*0.5, h*0.26)], fill=c, width=int(w*0.08))
    d.line([(w*0.5, h*0.5), (w*0.70, h*0.60)], fill=c, width=int(w*0.08))

def i_moon(d, w, h, c):
    tmp = Image.new('L', (w, h), 0)
    dd = ImageDraw.Draw(tmp)
    dd.ellipse([w*0.16, h*0.14, w*0.80, h*0.86], fill=255)
    dd.ellipse([w*0.36, h*0.02, w*0.96, h*0.72], fill=0)
    return tmp

def i_refresh(d, w, h, c):
    d.arc([w*0.16, h*0.16, w*0.84, h*0.84], 40, 320, fill=c, width=int(w*0.09))
    d.polygon([(w*0.80, h*0.04), (w*0.96, h*0.28), (w*0.66, h*0.26)], fill=c)

def i_write(d, w, h, c):
    d.polygon([(w*0.70, h*0.10), (w*0.90, h*0.30), (w*0.36, h*0.84), (w*0.12, h*0.90), (w*0.18, h*0.66)], fill=c)

def i_import(d, w, h, c):
    lw = int(w*0.09)
    d.line([(w*0.5, h*0.10), (w*0.5, h*0.62)], fill=c, width=lw)
    d.line([(w*0.30, h*0.42), (w*0.5, h*0.64), (w*0.70, h*0.42)], fill=c, width=lw, joint='curve')
    d.line([(w*0.14, h*0.76), (w*0.14, h*0.90), (w*0.86, h*0.90), (w*0.86, h*0.76)], fill=c, width=lw, joint='curve')

def i_sun(d, w, h, c):
    cx, cy, r = w*0.5, h*0.5, w*0.22
    d.ellipse([cx-r, cy-r, cx+r, cy+r], fill=c)
    for i in range(8):
        a = math.pi*2*i/8
        d.line([(cx + math.cos(a)*r*1.4, cy + math.sin(a)*r*1.4), (cx + math.cos(a)*r*1.9, cy + math.sin(a)*r*1.9)], fill=c, width=int(w*0.08))

ICONS = {'ic_home': i_home, 'ic_book': i_book, 'ic_repeat': i_repeat, 'ic_chart': i_chart, 'ic_gear': i_gear,
         'ic_speaker': i_speaker, 'ic_play': i_play, 'ic_close': i_close, 'ic_back': i_back, 'ic_star': i_star,
         'ic_flame': i_flame, 'ic_check': i_check, 'ic_clock': i_clock, 'ic_refresh': i_refresh,
         'ic_write': i_write, 'ic_import': i_import, 'ic_sun': i_sun}

dens = {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}
for name, fn in ICONS.items():
    for dn, k in dens.items():
        dirp = os.path.join(APP, 'drawable-' + dn)
        os.makedirs(dirp, exist_ok=True)
        px = int(24 * k * S)
        img = Image.new('RGBA', (px, px), (0, 0, 0, 0))
        dr = ImageDraw.Draw(img)
        out = fn(dr, px, px, (255, 255, 255, 255))
        if out is not None:  # mask-returning icon
            white = Image.new('RGBA', (px, px), (255, 255, 255, 0))
            white.putalpha(out)
            img = white
        img = img.resize((int(24 * k), int(24 * k)), Image.LANCZOS)
        img.save(os.path.join(dirp, name + '.png'))

# contact sheet
names = list(ICONS.keys())
sheet = Image.new('RGB', (len(names) * 70, 90), (30, 40, 55))
for i, n in enumerate(names):
    ic = Image.open(os.path.join(APP, 'drawable-xxxhdpi', n + '.png')).resize((64, 64))
    sheet.paste(ic, (i * 70 + 3, 10), ic)
sheet.save('/downloads/icons_check.png')
print('icons', len(ICONS))
