from PIL import Image, ImageDraw, ImageFilter
import math, os, random

APP = os.path.expanduser('~/nihongo/app/res')
S = 2

def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))

def vgrad(w, h, top, bottom):
    img = Image.new('RGB', (w, h), top)
    d = ImageDraw.Draw(img)
    for y in range(h):
        d.line([(0, y), (w, y)], fill=lerp(top, bottom, y / max(1, h - 1)))
    return img

def blossom(d, cx, cy, r, petal, center):
    for i in range(5):
        a = math.pi * 2 * i / 5 - math.pi / 2
        px, py = cx + math.cos(a) * r * 0.55, cy + math.sin(a) * r * 0.55
        d.ellipse([px - r*0.50, py - r*0.50, px + r*0.50, py + r*0.50], fill=petal)
    d.ellipse([cx - r*0.26, cy - r*0.26, cx + r*0.26, cy + r*0.26], fill=center)

def cluster(d, cx, cy, r, petal, center, n=3):
    blossom(d, cx, cy, r, petal, center)
    for i in range(n):
        a = math.pi * 2 * i / n + 0.7
        blossom(d, cx + math.cos(a)*r*0.95, cy + math.sin(a)*r*0.95, r*0.72, petal, center)

def scene(dark=False):
    W, H = 2160, 1120
    if dark:
        sky_top, sky_bot = (14, 26, 42), (30, 47, 70)
        far1, far2 = (28, 46, 68), (36, 56, 80)
        body, snow = (18, 32, 52), (150, 170, 196)
        pag, pag_d = (122, 66, 62), (98, 52, 50)
        petal, pcenter = (196, 142, 162), (150, 100, 122)
        wood, ground, mist = (96, 70, 74), (17, 30, 46), (255, 255, 255)
        mist_alpha = 18
    else:
        sky_top, sky_bot = (253, 247, 238), (251, 229, 234)
        far1, far2 = (206, 217, 230), (183, 199, 216)
        body, snow = (45, 76, 108), (255, 255, 255)
        pag, pag_d = (178, 76, 63), (146, 60, 51)
        petal, pcenter = (247, 201, 214), (233, 163, 182)
        wood, ground, mist = (110, 76, 64), (245, 234, 220), (255, 255, 255)
        mist_alpha = 90

    img = vgrad(W, H, sky_top, sky_bot)
    d = ImageDraw.Draw(img, 'RGBA')

    d.ellipse([W*0.06, H*0.08, W*0.20, H*0.08 + W*0.14], fill=(255, 244, 224, 70) if not dark else (210, 226, 248, 26))

    # far ridges
    d.polygon([(0, H*0.86), (W*0.13, H*0.52), (W*0.30, H*0.86)], fill=far1)
    d.polygon([(W*0.16, H*0.86), (W*0.34, H*0.46), (W*0.52, H*0.86)], fill=far2)

    # Fuji
    apex = (W*0.62, H*0.14)
    lbase = (W*0.16, H*0.90)
    rbase = (W*0.97, H*0.90)
    left_side = [apex, (W*0.545, H*0.34), (W*0.47, H*0.52), (W*0.36, H*0.72), lbase]
    right_side = [(W*0.715, H*0.34), (W*0.80, H*0.52), (W*0.90, H*0.72), rbase]
    d.polygon(left_side + [rbase] + right_side[::-1], fill=body)

    # snow cap
    cap_y = H*0.33
    def edge_x(y):
        # linear interpolation along the concave slope, good enough for the cap band
        t = (y - apex[1]) / (H*0.90 - apex[1])
        return (apex[0] + (W*0.545 - apex[0]) * (t / 0.27) if False else apex[0] - W*0.075 - W*0.22*t)
    cap = [apex, (apex[0] - W*0.045, cap_y - H*0.03)]
    steps = 7
    for i in range(steps + 1):
        t = i / steps
        x = apex[0] - W*0.075 - W*0.06 * t
        y = cap_y + (H*0.045 if i % 2 == 0 else 0)
        cap.append((x, y))
    for i in range(steps + 1):
        t = i / steps
        x = apex[0] + W*0.02 + W*0.055 * t
        y = cap_y + (H*0.045 if i % 2 == 0 else 0)
        cap.append((x, y))
    cap.append((apex[0] + W*0.045, cap_y - H*0.03))
    d.polygon(cap, fill=snow)

    # mist band
    d.rectangle([0, H*0.70, W, H*0.86], fill=mist + (mist_alpha,))

    # ground
    d.rectangle([0, H*0.86, W, H], fill=ground)

    # pagoda
    cx = W*0.135
    base_y = H*0.86
    for i in range(5):
        bw = W*(0.052 - 0.0055*i)
        by = base_y - H*(0.055 + 0.105*i)
        bh = H*0.085
        d.rectangle([cx - bw, by - bh, cx + bw, by], fill=pag_d)
        rw = bw*1.75
        d.polygon([(cx - rw, by - bh), (cx + rw, by - bh), (cx + rw*0.72, by - bh - H*0.045), (cx - rw*0.72, by - bh - H*0.045)], fill=pag)
        d.polygon([(cx - rw, by - bh), (cx - rw*0.85, by - bh - H*0.018), (cx - rw*0.72, by - bh - H*0.045)], fill=pag)
        d.polygon([(cx + rw, by - bh), (cx + rw*0.85, by - bh - H*0.018), (cx + rw*0.72, by - bh - H*0.045)], fill=pag)
    top_y = base_y - H*(0.055 + 0.105*4) - H*0.085 - H*0.045
    d.line([(cx, top_y), (cx, top_y - H*0.10)], fill=pag_d, width=int(W*0.004))
    for k in range(3):
        d.ellipse([cx - W*0.010, top_y - H*0.075 + k*H*0.022, cx + W*0.010, top_y - H*0.055 + k*H*0.022], outline=pag, width=int(W*0.003))

    # branches from the right edge
    branch_col = wood
    d.line([(W*1.00, H*0.06), (W*0.90, H*0.12), (W*0.82, H*0.10), (W*0.76, H*0.20)], fill=branch_col, width=int(W*0.006), joint='curve')
    d.line([(W*0.90, H*0.12), (W*0.86, H*0.02)], fill=branch_col, width=int(W*0.004), joint='curve')
    d.line([(W*0.82, H*0.10), (W*0.74, H*0.06)], fill=branch_col, width=int(W*0.0035), joint='curve')
    d.line([(W*0.00, H*0.30), (W*0.07, H*0.24), (W*0.12, H*0.26)], fill=branch_col, width=int(W*0.005), joint='curve')

    spots = [(0.985, 0.10, 46), (0.93, 0.06, 40), (0.885, 0.15, 44), (0.82, 0.12, 38), (0.78, 0.21, 34),
             (0.95, 0.22, 36), (0.87, 0.26, 30),
             (0.02, 0.29, 34), (0.07, 0.23, 30), (0.12, 0.28, 28)]
    for sx, sy, r in spots:
        cluster(d, W*sx, H*sy, r*S*1.4, petal, pcenter)

    random.seed(11)
    for _ in range(40):
        x, y = random.uniform(0, W), random.uniform(H*0.15, H*0.95)
        rr = random.uniform(2.5, 6) * S
        d.ellipse([x-rr, y-rr*0.7, x+rr, y+rr*0.7], fill=petal + (140,))

    img = img.filter(ImageFilter.SMOOTH)
    return img.resize((W//2, H//2), Image.LANCZOS)

for dark in (False, True):
    art = scene(dark)
    art.save(os.path.join(APP, 'drawable-nodpi', 'header_dark.png' if dark else 'header_light.png'))
    art.crop((0, int(art.height*0.42), art.width, art.height)).save(
        os.path.join(APP, 'drawable-nodpi', 'art_footer_dark.png' if dark else 'art_footer_light.png'))

sheet = Image.new('RGB', (1100, 700), (250, 250, 250))
sheet.paste(Image.open(os.path.join(APP,'drawable-nodpi','header_light.png')).resize((1080,560)), (10, 10))
sheet.paste(Image.open(os.path.join(APP,'drawable-nodpi','header_dark.png')).resize((540,280)), (10, 400))
sheet.paste(Image.open(os.path.join(APP,'drawable-nodpi','art_footer_light.png')).resize((540,280)), (560, 400))
sheet.save('/downloads/asset_check.png')
print('ok')
