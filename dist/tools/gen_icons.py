from PIL import Image, ImageDraw, ImageFont
import os
APP = os.path.expanduser('~/nihongo/app/res')
FONT = '/usr/share/fonts/truetype/droid/DroidSansFallbackFull.ttf'
BG = (46, 110, 104, 255)      # #2E6E68
FG = (255, 255, 255, 255)
GLYPH = 'あ'

def rounded(size, radius_ratio, bg, glyph, glyph_ratio, fg, transparent=False):
    S = 4  # supersample
    W = size * S
    img = Image.new('RGBA', (W, W), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if not transparent:
        r = int(W * radius_ratio)
        d.rounded_rectangle([0, 0, W - 1, W - 1], radius=r, fill=bg)
    if glyph:
        px = int(W * glyph_ratio)
        f = ImageFont.truetype(FONT, px)
        # center glyph by its own bbox
        l, t, rr, bb = d.textbbox((0, 0), glyph, font=f)
        x = (W - (rr - l)) / 2 - l
        y = (W - (bb - t)) / 2 - t
        d.text((x, y), glyph, font=f, fill=fg)
    return img.resize((size, size), Image.LANCZOS)

dens = {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}
for name, k in dens.items():
    d = os.path.join(APP, 'mipmap-' + name)
    os.makedirs(d, exist_ok=True)
    # legacy launcher icon (square with rounded corners baked in)
    s = int(48 * k)
    rounded(s, 0.22, BG, GLYPH, 0.62, FG).save(os.path.join(d, 'ic_launcher.png'))
    # adaptive foreground: 108dp canvas, glyph inside 72dp safe zone
    fg = int(108 * k)
    rounded(fg, 0, None, GLYPH, 0.46, FG, transparent=True).save(os.path.join(d, 'ic_launcher_fg.png'))

# notification small icon: white silhouette on transparent, 24dp
for name, k in dens.items():
    d = os.path.join(APP, 'drawable-' + name)
    os.makedirs(d, exist_ok=True)
    s = int(24 * k)
    rounded(s, 0, None, GLYPH, 0.86, FG, transparent=True).save(os.path.join(d, 'ic_stat.png'))
print('icons written')
