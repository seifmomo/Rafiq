"""Generates launcher icons and Play Store graphics from docs/rafiq-logo.jpeg.

Usage (from the repo root):
    python scripts/generate_brand_assets.py

Outputs:
    app/src/main/res/mipmap-*/ic_launcher.png            legacy square icons
    app/src/main/res/drawable-*/ic_launcher_foreground_logo.png  adaptive foreground
    docs/store/graphics/play-icon-512.png
    docs/store/graphics/feature-graphic-1024x500.png
"""

from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
LOGO = ROOT / "docs" / "rafiq-logo.jpeg"
RES = ROOT / "app" / "src" / "main" / "res"
STORE = ROOT / "docs" / "store" / "graphics"

# Background sampled from the logo so pasted crops blend without a visible seam.
BG = (2, 5, 24)
CYAN = (3, 220, 225)
WHITE = (255, 255, 255)
MUTED = (159, 179, 209)

# Symbol-only region of the 1254x1254 brand image (excludes the wordmark).
SYMBOL_BOX = (352, 222, 890, 712)  # left, top, right, bottom

DENSITIES = {
    "mdpi": 1.0,
    "hdpi": 1.5,
    "xhdpi": 2.0,
    "xxhdpi": 3.0,
    "xxxhdpi": 4.0,
}
LEGACY_DP = 48
ADAPTIVE_DP = 108

FONT_BOLD = r"C:\Windows\Fonts\segoeuib.ttf"
FONT_SEMIBOLD = r"C:\Windows\Fonts\seguisb.ttf"
FONT_REGULAR = r"C:\Windows\Fonts\segoeui.ttf"


def load_symbol() -> Image.Image:
    logo = Image.open(LOGO).convert("RGB")
    return logo.crop(SYMBOL_BOX)


def paste_symbol(canvas: Image.Image, symbol: Image.Image, max_w: int, cx: int, cy: int) -> None:
    scale = max_w / symbol.width
    w, h = round(symbol.width * scale), round(symbol.height * scale)
    resized = symbol.resize((w, h), Image.LANCZOS)
    canvas.paste(resized, (cx - w // 2, cy - h // 2))


def rounded_mask(size: int, radius: int) -> Image.Image:
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size - 1, size - 1), radius=radius, fill=255)
    return mask


def make_legacy_icon(symbol: Image.Image, size: int) -> Image.Image:
    icon = Image.new("RGB", (size, size), BG)
    paste_symbol(icon, symbol, round(size * 0.70), size // 2, round(size * 0.48))
    icon = icon.convert("RGBA")
    icon.putalpha(rounded_mask(size, round(size * 0.2)))
    return icon


def make_adaptive_foreground(symbol: Image.Image, size: int) -> Image.Image:
    # The 66dp safe zone of the 108dp adaptive canvas is ~61%: keep the symbol
    # comfortably inside it so circular/squircle masks never clip it.
    canvas = Image.new("RGB", (size, size), BG)
    paste_symbol(canvas, symbol, round(size * 0.58), size // 2, round(size * 0.49))
    return canvas


def make_play_icon(symbol: Image.Image) -> Image.Image:
    icon = Image.new("RGB", (512, 512), BG)
    paste_symbol(icon, symbol, round(512 * 0.56), 256, 246)
    return icon


def gradient_background(w: int, h: int) -> Image.Image:
    bg = Image.new("RGB", (w, h), BG)
    px = bg.load()
    for y in range(h):
        t = y / (h - 1)
        r = round(3 + 4 * t)
        g = round(7 + 12 * t)
        b = round(22 + 24 * t)
        for x in range(w):
            px[x, y] = (r, g, b)
    glow = Image.new("RGB", (w, h), (0, 0, 0))
    gp = glow.load()
    cx, cy, radius = 215, 250, 330
    for y in range(h):
        for x in range(w):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d < radius:
                f = (1 - d / radius) ** 2
                gp[x, y] = (round(6 * f), round(48 * f), round(72 * f))
    glow = glow.filter(ImageFilter.GaussianBlur(40))
    out = Image.new("RGB", (w, h))
    op, b1, b2 = out.load(), bg.load(), glow.load()
    for y in range(h):
        for x in range(w):
            op[x, y] = (
                min(255, b1[x, y][0] + b2[x, y][0]),
                min(255, b1[x, y][1] + b2[x, y][1]),
                min(255, b1[x, y][2] + b2[x, y][2]),
            )
    return out


def fit_font(path: str, text: str, max_width: int, start_size: int) -> ImageFont.FreeTypeFont:
    size = start_size
    while size > 10:
        font = ImageFont.truetype(path, size)
        if font.getlength(text) <= max_width:
            return font
        size -= 1
    return ImageFont.truetype(path, 10)


def draw_tracked(draw: ImageDraw.ImageDraw, xy, text: str, font, fill, tracking: float) -> None:
    x, y = xy
    for ch in text:
        draw.text((x, y), ch, font=font, fill=fill)
        x += font.getlength(ch) + tracking


def cut_out_symbol(symbol: Image.Image) -> Image.Image:
    """Converts the navy-backed crop into RGBA so it blends onto any background."""
    rgba = symbol.convert("RGBA")
    px = rgba.load()
    for y in range(rgba.height):
        for x in range(rgba.width):
            r, g, b, _ = px[x, y]
            diff = max(abs(r - BG[0]), abs(g - BG[1]), abs(b - BG[2]))
            alpha = max(0.0, min(1.0, (diff - 10) / 40.0))
            if alpha <= 0:
                px[x, y] = (0, 0, 0, 0)
            elif alpha >= 1:
                px[x, y] = (r, g, b, 255)
            else:
                # Remove the navy background contribution from edge pixels.
                rr = round(min(255, max(0, (r - (1 - alpha) * BG[0]) / alpha)))
                gg = round(min(255, max(0, (g - (1 - alpha) * BG[1]) / alpha)))
                bb = round(min(255, max(0, (b - (1 - alpha) * BG[2]) / alpha)))
                px[x, y] = (rr, gg, bb, round(alpha * 255))
    return rgba


def make_feature_graphic(symbol: Image.Image) -> Image.Image:
    w, h = 1024, 500
    img = gradient_background(w, h)
    cutout = cut_out_symbol(symbol)
    target_w = 340
    target_h = round(cutout.height * target_w / cutout.width)
    resized = cutout.resize((target_w, target_h), Image.LANCZOS)
    img.paste(resized, (215 - target_w // 2, 250 - target_h // 2), resized)
    draw = ImageDraw.Draw(img)

    left = 452
    right_margin = 36
    max_text_w = w - left - right_margin

    title_font = ImageFont.truetype(FONT_BOLD, 120)
    draw_tracked(draw, (left, 105), "RAFIQ", title_font, WHITE, tracking=10)

    draw.rounded_rectangle((left, 252, left + 190, 258), radius=3, fill=CYAN)

    tagline = "Your companion, every step."
    tag_font = fit_font(FONT_SEMIBOLD, tagline, max_text_w, 34)
    draw.text((left, 280), tagline, font=tag_font, fill=(232, 241, 255))

    sub = "Accessibility assistant & human support marketplace"
    sub_font = fit_font(FONT_REGULAR, sub, max_text_w, 23)
    draw.text((left, 334), sub, font=sub_font, fill=MUTED)

    pill = "AI Assistant  ·  Book Assistants  ·  SOS & Fall Detection"
    pill_font = fit_font(FONT_SEMIBOLD, pill, max_text_w, 21)
    draw.text((left, 384), pill, font=pill_font, fill=CYAN)

    return img


def main() -> None:
    if not LOGO.exists():
        raise SystemExit(f"Logo not found: {LOGO}")
    symbol = load_symbol()

    for density, factor in DENSITIES.items():
        legacy_px = round(LEGACY_DP * factor)
        folder = RES / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)
        make_legacy_icon(symbol, legacy_px).save(folder / "ic_launcher.png", optimize=True)

        # Adaptive icon foreground: 108dp canvas, 432px at xxxhdpi.
        adaptive_px = round(ADAPTIVE_DP * factor)
        drawable = RES / f"drawable-{density}"
        drawable.mkdir(parents=True, exist_ok=True)
        make_adaptive_foreground(symbol, adaptive_px).save(
            drawable / "ic_launcher_foreground_logo.png", optimize=True
        )

    STORE.mkdir(parents=True, exist_ok=True)
    make_play_icon(symbol).save(STORE / "play-icon-512.png", optimize=True)
    make_feature_graphic(symbol).save(STORE / "feature-graphic-1024x500.png", optimize=True)

    print("Generated launcher icons and store graphics.")


if __name__ == "__main__":
    main()
