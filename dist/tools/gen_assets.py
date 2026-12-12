from PIL import Image, ImageDraw, ImageFont, ImageFilter
import math, os

APP = os.path.expanduser('~/nihongo/app/res')
S = 4  # supersample

def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))

def vgrad(w, h, top, bottom):
    img = Image.new('RGB', (w, h), top)
    d = ImageDraw.Draw(img)
    for y in range(h):
        d.line([(0, y), (w, y)], fill=lerp(top, bottom, y / max(1, h - 1)))
    return img

# ---------------------------------------------------------------- icons
def icon_home(d, w, h, c):
    d.polygon([(w*0.5, h*0.12), (w*0.88, h*0.42), (w*0.88, h*0.88), (w*0.12, h*0.88), (w*0.12, h*0.42)], outline=c, width=int(w*0.09))
    d.rectangle([w*0.40, h*0.56, w*0.60, h*0.88], outline=c, width=int(w*0.09))

def icon_cards(d, w, h, c):
    lw = int(w*0.075)
    d.rounded_rectangle([w*0.16, h*0.12, w*0.70, h*0.76], radius=w*0.10, outline=c, width=lw)
    d.rounded_rectangle([w*0.34, h*0.28, w*0.88, h*0.92], radius=w*0.10, outline=c, width=lw)

def icon_chart(d, w, h, c):
    lw = int(w*0.09)
    d.line([(w*0.12, h*0.88), (w*0.88, h*0.88)], fill=c, width=lw)
    for i, hh in enumerate([0.34, 0.56, 0.44]):
        x = w*(0.22 + i*0.24)
        d.line([(x, h*0.88), (x, h*(0.88-hh))], fill=c, width=int(w*0.13))

def icon_gear(d, w, h, c):
    cx, cy, r = w*0.5, h*0.5, w*0.24
    for i in range(8):
        a = math.pi*2*i/8
        x1, y1 = cx + math.cos(a)*r, cy + math.sin(a)*r
        x2, y2 = cx + math.cos(a)*r*1.55, cy + math.sin(a)*r*1.55
        d.line([(x1, y1), (x2, y2)], fill=c, width=int(w*0.13))
    d.ellipse([cx-r, cy-r, cx+r, cy+r], outline=c, width=int(w*0.09))

def icon_speaker(d, w, h, c):
    d.polygon([(w*0.14, h*0.38), (w*0.32, h*0.38), (w*0.52, h*0.20), (w*0.52, h*0.80), (w*0.32, h*0.62), (w*0.14, h*0.62)], fill=c)
    for i, rr in enumerate([0.18, 0.30]):
        d.arc([w*0.44-rr, h*0.5-rr, w*0.44+rr, h*0.5+rr], -55, 55, fill=c, width=int(w*0.075))

def icon_play(d, w, h, c):
    d.polygon([(w*0.34, h*0.20), (w*0.78, h*0.5), (w*0.34, h*0.80)], fill=c)

def icon_close(d, w, h, c):
    lw = int(w*0.10)
    d.line([(w*0.24, h*0.24), (w*0.76, h*0.76)], fill=c, width=lw)
    d.line([(w*0.76, h*0.24), (w*0.24, h*0.76)], fill=c, width=lw)

def icon_back(d, w, h, c):
    lw = int(w*0.11)
    d.line([(w*0.62, h*0.18), (w*0.34, h*0.5), (w*0.62, h*0.82)], fill=c, width=lw, joint='curve')

def icon_star(d, w, h, c):
    cx, cy, R, r = w*0.5, h*0.52, w*0.42, w*0.18
    pts = []
    for i in range(10):
        a = -math.pi/2 + i*math.pi/5
        rr = R if i % 2 == 0 else r
        pts.append((cx + math.cos(a)*rr, cy + math.sin(a)*rr))
    d.polygon(pts, fill=c)

def icon_flame(d, w, h, c):
    pts = [(w*0.5, h*0.08)]
    pts += [(w*0.68, h*0.34), (w*0.82, h*0.56), (w*0.78, h*0.76), (w*0.5, h*0.92), (w*0.22, h*0.76), (w*0.18, h*0.54), (w*0.34, h*0.30)]
    d.polygon(pts, fill=c)

def icon_check(d, w, h, c):
    d.line([(w*0.22, h*0.52), (w*0.42, h*0.72), (w*0.78, h*0.28)], fill=c, width=int(w*0.12), joint='curve')

def icon_clock(d, w, h, c):
    d.ellipse([w*0.12, h*0.12, w*0.88, h*0.88], outline=c, width=int(w*0.08))
    d.line([(w*0.5, h*0.5), (w*0.5, h*0.28)], fill=c, width=int(w*0.08))
    d.line([(w*0.5, h*0.5), (w*0.68, h*0.58)], fill=c, width=int(w*0.08))

def icon_moon(d, w, h, c):
    d.ellipse([w*0.16, h*0.14, w*0.80, h*0.86], fill=c)
    d.ellipse([w*0.36, h*0.02, w*0.96, h*0.72], fill=(0,0,0,0))

def icon_refresh(d, w, h, c):
    d.arc([w*0.16, h*0.16, w*0.84, h*0.84], 40, 320, fill=c, width=int(w*0.09))
    d.polygon([(w*0.80, h*0.06), (w*0.94, h*0.26), (w*0.68, h*0.26)], fill=c)

def icon_layers(d, w, h, c):
    lw = int(w*0.08)
    d.polygon([(w*0.5, h*0.10), (w*0.88, h*0.34), (w*0.5, h*0.58), (w*0.12, h*0.34)], outline=c, width=lw)
    d.line([(w*0.12, h*0.56), (w*0.5, h*0.80), (w*0.88, h*0.56)], fill=c, width=lw)

ICONS = {
 'ic_home': icon_home, 'ic_cards': icon_cards, 'ic_chart': icon_chart, 'ic_gear': icon_gear,
 'ic_speaker': icon_speaker, 'ic_play': icon_play, 'ic_close': icon_close, 'ic_back': icon_back,
 'ic_star': icon_star, 'ic_flame': icon_flame, 'ic_check': icon_check, 'ic_clock': icon_clock,
 'ic_moon': icon_moon, 'ic_refresh': icon_refresh, 'ic_layers': icon_layers,
}

dens = {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}
for name, fn in ICONS.items():
    for dn, k in dens.items():
        d = os.path.join(APP, 'drawable-' + dn)
        os.makedirs(d, exist_ok=True)
        px = int(24 * k * S)
        img = Image.new('RGBA', (px, px), (0, 0, 0, 0))
        dr = ImageDraw.Draw(img)
        fn(dr, px, px, (255, 255, 255, 255))
        img = img.resize((int(24 * k), int(24 * k)), Image.LANCZOS)
        img.save(os.path.join(d, name + '.png'))

# ---------------------------------------------------------------- illustration
def sakura_cluster(d, cx, cy, r, base=(246, 198, 212), dark=(232, 160, 180)):
    for i in range(5):
        a = math.pi * 2 * i / 5 - math.pi / 2
        px, py = cx + math.cos(a) * r * 0.62, cy + math.sin(a) * r * 0.62
        d.ellipse([px - r*0.52, py - r*0.52, px + r*0.52, py + r*0.52], fill=base)
    d.ellipse([cx - r*0.22, cy - r*0.22, cx + r*0.22, cy + r*0.22], fill=dark)

def branch(d, pts, w, color):
    d.line(pts, fill=color, width=w, joint='curve')

def draw_scene(dark=False):
    W, H = 1080 * 2, 560 * 2
    if dark:
        sky_top, sky_bot = (16, 30, 48), (34, 52, 74)
        far = (38, 58, 82); mid = (30, 48, 70)
        fuji_body = (24, 40, 60); snow = (206, 220, 236)
        pagoda = (120, 66, 62); pagoda_dark = (96, 52, 50)
        petal, petal_c = (150, 108, 130), (176, 128, 150)
        wood = (92, 66, 70); ground = (20, 34, 52)
    else:
        sky_top, sky_bot = (253, 246, 236), (250, 227, 232)
        far = (205, 216, 228); mid = (176, 194, 212)
        fuji_body = (47, 78, 110); snow = (255, 255, 255)
        pagoda = (176, 74, 62); pagoda_dark = (142, 58, 50)
        petal, petal_c = (246, 198, 212), (232, 160, 180)
        wood = (108, 74, 62); ground = (243, 232, 218)

    img = vgrad(W, H, sky_top, sky_bot)
    d = ImageDraw.Draw(img, 'RGBA')

    # sun / moon
    d.ellipse([W*0.10, H*0.10, W*0.24, H*0.24], fill=(255, 246, 224, 90) if not dark else (226, 236, 250, 40))

    # far ridge
    d.polygon([(0, H*0.74), (W*0.16, H*0.50), (W*0.34, H*0.74)], fill=far)
    d.polygon([(W*0.24, H*0.74), (W*0.44, H*0.46), (W*0.66, H*0.74)], fill=mid)

    # Fuji
    peak = (W*0.63, H*0.18)
    left = (W*0.30, H*0.86)
    right = (W*0.97, H*0.86)
    d.polygon([peak, (W*0.52, H*0.60), left, right, (W*0.78, H*0.55)], fill=fuji_body)
    # snow cap with zigzag
    cap = []
    for i in range(9):
        t = i / 8.0
        x = peak[0] + (left[0] - peak[0]) * (t*0.62) if False else 0
    cap_pts = [(peak[0], peak[1])]
    # right side of cap
    steps = 5
    for i in range(steps + 1):
        t = i / steps
        x = peak[0] + (W*0.78 - peak[0]) * t
        y = peak[1] + (H*0.55 - peak[1]) * t + (H*0.05 if i % 2 else 0)
        cap_pts.append((x, y))
    # bottom zigzag back to the left side
    for i in range(steps + 1):
        t = 1 - i / steps
        x = peak[0] + (W*0.50 - peak[0]) * t
        y = peak[1] + (H*0.50 - peak[1]) * t + (H*0.05 if i % 2 else 0)
        cap_pts.append((x, y))
    d.polygon(cap_pts, fill=snow)

    # pagoda on the right side (design keeps it at the right edge)
    px = W * 0.86
    base_y = H * 0.86
    tiers = 5
    for i in range(tiers):
        t = i / tiers
        w_half = W * (0.085 - 0.011 * i)
        y = base_y - H * (0.10 + 0.115 * i)
        roof_h = H * 0.052
        d.polygon([(px - w_half, y), (px + w_half, y), (px + w_half*0.62, y - roof_h), (px - w_half*0.62, y - roof_h)], fill=pagoda)
        d.rectangle([px - w_half*0.52, y, px + w_half*0.52, y + H*0.075], fill=pagoda_dark)
    d.line([(px, base_y - H*0.70), (px, base_y - H*0.78)], fill=pagoda_dark, width=int(W*0.006))

    # ground band
    d.rectangle([0, H*0.86, W, H], fill=ground)

    # branches + blossoms
    branch(d, [(0, H*0.02), (W*0.10, H*0.10), (W*0.20, H*0.14), (W*0.27, H*0.26)], int(W*0.012), wood)
    branch(d, [(W*0.10, H*0.10), (W*0.16, H*0.02)], int(W*0.008), wood)
    branch(d, [(W*0.20, H*0.14), (W*0.26, H*0.10)], int(W*0.007), wood)
    branch(d, [(W, H*0.30), (W*0.93, H*0.36), (W*0.88, H*0.44)], int(W*0.010), wood)

    clusters = [(0.02, 0.06, 34), (0.07, 0.14, 30), (0.13, 0.08, 26), (0.18, 0.16, 32),
                (0.24, 0.22, 26), (0.12, 0.22, 24), (0.27, 0.12, 20),
                (0.97, 0.34, 30), (0.91, 0.40, 26), (0.86, 0.46, 22), (0.94, 0.28, 22)]
    for cx, cy, r in clusters:
        sakura_cluster(d, W*cx, H*cy, r*S*0.55, petal, petal_c)
    # falling petals
    import random
    random.seed(4)
    for _ in range(26):
        x, y = random.uniform(0, W), random.uniform(H*0.2, H*0.95)
        rr = random.uniform(3, 7) * S * 0.4
        d.ellipse([x-rr, y-rr*0.7, x+rr, y+rr*0.7], fill=petal + (150,))

    img = img.resize((W // 2, H // 2), Image.LANCZOS)
    return img

for dark in (False, True):
    art = draw_scene(dark)
    name = 'header_dark.png' if dark else 'header_light.png'
    art.save(os.path.join(APP, 'drawable-nodpi', name))
    # smaller variant for the settings footer
    art.crop((0, int(art.height*0.30), art.width, art.height)).resize((art.width, int(art.height*0.7)), Image.LANCZOS).save(
        os.path.join(APP, 'drawable-nodpi', 'art_footer_dark.png' if dark else 'art_footer_light.png'))

# contact sheet for review
sheet = Image.new('RGB', (1100, 700), (250, 250, 250))
sheet.paste(Image.open(os.path.join(APP,'drawable-nodpi','header_light.png')), (10, 10))
sheet.paste(Image.open(os.path.join(APP,'drawable-nodpi','header_dark.png')), (10, 320))
sheet.save('/downloads/asset_check.png')
print('assets written')
