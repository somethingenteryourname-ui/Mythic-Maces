"""Contact sheet of the mace textures (frame 0, and a later frame), upscaled. Run: python3 tools/preview.py out.png [names]"""
import os
import sys

from PIL import Image, ImageDraw

TEX = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'mythicmaces', 'textures', 'item')
out = sys.argv[1]
names = sys.argv[2:] or sorted(f[:-4] for f in os.listdir(TEX) if f.endswith('.png') and not f.startswith('fx_'))
S = 4
cell = 64 * S + 16
cols = 5
rows = (len(names) + cols - 1) // cols
sheet = Image.new('RGBA', (cols * cell, rows * (cell + 14)), (58, 60, 70, 255))
d = ImageDraw.Draw(sheet)
for i, n in enumerate(names):
    im = Image.open(os.path.join(TEX, n + '.png')).convert('RGBA')
    fr = im.crop((0, 0, 64, 64))
    frames = im.height // 64
    if frames > 1:
        alt = im.crop((0, 64 * (frames // 2), 64, 64 * (frames // 2) + 64))
    x, y = (i % cols) * cell, (i // cols) * (cell + 14)
    bg = Image.new('RGBA', (64 * S, 64 * S), (139, 139, 139, 255) if i % 2 else (198, 198, 198, 255))
    bg.alpha_composite(fr.resize((64 * S, 64 * S), Image.NEAREST))
    if frames > 1:
        small = alt.resize((64 * 1, 64 * 1), Image.NEAREST)
        b2 = Image.new('RGBA', (64, 64), (30, 30, 36, 255))
        b2.alpha_composite(small)
        bg.paste(b2, (64 * S - 64, 0))
    sheet.paste(bg, (x + 8, y + 8))
    d.text((x + 10, y + cell - 4), n, fill=(255, 255, 255, 255))
sheet.save(out)
print(out, sheet.size)
