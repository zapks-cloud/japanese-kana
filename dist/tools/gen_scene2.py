from PIL import Image, ImageDraw
import math, os, random

APP = os.path.expanduser('~/nihongo/app/res')


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def vgrad(w, h, top, bottom):
    img = Image.new('RGB', (w, h), top)
    d = ImageDraw.Draw(img)
    for y in range(h):
        d.line([(0, y), (w, y)], fill=lerp(top, bottom, y / max(1, h - 1)))
    return img


def flower(d, cx, cy, r, petal, center):
    for i in range(5):
        a = math.pi * 2 * i / 5 - math.pi / 2
        px, py = cx + math.cos(a) * r * 0.58, cy + math.sin(a) * r * 0.58
        d.ellipse([px - r * 0.46, py - r * 0.46, px + r * 0.46, py + r * 0.46], fill=petal)
    d.ellipse([cx - r * 0.20, cy - r * 0.20, cx + r * 0.20, cy + r * 0.20], fill=center)


def scene(dark=False):
    W, H = 2160, 1000
    if dark:
        sky_top, sky_bot = (12, 21, 36), (26, 40, 62)
        far1, far2 = (34, 52, 76), (44, 64, 90)
        body, snow = (34, 56, 86), (156, 176, 202)
        pag, pag_d = (120, 64, 60), (94, 50, 48)
        petal, pcenter = (188, 134, 156), (146, 96, 118)
        wood, ground = (92, 66, 70), (15, 27, 42)
        sun = (210, 226, 248, 24)
    else:
        sky_top, sky_bot = (252, 232, 236), (253, 245, 236)
        far1, far2 = (208, 219, 231), (186, 201, 218)
        body, snow = (44, 75, 107), (255, 255, 255)
        pag, pag_d = (176, 74, 62), (144, 58, 50)
        petal, pcenter = (246, 198, 212), (231, 158, 178)
        wood, ground = (112, 78, 66), (244, 233, 219)
        sun = (255, 246, 226, 110)

    img = vgrad(W, H, sky_top, sky_bot)
    d = ImageDraw.Draw(img, 'RGBA')

    d.ellipse([W * 0.05, H * 0.10, W * 0.05 + W * 0.13, H * 0.10 + W * 0.13], fill=sun)

    d.polygon([(0, H * 0.88), (W * 0.10, H * 0.60), (W * 0.26, H * 0.88)], fill=far1)
    d.polygon([(W * 0.14, H * 0.88), (W * 0.30, H * 0.54), (W * 0.47, H * 0.88)], fill=far2)

    apex = (W * 0.62, H * 0.16)
    left = (W * 0.13, H * 0.88)
    right = (W * 0.99, H * 0.88)
    mountain = [apex, right, left]
    d.polygon(mountain, fill=body)

    cap_h = H * 0.20
    half = (right[0] - apex[0]) * (cap_h / (right[1] - apex[1]))
    cap_bottom = apex[1] + cap_h
    layer = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    dl = ImageDraw.Draw(layer, 'RGBA')
    pts = [apex]
    steps = 7
    xs = []
    for i in range(steps + 1):
        t = i / steps
        xs.append(apex[0] - half * 0.98 + 2 * half * 0.98 * t)
    for i, x in enumerate(xs):
        y = cap_bottom - (H * 0.035 if i % 2 == 0 else 0)
        pts.append((x, y))
    dl.polygon(pts, fill=snow)
    mask = Image.new('L', (W, H), 0)
    ImageDraw.Draw(mask).polygon(mountain, fill=255)
    img.paste(layer, (0, 0), Image.composite(layer.split()[3], Image.new('L', (W, H), 0), mask))

    d.rectangle([0, H * 0.88, W, H], fill=ground)

    cx = W * 0.155
    base = H * 0.88
    tiers = 3
    for i in range(tiers):
        bw = W * (0.040 - 0.006 * i)
        by = base - H * (0.045 + 0.115 * i)
        bh = H * 0.085
        d.rectangle([cx - bw * 0.62, by - bh, cx + bw * 0.62, by], fill=pag_d)
        rw = bw * 1.85
        rh = H * 0.055
        d.polygon([(cx - rw, by - bh + H * 0.012), (cx + rw, by - bh + H * 0.012),
                   (cx + rw * 0.62, by - bh - rh), (cx - rw * 0.62, by - bh - rh)], fill=pag)
    top = base - H * (0.045 + 0.115 * (tiers - 1)) - H * 0.085 - H * 0.055
    d.line([(cx, top), (cx, top - H * 0.09)], fill=pag_d, width=int(W * 0.0035))

    # torii gate
    tcx = W * 0.70
    tbase = H * 0.885
    th = H * 0.40
    tw = W * 0.075
    torii = (188, 62, 50) if not dark else (120, 44, 40)
    torii_d = (150, 48, 40) if not dark else (96, 34, 32)
    d.rectangle([tcx - tw * 0.92, tbase - th, tcx - tw * 0.72, tbase], fill=torii_d)
    d.rectangle([tcx + tw * 0.72, tbase - th, tcx + tw * 0.92, tbase], fill=torii_d)
    # top beam with upswept ends
    d.polygon([(tcx - tw * 1.22, tbase - th * 0.97), (tcx + tw * 1.22, tbase - th * 0.97),
               (tcx + tw * 1.10, tbase - th * 0.86), (tcx - tw * 1.10, tbase - th * 0.86)], fill=torii)
    d.polygon([(tcx - tw * 1.30, tbase - th * 0.99), (tcx - tw * 1.10, tbase - th * 0.90),
               (tcx - tw * 1.22, tbase - th * 0.97)], fill=torii)
    d.polygon([(tcx + tw * 1.30, tbase - th * 0.99), (tcx + tw * 1.10, tbase - th * 0.90),
               (tcx + tw * 1.22, tbase - th * 0.97)], fill=torii)
    # second beam
    d.rectangle([tcx - tw * 0.95, tbase - th * 0.74, tcx + tw * 0.95, tbase - th * 0.66], fill=torii)

    d.line([(W * 1.02, H * 0.02), (W * 0.92, H * 0.10), (W * 0.84, H * 0.08), (W * 0.79, H * 0.16)],
           fill=wood, width=int(W * 0.0045), joint='curve')
    d.line([(W * 0.92, H * 0.10), (W * 0.88, H * 0.02)], fill=wood, width=int(W * 0.003), joint='curve')
    d.line([(W * 0.84, H * 0.08), (W * 0.76, H * 0.04)], fill=wood, width=int(W * 0.0028), joint='curve')
    d.line([(-W * 0.02, H * 0.34), (W * 0.06, H * 0.28), (W * 0.13, H * 0.31)],
           fill=wood, width=int(W * 0.004), joint='curve')
    d.line([(W * 0.06, H * 0.28), (W * 0.08, H * 0.20)], fill=wood, width=int(W * 0.0026), joint='curve')

    nodes = [(0.985, 0.045), (0.945, 0.085), (0.905, 0.055), (0.875, 0.105), (0.835, 0.075),
             (0.795, 0.145), (0.805, 0.045), (0.925, 0.135), (0.955, 0.165),
             (0.02, 0.315), (0.055, 0.265), (0.085, 0.295), (0.105, 0.225), (0.125, 0.315)]
    for i, (nx, ny) in enumerate(nodes):
        r = W * 0.0085 * (1.0 if i % 2 == 0 else 0.82)
        flower(d, W * nx, H * ny, r, petal, pcenter)
        if i % 2 == 0:
            flower(d, W * nx + r * 2.1, H * ny + r * 0.6, r * 0.7, petal, pcenter)

    random.seed(5)
    for _ in range(22):
        x, y = random.uniform(0, W), random.uniform(H * 0.15, H * 0.92)
        rr = random.uniform(2.0, 4.5)
        d.ellipse([x - rr, y - rr * 0.65, x + rr, y + rr * 0.65], fill=petal + (130,))

    return img.resize((W // 2, H // 2), Image.LANCZOS)


for dark in (False, True):
    art = scene(dark)
    art.save(os.path.join(APP, 'drawable-nodpi', 'header_dark.png' if dark else 'header_light.png'))
    art.crop((0, int(art.height * 0.45), art.width, art.height)).save(
        os.path.join(APP, 'drawable-nodpi', 'art_footer_dark.png' if dark else 'art_footer_light.png'))

sheet = Image.new('RGB', (1090, 520), (245, 245, 245))
sheet.paste(Image.open(os.path.join(APP, 'drawable-nodpi', 'header_light.png')).resize((1080, 500)), (5, 5))
sheet.save('/downloads/asset_check.png')
print('ok', Image.open(os.path.join(APP, 'drawable-nodpi', 'header_light.png')).size)
