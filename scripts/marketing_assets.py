#!/usr/bin/env python3
"""Play Store marketing assets from the wiki screenshots, one set per locale.

Run through `./scripts/screenshot-gallery.sh --marketing-only` (or `make screenshot-playstore`).
Captions and fonts live in scripts/marketing-captions.json. English writes to
docs/wiki/screenshots/marketing/ because the wiki og:image tags point there; every other
locale writes to marketing/<locale>/.

Per locale:
  feature_graphic.png  1024x500, opaque. Text left over a fade, map and joystick right, so the
                       centre stays free for the play button Play draws when a preview video exists.
  gallery/N_<key>.png  1080x1920 (exact 9:16, past the 1080x1080 promotion floor). Order in
                       the JSON is the upload order: the first frames carry the core value
                       because most visitors never scroll past screenshot 3.
"""

import json
import os
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC_DIR = os.path.join(ROOT, "docs/wiki/screenshots")
OUT_DIR = os.path.join(SRC_DIR, "marketing")
CAPTIONS = os.path.join(ROOT, "scripts/marketing-captions.json")
ICON = os.path.join(ROOT, "app/src/main/res/drawable-xxxhdpi/ic_launcher_foreground.png")

ACCENT = (152, 67, 19)  # LjLightAccent
ACCENT_DARK_BG = (255, 160, 98)  # readable accent on the dark feature graphic
TEXT_COLOR = (35, 30, 27)  # LjLightText
DARK_BG = (21, 21, 28)  # ic_launcher_background
MASK_SS = 4  # supersample for rounded masks only

def load_config():
    with open(CAPTIONS, encoding="utf-8") as f:
        config = json.load(f)
    keys = [shot["key"] for shot in config["shots"]]
    for locale, text in config["locales"].items():
        missing = set(keys) - set(text["captions"])
        assert not missing, f"{locale}: no caption for {sorted(missing)}"
        for value in [*text["captions"].values(), text["feature_headline"]]:
            assert value.count("*") % 2 == 0, f"{locale}: unbalanced * in {value!r}"
    return config


def parse_caption(text):
    """'Walk *anywhere*\\nnow' -> [[('Walk ', False), ('anywhere', True)], [('now', False)]]."""
    lines = []
    for raw in text.split("\n"):
        parts = raw.split("*")
        lines.append([(part, i % 2 == 1) for i, part in enumerate(parts) if part])
    return lines


def font(spec, size):
    path, index = spec
    return ImageFont.truetype(path, size, index=index)


def rounded_mask(size, radius):
    big = (size[0] * MASK_SS, size[1] * MASK_SS)
    mask = Image.new("L", big, 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, big[0], big[1]], radius=radius * MASK_SS, fill=255)
    return mask.resize(size, Image.LANCZOS)


def line_width(draw, segments, f):
    return sum(draw.textlength(text, font=f) for text, _ in segments)


def fit_font(draw, spec, lines, max_width, max_height, start_size, min_size):
    for size in range(start_size, min_size, -1):
        f = font(spec, size)
        if max(line_width(draw, line, f) for line in lines) <= max_width and int(size * 1.25) * len(lines) <= max_height:
            return f, size
    return font(spec, min_size), min_size


def draw_lines(draw, lines, f, line_height, top_y, area_x, area_w, color, accent, align="center"):
    y = top_y
    for line in lines:
        width = line_width(draw, line, f)
        x = area_x + ((area_w - width) // 2 if align == "center" else 0)
        for text, is_accent in line:
            draw.text((x, y), text, font=f, fill=accent if is_accent else color)
            x += draw.textlength(text, font=f)
        y += line_height


def shadowed_paste(canvas, img, pos, radius, blur, alpha, dy):
    w, h = img.size
    shadow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle([pos[0], pos[1] + dy, pos[0] + w, pos[1] + h + dy], radius=radius, fill=(0, 0, 0, alpha))
    shadow = shadow.filter(ImageFilter.GaussianBlur(blur))
    canvas.paste(shadow, (0, 0), shadow)
    canvas.paste(img, pos, rounded_mask((w, h), radius))


def app_icon(size):
    icon = Image.new("RGB", (size, size), DARK_BG)
    fg = Image.open(ICON).convert("RGBA").resize((size, size), Image.LANCZOS)
    icon.paste(fg, (0, 0), fg)
    return icon


def feature_graphic(text, hero):
    W, H, M = 1024, 500, 48
    MAP_LEFT, MAP_RIGHT = 300, W - 36  # the stick sits at the screen edge, so the map stops short of the banner edge
    canvas = Image.new("RGB", (W, H), DARK_BG)

    # Map at 1:1 from the full-resolution capture: an upscale left it soft. The crop ends at the
    # screen's right edge and stops just above the map buttons, which start below y=1560 on the
    # 1080x2400 capture; the joystick opens at about y=1335 there.
    map_w = MAP_RIGHT - MAP_LEFT
    bottom = 1560
    canvas.paste(hero.crop((hero.width - map_w, bottom - H, hero.width, bottom)), (MAP_LEFT, 0))

    # Fade the map into the background: wide on the left behind the text, narrow on the right.
    fade = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(fade)
    for x in range(W):
        if x < MAP_LEFT + 260:
            a = 255 if x < MAP_LEFT else round(255 * (1 - (x - MAP_LEFT) / 260))
        else:
            a = 0 if x < MAP_RIGHT - 24 else min(255, round(255 * (x - MAP_RIGHT + 24) / 24))
        d.line([(x, 0), (x, H)], fill=a)
    canvas.paste(Image.new("RGB", (W, H), DARK_BG), (0, 0), fade)

    # Left: icon + name, headline, tagline. Ends well before the centre.
    draw = ImageDraw.Draw(canvas)
    spec = text["font"]
    text_w = 400
    canvas.paste(app_icon(64), (M, M + 8), rounded_mask((64, 64), 16))
    draw.text((M + 80, M + 22), "locationjoystick", font=font(spec, 30), fill=(235, 230, 225))
    lines = parse_caption(text["feature_headline"])
    f, size = fit_font(draw, spec, lines, text_w, 200, 60, 28)
    draw_lines(draw, lines, f, int(size * 1.22), 175, M, text_w, (255, 255, 255), ACCENT_DARK_BG, align="left")
    tf, _ = fit_font(draw, spec, [[(text["feature_tagline"], False)]], text_w, 40, 28, 16)
    draw.text((M, H - M - 40), text["feature_tagline"], font=tf, fill=(200, 195, 190))
    return canvas


GALLERY_W, GALLERY_H = 1080, 1920
GALLERY_CORNER = 48
GALLERY_BAND_H = 400  # caption band; leaves 1520 px for the screenshot


def caption_band(canvas, spec, caption):
    draw = ImageDraw.Draw(canvas)
    lines = parse_caption(caption)
    margin = round(GALLERY_W * 0.08)
    f, size = fit_font(draw, spec, lines, GALLERY_W - 2 * margin, GALLERY_BAND_H - 60, round(GALLERY_W * 0.1), round(GALLERY_W * 0.045))
    lh = int(size * 1.25)
    draw_lines(draw, lines, f, lh, (GALLERY_BAND_H - lh * len(lines)) // 2, margin, GALLERY_W - 2 * margin, TEXT_COLOR, ACCENT)


def gallery_shot(spec, caption, photo):
    canvas = Image.new("RGB", (GALLERY_W, GALLERY_H), (255, 255, 255))
    caption_band(canvas, spec, caption)
    avail_h = GALLERY_H - GALLERY_BAND_H
    scale = min(GALLERY_W / photo.width, avail_h / photo.height)
    photo = photo.resize((round(photo.width * scale), round(photo.height * scale)), Image.LANCZOS)
    pos = ((GALLERY_W - photo.width) // 2, GALLERY_BAND_H + (avail_h - photo.height) // 2)
    shadowed_paste(canvas, photo, pos, GALLERY_CORNER, 8, 40, 6)
    return canvas


def proof_shot(spec, caption, rows):
    """A text frame for the claims no screenshot can show."""
    canvas = Image.new("RGB", (GALLERY_W, GALLERY_H), (255, 255, 255))
    caption_band(canvas, spec, caption)
    panel_w, panel_h = 860, 1300
    panel = Image.new("RGB", (panel_w, panel_h), DARK_BG)
    draw = ImageDraw.Draw(panel)
    icon = app_icon(260)
    panel.paste(icon, ((panel_w - 260) // 2, 110), rounded_mask((260, 260), 60))
    name_f = font(spec, 56)
    name = "locationjoystick"
    draw.text(((panel_w - draw.textlength(name, font=name_f)) // 2, 410), name, font=name_f, fill=(255, 255, 255))
    row_f, _ = fit_font(draw, spec, [[(r, False)] for r in rows], panel_w - 280, 10_000, 60, 30)
    y = 600
    for row in rows:
        cx, cy, r = 170, y + 34, 30
        draw.ellipse([cx - r, cy - r, cx + r, cy + r], fill=ACCENT_DARK_BG)
        draw.line([(cx - 14, cy + 1), (cx - 3, cy + 12), (cx + 15, cy - 11)], fill=DARK_BG, width=7, joint="curve")
        draw.text((cx + 60, y), row, font=row_f, fill=(240, 236, 232))
        y += 150
    shadowed_paste(canvas, panel, ((GALLERY_W - panel_w) // 2, GALLERY_BAND_H + 60), GALLERY_CORNER, 8, 40, 6)
    return canvas


def locale_dir(locale):
    return OUT_DIR if locale == "en" else os.path.join(OUT_DIR, locale)


def source(locale, fname):
    """The locale's own capture (docs/wiki/screenshots/<locale>/), else the English one."""
    path = os.path.join(SRC_DIR, locale, fname)
    if locale == "en" or not os.path.exists(path):
        if locale != "en":
            print(f"  warning: no {locale}/{fname}, using the English screen", file=sys.stderr)
        path = os.path.join(SRC_DIR, fname)
    return Image.open(path).convert("RGB")


def main():
    config = load_config()
    for locale, text in config["locales"].items():
        photos = {shot["key"]: source(locale, shot["src"]) for shot in config["shots"] if "src" in shot}
        out = locale_dir(locale)
        gallery = os.path.join(out, "gallery")
        os.makedirs(gallery, exist_ok=True)
        for stale in os.listdir(gallery):  # a dropped or renamed slot must not linger in the upload set
            if stale.endswith(".png"):
                os.remove(os.path.join(gallery, stale))
        feature_graphic(text, photos["joystick"]).save(os.path.join(out, "feature_graphic.png"), "PNG", optimize=True)
        for n, shot in enumerate(config["shots"], 1):
            key = shot["key"]
            caption = text["captions"][key]
            img = proof_shot(text["font"], caption, text["proof_rows"]) if key == "proof" else gallery_shot(text["font"], caption, photos[key])
            img.save(os.path.join(gallery, f"{n}_{key}.png"), "PNG", optimize=True)
        print(f"  {locale}: {os.path.relpath(out, ROOT)}/feature_graphic.png + {len(config['shots'])} gallery images")


if __name__ == "__main__":
    sys.exit(main())
