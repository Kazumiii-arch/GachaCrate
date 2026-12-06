"""Mock-ups of the GachaCrate screens as Minecraft would draw them (GUI scale 2, 1920x1080).
Layout numbers match com.kazumiii.gachacrate.pack.Layout. Output: build/preview/*.png"""
import os, sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont, ImageEnhance

ROOT = os.path.join(os.path.dirname(__file__), "..")
UI = os.path.join(ROOT, "src/main/resources/pack/ui")
ART = os.path.join(ROOT, "src/main/resources/art")
OUT = os.path.join(ROOT, "build/preview"); os.makedirs(OUT, exist_ok=True)
G = 2                       # screen pixels per GUI pixel
SW, SH = 960, 540           # GUI size at 1920x1080, scale 2
LEFT, TOP = (SW - 176) // 2, (SH - 222) // 2
MC = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 15)

def ui(name): return Image.open(os.path.join(UI, name + ".png")).convert("RGBA")

def cover(img, w, h):
    r = max(w / img.width, h / img.height)
    img = img.resize((int(img.width * r + .5), int(img.height * r + .5)), Image.LANCZOS)
    x, y = (img.width - w) // 2, (img.height - h) // 2
    return img.crop((x, y, x + w, y + h))

def world():
    img = Image.new("RGBA", (SW * G, SH * G))
    d = ImageDraw.Draw(img)
    for y in range(SH * G):
        d.line([(0, y), (SW * G, y)], fill=(90 + y // 30, 140 + y // 40, 200, 255) if y < 600 else (70, 110, 50, 255))
    return Image.alpha_composite(img, Image.new("RGBA", img.size, (16, 16, 16, 150)))  # container dim

def put(scr, img, gx, gy, gh=None):
    """Draw a glyph image at chest-relative GUI position (gx, gy), gh = glyph height in GUI px."""
    if gh is not None and img.height != gh * G:
        img = img.resize((int(img.width * gh * G / img.height), gh * G), Image.NEAREST if img.height < 40 else Image.LANCZOS)
    scr.alpha_composite(img, ((LEFT + gx) * G, (TOP + gy) * G))

def chest(scr):
    d = ImageDraw.Draw(scr)
    d.rectangle([LEFT * G, TOP * G, (LEFT + 176) * G, (TOP + 222) * G], fill=(198, 198, 198, 255))

def slot_item(scr, slot, color, label=None, top=True):
    if top: x, y = 8 + 18 * (slot % 9), 18 + 18 * (slot // 9)
    else:
        r, c = divmod(slot, 9); x = 8 + 18 * c; y = 140 + 18 * r if r < 3 else 198
    d = ImageDraw.Draw(scr)
    X, Y = (LEFT + x) * G, (TOP + y) * G
    d.rectangle([X + 4, Y + 4, X + 28, Y + 28], fill=color)
    if label: d.text((X + 6, Y + 6), label, fill=(255, 255, 255), font=MC)

def text(scr, gx, s, color=(255, 255, 255)):
    d = ImageDraw.Draw(scr)
    d.text(((LEFT + gx) * G, (TOP + 6) * G - 3), s, fill=color, font=MC)

def player_inv(scr):
    import random; random.seed(3)
    for s in range(36):
        if random.random() < .45: slot_item(scr, s, (random.randint(60, 200), random.randint(60, 200), random.randint(60, 200), 255), top=False)

def bg(art, chrome):
    a = cover(Image.open(art).convert("RGBA"), 768, 480)
    return Image.alpha_composite(a, ui(chrome))

def big_icon(color):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    d.line([(2, 13), (13, 2)], fill=color, width=3); d.line([(1, 10), (5, 14)], fill=(120, 80, 30, 255), width=2)
    return img

def digits(scr, gx, gy, s):
    x = gx
    for ch in s:
        g = ui("digit_" + ("comma" if ch == "," else ch)); put(scr, g, x, gy, 9); x += g.width // 2 + 1
    return x

def num_width(s):
    return sum(ui("digit_" + ("comma" if c == "," else c)).width // 2 + 1 for c in s)

def cost(scr, cx, gy, amount):
    s = f"{amount:,}"; w = num_width(s) + 10
    x = cx - w // 2; put(scr, ui("gem"), x, gy, 9); digits(scr, x + 10, gy, s)

# ---------------------------------------------------------------- banner screen
def banner_screen(name, art, title, featured_color):
    scr = world(); chest(scr)
    put(scr, bg(os.path.join(ART, "banners", art), "chrome_banner"), -104, -9, 240)
    put(scr, ui("card_gold"), -96, 26, 84)
    put(scr, big_icon(featured_color), -88, 36, 48)
    put(scr, ui("stars_5_gold"), -86, 89, 12)
    text(scr, -96, title, (255, 214, 120))
    text(scr, 230, "◆ 1,600", (230, 170, 255))
    for i, c in enumerate([(220, 120, 40, 255), (90, 140, 230, 255)]): slot_item(scr, i, c)
    slot_item(scr, 45, (120, 90, 60, 255), "?"); slot_item(scr, 53, (200, 180, 80, 255), "H")
    cost(scr, 25 + 27, 113, 160); cost(scr, 97 + 27, 113, 1600)
    player_inv(scr)
    scr.convert("RGB").save(os.path.join(OUT, name + ".png"))

banner_screen("banner_dawnfire", "dawnfire.jpg", "Dawnfire Ascension", (255, 150, 60, 255))
banner_screen("banner_starlight", "starlight.jpg", "Starlight Prayer", (140, 200, 255, 255))

# ---------------------------------------------------------------- reveal screen
def reveal_screen(name, rarity, n, title):
    scr = world(); chest(scr)
    put(scr, bg(os.path.join(ART, "reveal.jpg"), "chrome_reveal"), -104, -9, 240)
    put(scr, ui(f"burst_{rarity}_1"), 18, -8, 140)
    put(scr, ui(f"card_{rarity}"), 56, 20, 84)
    put(scr, big_icon((255, 150, 60, 255)), 64, 32, 48)
    st = ui(f"stars_{n}_{rarity}"); put(scr, st, 88 - st.width // 4, 83, 12)
    put(scr, ui("skip"), 151, 107, 18)
    text(scr, 30, title, {5: (255, 200, 80), 4: (220, 150, 255), 3: (150, 200, 255)}[n])
    player_inv(scr)
    scr.convert("RGB").save(os.path.join(OUT, name + ".png"))

reveal_screen("reveal_5", "gold", 5, "Dawnfire, the Ember Blade")
reveal_screen("reveal_4", "purple", 4, "Ashen Bow")

# ---------------------------------------------------------------- summary
scr = world(); chest(scr)
put(scr, bg(os.path.join(ART, "reveal.jpg"), "chrome_summary_10"), -104, -9, 240)
rar = ["gold", "purple", "purple", "blue", "blue", "blue", "blue", "blue", "blue", "blue"]
col = {"gold": (255, 170, 60, 255), "purple": (190, 110, 255, 255), "blue": (110, 170, 255, 255)}
slots = [0, 2, 4, 6, 8, 18, 20, 22, 24, 26]
for s, r in zip(slots, rar):
    x, y = 8 + 18 * (s % 9), 18 + 18 * (s // 9)
    put(scr, ui(f"slot_{r}"), x - 3, y - 3, 22)
for s, r in zip(slots, rar): slot_item(scr, s, col[r])
text(scr, 70, "Results", (255, 230, 180))
cost(scr, 97 + 27, 113, 1600)
player_inv(scr)
scr.convert("RGB").save(os.path.join(OUT, "summary.png"))

# ---------------------------------------------------------------- meteor (title overlay + subtitle)
def meteor_frame(rarity, f):
    scr = Image.new("RGBA", (SW * G, SH * G), (110, 150, 210, 255))
    ov = ui("overlay_dark")
    ov = ov.resize((int(ov.width * 4 * G), int(256 * 4 * G)), Image.LANCZOS)
    scr.alpha_composite(ov, ((SW * G - ov.width) // 2, (SH * G - ov.height) // 2))
    m = ui(f"meteor_{rarity}_{f}"); m = m.resize((int(m.width * 400 / m.height) * G, 400 * G), Image.LANCZOS)
    scr.alpha_composite(m, ((SW * G - m.width) // 2, (SH * G - m.height) // 2))
    return scr
strip = Image.new("RGB", (1920 * 3 // 4, 1080 * 3 // 4 * 2))
for i, f in enumerate([4, 7]):
    strip.paste(meteor_frame("gold", f).convert("RGB").resize((1440, 810)), (0, 810 * i))
strip.save(os.path.join(OUT, "meteor_gold.png"))
print("previews in", OUT)
