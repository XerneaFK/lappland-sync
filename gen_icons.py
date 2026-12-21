from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

BASE = Path(__file__).resolve().parent
RES = BASE / "app" / "src" / "main" / "res"

def font(name, size):
    return ImageFont.truetype(str(Path(r"C:\Windows\Fonts") / name), size)

def wolf(d, cx, cy, s, fill=(243, 241, 236), eye=(11, 11, 15)):
    # стилизованный волк (геометрия), s — общий размер
    def p(pts):
        return [(cx + (x - 24) * s / 48.0, cy + (y - 24) * s / 48.0) for x, y in pts]
    d.polygon(p([(3, 1.5), (9.2, 2.2), (8.4, 8.4)]), fill=fill)
    d.polygon(p([(21, 1.5), (14.8, 2.2), (15.6, 8.4)]), fill=fill)
    d.polygon(p([(6.2, 7.2), (17.8, 7.2), (19.8, 13), (12, 22.2), (4.2, 13)]), fill=fill)
    d.polygon(p([(8.6, 10.4), (11, 10.4), (9.8, 12.6)]), fill=eye)
    d.polygon(p([(15.4, 10.4), (13, 10.4), (14.2, 12.6)]), fill=eye)
    d.polygon(p([(11.1, 16), (12.9, 16), (12, 18.6)]), fill=(209, 16, 46))

# ---------- иконка ----------
def icon(size):
    img = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, 511, 511], radius=110, fill=(11, 11, 15, 255))
    # красная диагональная полоса
    d.polygon([(360, 0), (512, 0), (512, 110), (150, 512), (0, 512), (0, 400)], fill=(209, 16, 46, 255))
    # тёмная подложка под волка
    d.ellipse([116, 96, 396, 376], fill=(11, 11, 15, 255))
    wolf(d, 256, 254, 250)
    # рамка
    d.rounded_rectangle([8, 8, 503, 503], radius=104, outline=(209, 16, 46, 255), width=10)
    return img.resize((size, size), Image.LANCZOS)

for name, size in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
    out = RES / ("mipmap-" + name) / "ic_launcher.png"
    icon(size).save(out)
    print("icon", out, size)

# ---------- превью виджета ----------
W, H = 600, 372
img = Image.new("RGB", (W, H), (150, 0, 30))
d = ImageDraw.Draw(img)
d.rounded_rectangle([6, 6, W - 7, H - 7], radius=44, fill=(14, 14, 20), outline=(209, 16, 46), width=4)
# header
f_head = font("segoeuib.ttf", 25)
f_small = font("segoeui.ttf", 18)
f_tiny = font("segoeui.ttf", 15)
f_tinyb = font("segoeuib.ttf", 15)
f_action = font("segoeuib.ttf", 34)
wolf(d, 50, 46, 42)
d.text((74, 26), "LAPPLAND // SYNC", font=f_head, fill=(243, 241, 236))
d.text((W - 62, 20), "↻", font=font("seguisym.ttf", 34), fill=(209, 16, 46))
# partner card
d.rounded_rectangle([28, 84, W - 28, 236], radius=30, fill=(22, 22, 30), outline=(46, 46, 58), width=2)
d.ellipse([48, 108, 142, 202], fill=(34, 16, 24), outline=(209, 16, 46), width=3)
d.text((78, 136), "🦊", font=font("seguisym.ttf", 34), fill=(255, 255, 255))
d.text((160, 102), "ДРУГ", font=f_tinyb, fill=(155, 152, 165))
d.text((160, 128), "смотрю тикток", font=f_action, fill=(243, 241, 236))
d.text((160, 180), "обновлено 2 мин назад", font=f_tiny, fill=(111, 108, 120))
d.text((160, 204), "ТЫ · сплю", font=f_tiny, fill=(155, 152, 165))
# quick buttons
labels = ["тикток", "сру", "курю", "сплю", "ещё"]
x = 30
bw = (W - 60 - 4 * 12) // 5
for i, lab in enumerate(labels):
    bx = 30 + i * (bw + 12)
    active = (i == 3)
    d.rounded_rectangle([bx, 252, bx + bw, 344], radius=22,
                        fill=(58, 10, 20) if active else (28, 28, 38),
                        outline=(224, 23, 52) if active else (51, 51, 63), width=3)
    f = f_tinyb if active else f_tiny
    tw = d.textlength(lab, font=f)
    d.text((bx + (bw - tw) / 2, 286), lab, font=f, fill=(243, 241, 236))

img.save(RES / "drawable" / "widget_preview.png")
print("widget preview saved")

