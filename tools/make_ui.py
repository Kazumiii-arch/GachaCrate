"""Draws GachaCrate's built-in UI textures (frames, buttons, cards, stars, meteor frames...).

Run: python3 tools/make_ui.py   ->  writes src/main/resources/pack/ui/*.png
Everything is drawn at 2x (2 texture pixels per GUI pixel) so it stays sharp at GUI scale 2+.
Banner/reveal pictures are NOT drawn here: the plugin puts the server's art behind these chrome layers.
"""
import math, os, random
from PIL import Image, ImageDraw, ImageFilter, ImageFont, ImageChops

S = 2  # texture pixels per GUI pixel
OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "pack", "ui")
os.makedirs(OUT, exist_ok=True)
FONT = "/usr/share/texmf/fonts/opentype/public/tex-gyre/texgyrebonum-bold.otf"

GOLD = (246, 196, 92)
GOLD_L = (255, 232, 160)
GOLD_D = (150, 102, 38)
PURPLE = (196, 120, 255)
BLUE = (110, 170, 255)
RARITY = {5: GOLD, 4: PURPLE, 3: BLUE}
NAMES = {5: "gold", 4: "purple", 3: "blue"}


def save(img, name):
    img.save(os.path.join(OUT, name + ".png"), optimize=True)


def font(px):
    return ImageFont.truetype(FONT, px)


def glow(img, radius, strength=1.0):
    """Adds a soft glow of the image's own colors underneath it."""
    blur = img.filter(ImageFilter.GaussianBlur(radius))
    if strength != 1.0:
        a = blur.getchannel("A").point(lambda v: min(255, int(v * strength)))
        blur.putalpha(a)
    return Image.alpha_composite(blur, img)


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def vgradient(w, h, top, bottom):
    img = Image.new("RGBA", (w, h))
    px = img.load()
    for y in range(h):
        c = lerp(top, bottom, y / max(1, h - 1))
        for x in range(w):
            px[x, y] = c
    return img


def diamond(draw, cx, cy, r, fill, outline=None):
    draw.polygon([(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)], fill=fill, outline=outline)


def star_shape(cx, cy, r_out, r_in, points=5, rot=-90):
    pts = []
    for i in range(points * 2):
        r = r_out if i % 2 == 0 else r_in
        a = math.radians(rot + i * 180 / points)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts


def gold_frame(img, box, width=2, corner=True):
    """Ornate double gold line with diamond corners, drawn into img (GUI-pixel box)."""
    d = ImageDraw.Draw(img)
    x0, y0, x1, y1 = [v * S for v in box]
    d.rectangle([x0, y0, x1 - 1, y1 - 1], outline=GOLD_D + (255,), width=width * S)
    d.rectangle([x0 + S, y0 + S, x1 - 1 - S, y1 - 1 - S], outline=GOLD + (255,), width=S)
    d.rectangle([x0 + 4 * S, y0 + 4 * S, x1 - 1 - 4 * S, y1 - 1 - 4 * S], outline=GOLD_D + (200,), width=1)
    if corner:
        for cx, cy in ((x0, y0), (x1, y0), (x0, y1), (x1, y1)):
            diamond(d, cx, cy, 5 * S, GOLD + (255,), GOLD_L + (255,))
            diamond(d, cx, cy, 2 * S, GOLD_L + (255,))
    mid = (x0 + x1) // 2
    for cy in (y0, y1):
        diamond(d, mid, cy, 4 * S, GOLD + (255,), GOLD_L + (255,))


def panel(w, h, top=(18, 20, 40, 225), bottom=(8, 8, 20, 235), border=GOLD, radius=4):
    """Dark rounded panel with a thin gold border (GUI size w x h)."""
    W, H = w * S, h * S
    mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, W - 1, H - 1], radius * S, fill=255)
    body = vgradient(W, H, top, bottom)
    body.putalpha(ImageChops.multiply(body.getchannel("A"), mask))
    d = ImageDraw.Draw(body)
    d.rounded_rectangle([0, 0, W - 1, H - 1], radius * S, outline=border + (255,), width=S)
    d.rounded_rectangle([S + 1, S + 1, W - 2 - S, H - 2 - S], max(1, radius * S - 3), outline=border + (70,), width=1)
    return body


def text_center(img, cx, cy, text, px, fill=(255, 245, 220), shadow=True):
    d = ImageDraw.Draw(img)
    f = font(px)
    l, t, r, b = d.textbbox((0, 0), text, font=f)
    x, y = cx - (r - l) / 2 - l, cy - (b - t) / 2 - t
    if shadow:
        d.text((x + 1, y + 2), text, font=f, fill=(0, 0, 0, 200))
    d.text((x, y), text, font=f, fill=fill + (255,))


def gem_icon(size):
    """Faceted purple gem, size x size texture pixels."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    s = size
    top = [(s * .22, s * .30), (s * .40, s * .12), (s * .60, s * .12), (s * .78, s * .30)]
    d.polygon([top[0], top[1], top[2], top[3], (s * .5, s * .92)], fill=(150, 60, 220, 255))
    d.polygon([top[0], top[1], (s * .5, s * .30)], fill=(220, 160, 255, 255))
    d.polygon([top[1], top[2], (s * .5, s * .30)], fill=(250, 220, 255, 255))
    d.polygon([top[2], top[3], (s * .5, s * .30)], fill=(200, 120, 255, 255))
    d.polygon([top[0], (s * .5, s * .30), (s * .5, s * .92)], fill=(180, 90, 245, 255))
    d.polygon([top[3], (s * .5, s * .30), (s * .5, s * .92)], fill=(110, 40, 180, 255))
    d.polygon([top[0], top[1], top[2], top[3], (s * .5, s * .92)], outline=(60, 10, 100, 255))
    return img


# ---------------------------------------------------------------- shared pieces
def inventory_panel():
    """Backdrop for the player's own inventory (chest x 3..173, y 127..221) with slot squares."""
    p = panel(170, 95, top=(14, 14, 28, 215), bottom=(6, 6, 14, 230), border=GOLD_D, radius=3)
    d = ImageDraw.Draw(p)
    for r in range(4):
        y = (140 + 18 * r if r < 3 else 198) - 1 - 127
        for c in range(9):
            x = 7 + 18 * c - 3
            d.rectangle([x * S, y * S, (x + 18) * S - 1, (y + 18) * S - 1], fill=(255, 255, 255, 14), outline=(255, 220, 160, 40))
    return p


def button(w, h, label, hot=False):
    top = (70, 40, 120, 240) if hot else (34, 36, 70, 235)
    bot = (30, 14, 60, 245) if hot else (12, 12, 30, 245)
    p = panel(w, h, top=top, bottom=bot, border=GOLD_L if hot else GOLD, radius=5)
    text_center(p, p.width // 2, int(h * S * 0.36), label, 15 if len(label) < 9 else 13)
    return glow(p, 3, 0.6)


def chrome(kind, labels):
    """A full-screen chrome layer (384x240 GUI px, art window transparent)."""
    W, H = 384 * S, 240 * S
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    # darken top (title strip) and bottom (inventory) for readability
    shade = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    sp = shade.load()
    for y in range(H):
        gy = y / S
        a = 0
        if gy < 30: a = int(200 * (1 - gy / 30) ** 1.4)
        if gy > 110: a = max(a, int(230 * min(1, (gy - 110) / 60)))
        if kind != "banner": a = max(a, 60)
        for x in range(W):
            gx = x / S
            edge = min(gx, 384 - gx)
            ea = int(150 * max(0, 1 - edge / 70) ** 1.6)
            sp[x, y] = (5, 4, 12, min(255, max(a, ea)))
    img = Image.alpha_composite(img, shade)
    gold_frame(img, (1, 1, 383, 239))
    # inventory backdrop: chest x 3..173 -> +104
    img.alpha_composite(inventory_panel(), (107 * S, 136 * S))
    for (x, y, w, h, text, hot) in labels:
        b = button(w, h, text, hot)
        img.alpha_composite(b, ((x + 104) * S - (b.width - w * S) // 2, (y + 9) * S - (b.height - h * S) // 2))
    return img


# Buttons sit on 3x2 slot blocks: x1 cols 1-3 (x 25..79), x10 cols 5-7 (x 97..151), rows 4-5 (y 89..125)
BTN_L = (25, 89, 55, 37)
BTN_R = (97, 89, 55, 37)
save(chrome("banner", [BTN_L + ("Wish ×1", False), BTN_R + ("Wish ×10", True)]), "chrome_banner")
save(chrome("reveal", []), "chrome_reveal")
save(chrome("summary", [BTN_L + ("Back", False), BTN_R + ("Again ×1", True)]), "chrome_summary_1")
save(chrome("summary", [BTN_L + ("Back", False), BTN_R + ("Again ×10", True)]), "chrome_summary_10")

# Small "skip" plate (slot 53: x 151..169, y 107..125)
sk = panel(18, 18, radius=3)
text_center(sk, sk.width // 2, sk.height // 2, "»", 22)
save(sk, "skip")

# ---------------------------------------------------------------- gem + digits
save(gem_icon(9 * S), "gem")
for ch, name in [(c, c) for c in "0123456789"] + [(",", "comma")]:
    f = font(9 * S)
    tmp = Image.new("RGBA", (12 * S, 10 * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(tmp)
    l, t, r, b = d.textbbox((0, 0), ch, font=f)
    w = r - l + 1
    img = Image.new("RGBA", (w, 9 * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    y = 9 * S - b - 1
    d.text((-l + 1, y + 1), ch, font=f, fill=(0, 0, 0, 210))
    d.text((-l, y), ch, font=f, fill=(255, 240, 210, 255))
    save(img, "digit_" + name)

# ---------------------------------------------------------------- rarity pieces
for stars, color in RARITY.items():
    n = NAMES[stars]
    # card 56x76
    W, H = 56 * S, 76 * S
    card = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, W - 1, H - 1], 6 * S, fill=255)
    body = vgradient(W, H, (14, 12, 30, 245), lerp((14, 12, 30), color, 0.45) + (245,))
    # radial light behind the item
    light = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(light).ellipse([W * .1, H * .08, W * .9, H * .7], fill=color + (150,))
    light = light.filter(ImageFilter.GaussianBlur(10 * S))
    body = Image.alpha_composite(body, light)
    body.putalpha(ImageChops.multiply(body.getchannel("A"), mask))
    d = ImageDraw.Draw(body)
    d.rounded_rectangle([0, 0, W - 1, H - 1], 6 * S, outline=color + (255,), width=S)
    d.rounded_rectangle([3 * S, 3 * S, W - 1 - 3 * S, H - 1 - 3 * S], 4 * S, outline=color + (110,), width=1)
    if stars == 5:
        for cx, cy in ((W // 2, 0), (W // 2, H - 1)):
            diamond(d, cx, cy, 4 * S, GOLD + (255,), GOLD_L + (255,))
        for cx, cy in ((0, H // 2), (W - 1, H // 2)):
            diamond(d, cx, cy, 3 * S, GOLD + (255,), GOLD_L + (255,))
    card = glow(body, 4 * S, 0.9)
    pad = Image.new("RGBA", (W + 8 * S, H + 8 * S), (0, 0, 0, 0))
    pad.alpha_composite(card, (4 * S, 4 * S))
    save(pad, f"card_{n}")  # 64x84 GUI incl. glow

    # stars 1..5 in a row: each 8px, 9px apart
    for count in range(1, 6):
        w = (9 * count - 1) * S
        img = Image.new("RGBA", (w + 4 * S, 12 * S), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        for i in range(count):
            cx, cy = 2 * S + i * 9 * S + 4 * S, 6 * S
            d.polygon(star_shape(cx, cy, 4.3 * S, 1.9 * S), fill=lerp(color, (255, 255, 255), .35) + (255,),
                      outline=lerp(color, (60, 30, 0), .5) + (255,))
        save(glow(img, 2 * S, 0.8), f"stars_{count}_{n}")

    # slot glow frame 22x22
    W = 22 * S
    img = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([2 * S, 2 * S, W - 2 * S - 1, W - 2 * S - 1], 3 * S, fill=lerp((10, 10, 24), color, .35) + (220,), outline=color + (255,), width=S)
    save(glow(img, 1.5 * S, 1.3), f"slot_{n}")

    # burst behind the card, 4 rotating frames, 140x140
    for f in range(4):
        W = 140 * S
        img = Image.new("RGBA", (W, W), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        c = W / 2
        rays = 16 if stars == 5 else 12
        for i in range(rays):
            a = math.radians(i * 360 / rays + f * (360 / rays / 4))
            w = math.radians(5 if i % 2 == 0 else 3)
            r = W * (0.49 if i % 2 == 0 else 0.38)
            d.polygon([(c, c), (c + r * math.cos(a - w), c + r * math.sin(a - w)), (c + r * math.cos(a + w), c + r * math.sin(a + w))],
                      fill=lerp(color, (255, 255, 255), .3) + (110 if stars > 3 else 70,))
        img = img.filter(ImageFilter.GaussianBlur(2 * S))
        core = Image.new("RGBA", (W, W), (0, 0, 0, 0))
        ImageDraw.Draw(core).ellipse([c - 40 * S, c - 40 * S, c + 40 * S, c + 40 * S], fill=color + (120,))
        img = Image.alpha_composite(img, core.filter(ImageFilter.GaussianBlur(14 * S)))
        save(img.resize((140, 140), Image.LANCZOS), f"burst_{n}_{f}")   # soft glow: 1x is plenty

# ---------------------------------------------------------------- full-screen layers (title)
# Overlay: 16:9, 456x256 texture, shown 256 tall at title scale (4x) = covers the screen.
W, H = 456, 256
dark = Image.new("RGBA", (W, H))
px = dark.load()
for y in range(H):
    for x in range(W):
        dx, dy = (x - W / 2) / (W / 2), (y - H / 2) / (H / 2)
        r = min(1, math.sqrt(dx * dx * 0.6 + dy * dy * 0.6))
        px[x, y] = (6, 5, 16, int(170 + 80 * r))
save(dark, "overlay_dark")
flash = Image.new("RGBA", (W, H), (255, 250, 235, 245))
save(flash, "overlay_flash")

# Meteor: 10 frames, 640x400 texture (shown 200 tall at subtitle scale 2 = 400 GUI px).
random.seed(7)
W, H = 640, 400

def flare(img, x, y, r, color, a=255):
    """A bright star with a cross-shaped lens flare."""
    lay = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(lay)
    d.ellipse([x - r * 3, y - r * 3, x + r * 3, y + r * 3], fill=color + (int(a * .55),))
    lay = lay.filter(ImageFilter.GaussianBlur(r * 1.6))
    d = ImageDraw.Draw(lay)
    for (dx, dy, L) in ((1, 0, r * 7), (0, 1, r * 5)):
        for k in range(int(L)):
            t = 1 - k / L
            c = (255, 250, 235, int(a * t * t))
            for sgn in (-1, 1):
                d.point((x + sgn * k * dx, y + sgn * k * dy), fill=c)
    d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 255, 248, a))
    return Image.alpha_composite(img, lay)

sparks = [(random.random(), random.uniform(-1, 1), random.uniform(.6, 1.8)) for _ in range(70)]
for stars, color in RARITY.items():
    n = NAMES[stars]
    big = stars == 5
    for f in range(10):
        img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        sx, sy, ex, ey = W * 1.02, H * 0.0, W * 0.5, H * 0.56
        if f <= 6:
            t = (f / 6) ** 0.85
            hx, hy = sx + (ex - sx) * t, sy + (ey - sy) * t
            trail = Image.new("RGBA", (W, H), (0, 0, 0, 0))
            d = ImageDraw.Draw(trail)
            L = 0.75 if big else 0.6
            for i in range(90):
                k = i / 90
                tx, ty = hx + (sx - ex) * L * k * min(1, t * 2.2), hy + (sy - ey) * L * k * min(1, t * 2.2)
                r = (13 if big else 9) * (1 - k) ** 0.8 + 1
                d.ellipse([tx - r, ty - r, tx + r, ty + r], fill=lerp(color, (255, 255, 255), .45 * (1 - k)) + (int(235 * (1 - k) ** 1.3),))
            trail = glow(trail.filter(ImageFilter.GaussianBlur(1.2)), 10, 1.4)
            img = Image.alpha_composite(img, trail)
            d = ImageDraw.Draw(img)
            for (p, off, sz) in sparks[: 60 if big else 30]:
                tx = hx + (sx - ex) * 0.6 * p * min(1, t * 2.2) + off * 14
                ty = hy + (sy - ey) * 0.6 * p * min(1, t * 2.2) - off * 8
                d.ellipse([tx - sz, ty - sz, tx + sz, ty + sz], fill=lerp(color, (255, 255, 255), .6) + (int(200 * (1 - p)),))
            img = flare(img, hx, hy, 9 if big else 6, color)
        else:
            k = (f - 6) / 3
            fade = 1 - k * 0.75
            R = (55 + 45 * k) * (1.15 if big else 0.85)
            lay = Image.new("RGBA", (W, H), (0, 0, 0, 0))
            d = ImageDraw.Draw(lay)
            rays = 18 if big else 12
            for i in range(rays):
                a = math.radians(i * 360 / rays + 8)
                Lr = R * (1.5 if i % 2 == 0 else 0.95)
                w = math.radians(2.2)
                d.polygon([(ex, ey), (ex + Lr * math.cos(a - w), ey + Lr * math.sin(a - w)), (ex + Lr * math.cos(a + w), ey + Lr * math.sin(a + w))],
                          fill=lerp(color, (255, 255, 255), .5) + (int(220 * fade),))
            d.ellipse([ex - R * .9, ey - R * .9, ex + R * .9, ey + R * .9], outline=color + (int(200 * fade),), width=4)
            lay = glow(lay.filter(ImageFilter.GaussianBlur(2)), 12, 1.5)
            core = Image.new("RGBA", (W, H), (0, 0, 0, 0))
            ImageDraw.Draw(core).ellipse([ex - R * .55, ey - R * .55, ex + R * .55, ey + R * .55], fill=color + (int(200 * fade),))
            img = Image.alpha_composite(core.filter(ImageFilter.GaussianBlur(R * .25)), lay)
            img = flare(img, ex, ey, (14 if big else 10) * (1.2 - k * .5), color, int(255 * fade))
        save(img.resize((384, 240), Image.LANCZOS), f"meteor_{n}_{f}")   # soft glow: stored smaller

# Invisible item texture
Image.new("RGBA", (16, 16), (0, 0, 0, 0)).save(os.path.join(OUT, "invisible.png"))
print("done:", len(os.listdir(OUT)), "files")
