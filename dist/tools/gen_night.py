from PIL import Image, ImageDraw, ImageFilter
import math, os, random

OUT = os.path.expanduser('~/nihongo/app/res/drawable-nodpi')
W, H = 720, 1280


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


DAY_STOPS = [(0.00, (250, 224, 234)), (0.28, (253, 236, 240)), (0.50, (255, 245, 238)),
             (0.63, (255, 236, 226)), (0.72, (250, 232, 232)), (0.86, (247, 234, 226)),
             (1.00, (243, 230, 220))]
NIGHT_STOPS = [(0.00, (8, 11, 34)), (0.28, (26, 22, 66)), (0.50, (58, 38, 92)),
               (0.63, (108, 62, 104)), (0.72, (60, 44, 92)), (0.86, (16, 20, 48)),
               (1.00, (8, 12, 32))]


def sky(w, h, stops=None):
    stops = stops or NIGHT_STOPS
    img = Image.new('RGB', (w, h), stops[0][1])
    d = ImageDraw.Draw(img)
    for y in range(h):
        t = y / (h - 1)
        for i in range(len(stops) - 1):
            a, b = stops[i], stops[i + 1]
            if a[0] <= t <= b[0]:
                k = (t - a[0]) / max(1e-6, (b[0] - a[0]))
                d.line([(0, y), (w, y)], fill=lerp(a[1], b[1], k))
                break
    return img


def glow(img, cx, cy, r, color, strength=110):
    layer = Image.new('RGBA', img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    steps = 16
    for i in range(steps, 0, -1):
        rr = r * i / steps
        a = int(strength * (1 - i / steps) ** 1.6)
        d.ellipse([cx - rr, cy - rr, cx + rr, cy + rr], fill=color + (a,))
    layer = layer.filter(ImageFilter.GaussianBlur(r * 0.08))
    img.alpha_composite(layer) if img.mode == 'RGBA' else img.paste(
        Image.alpha_composite(img.convert('RGBA'), layer).convert('RGB'), (0, 0))


def stars(d, w, h, seed=3, n=150):
    rnd = random.Random(seed)
    for _ in range(n):
        x = rnd.uniform(0, w)
        y = rnd.uniform(0, h * 0.55)
        r = rnd.choice([0.8, 1.0, 1.2, 1.8])
        a = rnd.randint(90, 235)
        d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 255, 255, a))


def blossom(d, cx, cy, r, petal=(246, 168, 200), center=(255, 220, 235), alpha=255):
    for i in range(5):
        a = math.pi * 2 * i / 5 - math.pi / 2
        px, py = cx + math.cos(a) * r * 0.55, cy + math.sin(a) * r * 0.55
        d.ellipse([px - r * 0.44, py - r * 0.44, px + r * 0.44, py + r * 0.44],
                  fill=petal + (alpha,))
    d.ellipse([cx - r * 0.20, cy - r * 0.20, cx + r * 0.20, cy + r * 0.20], fill=center + (alpha,))


def branch(d, x0, y0, x1, y1, w, color=(44, 28, 40, 255)):
    d.line([(x0, y0), (x1, y1)], fill=color, width=int(w))


def sakura_cluster(d, cx, cy, scale, seed, n=9):
    rnd = random.Random(seed)
    for _ in range(n):
        a = rnd.uniform(0, math.pi * 2)
        rr = rnd.uniform(0, scale * 1.5)
        blossom(d, cx + math.cos(a) * rr, cy + math.sin(a) * rr * 0.8,
                scale * rnd.uniform(0.32, 0.55))


def sakura_corner(d, w, h, side, seed):
    rnd = random.Random(seed)
    if side == 'left':
        x0, y0 = -w * 0.05, h * 0.02
        x1, y1 = w * 0.34, h * 0.20
    else:
        x0, y0 = w * 1.04, h * 0.03
        x1, y1 = w * 0.68, h * 0.19
    branch(d, x0, y0, x1, y1, w * 0.012)
    for i in range(4):
        t = 0.15 + i * 0.22
        bx = x0 + (x1 - x0) * t
        by = y0 + (y1 - y0) * t
        dx = rnd.uniform(-1, 1) * w * 0.05
        dy = rnd.uniform(0.3, 1.0) * h * 0.05
        branch(d, bx, by, bx + dx, by + dy, w * 0.006)
        sakura_cluster(d, bx + dx, by + dy, w * 0.016, seed + i)
    for i in range(3):
        t = 0.35 + i * 0.2
        sakura_cluster(d, x0 + (x1 - x0) * t, y0 + (y1 - y0) * t - h * 0.01, w * 0.020, seed + 20 + i)


def fuji(d, w, h, apex_y=0.50, base_y=0.80, cx=0.5, width=0.95,
         body=(30, 42, 82), snow=(198, 208, 236), shadow=(20, 28, 60)):
    apex = (w * cx, h * apex_y)
    left = (w * (cx - width / 2), h * base_y)
    right = (w * (cx + width / 2), h * base_y)
    d.polygon([apex, right, left], fill=body)
    d.polygon([apex, (w * cx, h * base_y), right], fill=shadow)
    cap = (h * base_y - h * apex_y) * 0.26
    ycap = h * apex_y + cap
    t = cap / max(1e-6, (h * base_y - h * apex_y))
    xL = apex[0] + (left[0] - apex[0]) * t
    xR = apex[0] + (right[0] - apex[0]) * t
    pts = [apex]
    n = 14
    for i in range(n + 1):
        k = i / n
        x = xL + (xR - xL) * k
        y = ycap + math.sin(k * 7) * cap * 0.07
        pts.append((x, y))
    d.polygon(pts, fill=snow)
    for i in range(9):
        k = (i + 0.5) / 9
        x = xL + (xR - xL) * k
        wdt = (xR - xL) * 0.016
        d.polygon([(x - wdt, ycap - cap * 0.06), (x + wdt, ycap - cap * 0.06),
                   (x, ycap + cap * 0.07)], fill=snow)


def pagoda(d, w, h, cx, base_y, scale, lit=True, day=False):
    if day:
        body = (246, 232, 222, 255)
        roof = (146, 74, 62, 255)
        rim = (188, 118, 104, 255)
    else:
        body = (28, 34, 70, 255)
        roof = (16, 20, 46, 255)
        rim = (168, 122, 160, 255)
    tw = w * 0.055 * scale
    top_y = base_y - h * 0.17 * scale
    d.polygon([(cx - tw * 0.62, top_y), (cx + tw * 0.62, top_y),
               (cx + tw, base_y), (cx - tw, base_y)], fill=body)
    if lit:
        for row in range(4):
            ry = top_y + (base_y - top_y) * (0.22 + row * 0.2)
            for k in (-1, 0, 1):
                wx = cx + k * tw * 0.42
                d.rectangle([wx - tw * 0.10, ry - tw * 0.10, wx + tw * 0.10, ry + tw * 0.10],
                            fill=(250, 178, 96, 230))
    for i in range(3):
        y = top_y + (base_y - top_y) * (i * 0.33 + 0.12)
        rw = tw * (1.55 - i * 0.14)
        rh = h * 0.020 * scale
        d.polygon([(cx - rw, y), (cx - rw * 0.35, y - rh), (cx, y - rh * 1.25),
                   (cx + rw * 0.35, y - rh), (cx + rw, y)], fill=roof)
        d.line([(cx - rw, y), (cx + rw, y)], fill=rim, width=max(1, int(1.6 * scale)))
    top = top_y - h * 0.020 * scale
    d.line([(cx, top), (cx, top - h * 0.030 * scale)], fill=rim, width=max(1, int(2 * scale)))
    d.ellipse([cx - tw * 0.09, top - h * 0.040 * scale, cx + tw * 0.09, top - h * 0.026 * scale],
              fill=(214, 180, 120, 255))


def torii(d, w, h, cx, base_y, scale, color=(214, 74, 66, 255), dark=(150, 44, 44, 255)):
    hw = w * 0.16 * scale
    top = base_y - h * 0.10 * scale
    pillar = max(3, int(w * 0.016 * scale))
    d.rectangle([cx - hw * 0.78, top + h * 0.012, cx - hw * 0.78 + pillar, base_y], fill=color)
    d.rectangle([cx + hw * 0.78 - pillar, top + h * 0.012, cx + hw * 0.78, base_y], fill=color)
    d.rectangle([cx - hw, top, cx + hw, top + h * 0.016], fill=dark)
    d.rectangle([cx - hw * 0.92, top + h * 0.030, cx + hw * 0.92, top + h * 0.046], fill=color)
    d.rectangle([cx - hw * 0.06, top + h * 0.03, cx + hw * 0.06, top + h * 0.075], fill=dark)


def clouds(d, w, h, y=0.70, seed=5):
    rnd = random.Random(seed)
    for i in range(5):
        cy = h * (y + rnd.uniform(-0.03, 0.04))
        cx = rnd.uniform(0, w)
        cw = rnd.uniform(w * 0.18, w * 0.42)
        ch = rnd.uniform(h * 0.005, h * 0.011)
        a = rnd.randint(14, 30)
        d.ellipse([cx - cw, cy - ch, cx + cw, cy + ch], fill=(246, 190, 210, a))


def water(d, w, h, y0=0.80, color=(10, 16, 40)):
    d.rectangle([0, h * y0, w, h], fill=color + (255,))
    rnd = random.Random(9)
    for i in range(70):
        y = h * y0 + rnd.uniform(0, h * (1 - y0))
        x = rnd.uniform(0, w)
        ln = rnd.uniform(w * 0.02, w * 0.10)
        a = int(rnd.uniform(12, 40))
        d.line([(x, y), (x + ln, y)], fill=(150, 170, 230, a), width=1)


def scrims(img, day=False):
    w, h = img.size
    layer = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    tone = (255, 248, 244) if day else (6, 8, 24)
    top = 70 if day else 120
    bottom = 150 if day else 190
    for y in range(int(h * 0.16)):
        a = int(top * (1 - y / (h * 0.16)))
        d.line([(0, y), (w, y)], fill=tone + (a,))
    for y in range(int(h * 0.70), h):
        t = (y - h * 0.70) / (h * 0.30)
        a = int(bottom * min(1, t * 1.25))
        d.line([(0, y), (w, y)], fill=tone + (a,))
    return Image.alpha_composite(img.convert('RGBA'), layer).convert('RGB')


def make(name, cfg):
    day = cfg.get('day', False)
    img = sky(W, H, DAY_STOPS if day else NIGHT_STOPS).convert('RGBA')
    d = ImageDraw.Draw(img)
    if cfg.get('stars', True) and not day:
        stars(d, W, H, seed=cfg.get('seed', 3), n=cfg.get('nstars', 150))
    if cfg.get('moon'):
        mx, my, mr = W * cfg.get('moon_x', 0.5), H * cfg.get('moon_y', 0.13), W * 0.085
        glow(img, mx, my, mr * 3.2, (222, 228, 255), 70)
        d = ImageDraw.Draw(img)
        d.ellipse([mx - mr, my - mr, mx + mr, my + mr], fill=(246, 244, 226, 255))
        d.ellipse([mx - mr * 0.45, my - mr * 0.35, mx + mr * 0.55, my + mr * 0.75],
                  fill=(232, 228, 214, 60))
    if cfg.get('clouds', True):
        clouds(d, W, H, y=cfg.get('cloud_y', 0.685), seed=cfg.get('seed', 3))
    if cfg.get('fuji', True):
        if day:
            fuji(d, W, H, apex_y=cfg.get('apex_y', 0.50), base_y=cfg.get('base_y', 0.80),
                 cx=cfg.get('fuji_cx', 0.5), width=cfg.get('fuji_w', 1.0),
                 body=(120, 142, 176), snow=(255, 255, 255), shadow=(100, 122, 158))
        else:
            fuji(d, W, H, apex_y=cfg.get('apex_y', 0.50), base_y=cfg.get('base_y', 0.80),
                 cx=cfg.get('fuji_cx', 0.5), width=cfg.get('fuji_w', 1.0))
    if cfg.get('pagoda'):
        pagoda(d, W, H, W * cfg['pagoda'][0], H * cfg['pagoda'][1], cfg.get('pagoda_scale', 1.0), day=day)
    if cfg.get('torii'):
        torii(d, W, H, W * cfg.get('torii_x', 0.5), H * cfg.get('torii_y', 0.86),
              cfg.get('torii_scale', 1.0))
    if cfg.get('water', True):
        water(d, W, H, y0=cfg.get('water_y', 0.865),
              color=(206, 214, 232) if day else (10, 16, 40))
    if cfg.get('sakura', True):
        sakura_corner(d, W, H, 'left', seed=cfg.get('seed', 3) + 1)
        sakura_corner(d, W, H, 'right', seed=cfg.get('seed', 3) + 2)
    out = scrims(img, day)
    path = os.path.join(OUT, name)
    out.save(path, 'JPEG', quality=88, optimize=True)
    print('wrote', path, os.path.getsize(path) // 1024, 'KB')


SCENES = {
    'bg_night_home.jpg': dict(seed=3, pagoda=(0.78, 0.79), pagoda_scale=1.7, torii=True,
                              torii_x=0.42, torii_y=0.88, torii_scale=1.25, apex_y=0.44, base_y=0.80),
    'bg_night_alphabet.jpg': dict(seed=5, pagoda=None, torii=True, torii_x=0.52, torii_y=0.95,
                                  torii_scale=1.1, apex_y=0.66, base_y=0.94, water_y=0.95, sakura=True),
    'bg_night_detail.jpg': dict(seed=7, moon=True, moon_x=0.5, moon_y=0.10, pagoda=(0.16, 0.87),
                                pagoda_scale=1.35, torii=False, apex_y=0.58, base_y=0.88,
                                water_y=0.90, sakura=True),
    'bg_night_quiz.jpg': dict(seed=9, pagoda=(0.80, 0.95), pagoda_scale=1.5, torii=False,
                              apex_y=0.62, base_y=0.94, water_y=0.96),
    'bg_night_result.jpg': dict(seed=11, pagoda=(0.14, 0.93), pagoda_scale=1.4, torii=False,
                                apex_y=0.62, base_y=0.92, water_y=0.95, nstars=110),
    'bg_night_plain.jpg': dict(seed=13, pagoda=None, torii=False, apex_y=0.74, base_y=0.98,
                               water_y=0.99, sakura=True, nstars=120),
}

if __name__ == '__main__':
    for n, c in SCENES.items():
        make(n, c)
    for n, c in SCENES.items():
        d = dict(c)
        d['day'] = True
        d['stars'] = False
        make(n.replace('bg_night_', 'bg_light_'), d)
