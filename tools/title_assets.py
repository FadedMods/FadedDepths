from PIL import Image, ImageDraw, ImageFont, ImageFilter
from pathlib import Path

src_dir = Path(
    r"C:\Users\Luis\.grok\sessions\e%3A%5CMod%20Projects%5CFaded%20Depths"
    r"\01a05a28-3342-72c3-8622-5dfa74c90448\images"
)
out_dir = Path(r"E:\Mod Projects\Faded Depths")
impact = r"C:\Windows\Fonts\impact.ttf"
arialbd = r"C:\Windows\Fonts\arialbd.ttf"


def glow_text(base, text, font, fill, glow, cx, cy, glow_radius=18):
    overlay = Image.new("RGBA", base.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)
    bbox = d.textbbox((0, 0), text, font=font)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    x = int(cx - tw / 2 - bbox[0])
    y = int(cy - th / 2 - bbox[1])
    glow_layer = Image.new("RGBA", base.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow_layer)
    gd.text((x, y), text, font=font, fill=glow)
    glow_layer = glow_layer.filter(ImageFilter.GaussianBlur(glow_radius))
    overlay = Image.alpha_composite(overlay, glow_layer)
    d = ImageDraw.Draw(overlay)
    for dx, dy in ((-3, 0), (3, 0), (0, -3), (0, 3), (-2, -2), (2, 2), (-2, 2), (2, -2)):
        d.text((x + dx, y + dy), text, font=font, fill=(8, 4, 16, 255))
    d.text((x, y), text, font=font, fill=fill)
    return Image.alpha_composite(base, overlay), tw, th


def add_titles(img, title, subtitle, title_frac=0.11, y_frac=0.88):
    img = img.convert("RGBA")
    w, h = img.size
    vig = Image.new("RGBA", img.size, (0, 0, 0, 0))
    vd = ImageDraw.Draw(vig)
    band = int(h * 0.38)
    for i in range(band):
        a = int(220 * (i / band))
        y = h - 1 - i
        vd.line([(0, y), (w, y)], fill=(0, 0, 0, min(230, a)))
    img = Image.alpha_composite(img, vig)

    size = max(28, int(h * title_frac))
    font = ImageFont.truetype(impact, size)
    img, tw, th = glow_text(
        img,
        title,
        font,
        fill=(245, 244, 250, 255),
        glow=(150, 70, 220, 210),
        cx=w / 2,
        cy=h * y_frac,
        glow_radius=max(12, size // 8),
    )
    if subtitle:
        sub_size = max(16, int(size * 0.28))
        sub_font = ImageFont.truetype(arialbd, sub_size)
        img, _, _ = glow_text(
            img,
            subtitle,
            sub_font,
            fill=(196, 160, 230, 255),
            glow=(90, 40, 140, 160),
            cx=w / 2,
            cy=h * y_frac + th * 0.72,
            glow_radius=6,
        )
    return img.convert("RGB")


poster = add_titles(
    Image.open(src_dir / "4.jpg"),
    "FADED DEPTHS",
    "UNDERGROUND  ·  BUILD 42.20.4",
    0.105,
    0.89,
)
preview = add_titles(
    Image.open(src_dir / "7.jpg"),
    "FADED DEPTHS",
    "LOUISVILLE STATION  ·  THE DUNGEON BELOW",
    0.09,
    0.90,
)
icon = Image.open(src_dir / "6.jpg").convert("RGB")

paths = {
    out_dir / "poster.png": poster,
    out_dir / "42" / "poster.png": poster,
    out_dir / "preview.png": preview,
    out_dir / "42" / "preview.png": preview,
    out_dir / "icon.png": icon,
    out_dir / "42" / "icon.png": icon,
    out_dir / "42" / "media" / "ui" / "FadedDepths" / "Loading.png": preview,
}
for path, image in paths.items():
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path, "PNG", optimize=True)
    print(path, image.size)

play = Path(r"C:\Users\Luis\Zomboid\mods\FadedDepths")
if play.exists():
    for name in ("poster.png", "preview.png", "icon.png"):
        (play / name).write_bytes((out_dir / name).read_bytes())
        dest42 = play / "42" / name
        dest42.parent.mkdir(parents=True, exist_ok=True)
        dest42.write_bytes((out_dir / "42" / name).read_bytes())
    load = play / "42" / "media" / "ui" / "FadedDepths" / "Loading.png"
    load.parent.mkdir(parents=True, exist_ok=True)
    load.write_bytes(
        (out_dir / "42" / "media" / "ui" / "FadedDepths" / "Loading.png").read_bytes()
    )
    print("synced local playable copy")
print("done")
