# -*- coding: utf-8 -*-
"""Generate the brick furnace GUI textures and a design mock.

Committed artifacts:
  assets/forgecraft/textures/gui/brick_furnace.png           left furnace panel 176x150
  assets/forgecraft/textures/gui/brick_furnace_backpack.png  right backpack panel 176x150
The mock under build/mock/ embeds sample text and the vanilla coal icon; it is not shipped.
"""

import io
import os
import zipfile

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GUI_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "forgecraft", "textures", "gui")
LEFT_TEXTURE = os.path.join(GUI_DIR, "brick_furnace.png")
RIGHT_TEXTURE = os.path.join(GUI_DIR, "brick_furnace_backpack.png")
MOCK = os.path.join(ROOT, "build", "mock", "brick_furnace_gui_mock.png")

INK = (16, 13, 10, 255)
PANEL = (37, 31, 25, 255)
PANEL_DARK = (29, 24, 19, 255)
PANEL_LIGHT = (49, 41, 33, 255)
BRASS_DARK = (86, 63, 30, 255)
BRASS = (146, 109, 51, 255)
BRASS_LIGHT = (198, 158, 82, 255)
PARCHMENT = (232, 217, 184, 255)
MUTED = (154, 138, 112, 255)
RECESS = (12, 10, 8, 255)
GAUGE_BG = (8, 6, 5, 255)


def rect(d, x0, y0, x1, y1, color):
    d.rectangle([x0, y0, x1 - 1, y1 - 1], fill=color)


def slot_frame(d, sx, sy):
    """18x18 slot whose 16x16 inner recess starts at (sx, sy)."""
    rect(d, sx - 1, sy - 1, sx + 17, sy + 17, INK)
    rect(d, sx, sy, sx + 16, sy + 16, RECESS)
    d.line([(sx, sy), (sx + 15, sy)], fill=(30, 24, 19, 255))
    d.line([(sx, sy), (sx, sy + 15)], fill=(30, 24, 19, 255))
    d.line([(sx, sy + 15), (sx + 15, sy + 15)], fill=(52, 44, 36, 255))
    d.line([(sx + 15, sy), (sx + 15, sy + 15)], fill=(52, 44, 36, 255))


def gauge_color(t):
    if t < 100:
        return (58, 26, 18, 255)
    if t < 300:
        return (74, 32, 20, 255)
    if t < 500:
        return (94, 38, 22, 255)
    if t < 700:
        return (116, 36, 20, 255)
    if t < 800:
        return (156, 46, 24, 255)
    if t < 900:
        return (201, 69, 28, 255)
    if t < 1050:
        return (240, 138, 36, 255)
    if t < 1250:
        return (255, 194, 74, 255)
    if t < 1450:
        return (255, 240, 192, 255)
    return (255, 255, 255, 255)


def temperature_text_color(t):
    if t < 100:
        return (154, 164, 176, 255)
    if t < 500:
        return (176, 138, 112, 255)
    if t < 700:
        return (208, 90, 58, 255)
    if t < 800:
        return (224, 106, 58, 255)
    if t < 900:
        return (255, 138, 58, 255)
    if t < 1050:
        return (255, 178, 74, 255)
    if t < 1250:
        return (255, 215, 128, 255)
    if t < 1450:
        return (255, 240, 192, 255)
    return (255, 255, 255, 255)


def panel_base():
    img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    rect(d, 0, 0, 176, 150, INK)
    rect(d, 1, 1, 175, 149, BRASS_DARK)
    rect(d, 2, 2, 174, 148, PANEL)
    rect(d, 2, 2, 174, 21, PANEL_LIGHT)
    rect(d, 3, 3, 173, 20, PANEL_LIGHT)
    d.line([(2, 22), (173, 22)], fill=INK)
    d.line([(3, 21), (172, 21)], fill=BRASS_DARK)

    d.line([(2, 2), (173, 2)], fill=BRASS_LIGHT)
    d.line([(2, 2), (2, 147)], fill=BRASS)
    d.line([(3, 148), (173, 148)], fill=INK)
    d.line([(173, 3), (173, 148)], fill=INK)
    return img, d


def build_left_texture():
    img, d = panel_base()

    grain = [(4, 24, 4, 147), (40, 24, 40, 147), (170, 24, 170, 147)]
    for x0, y0, x1, y1 in grain:
        d.line([(x0, y0), (x1, y1)], fill=(44, 37, 29, 255))

    for (rx, ry) in ((5, 5), (168, 5), (5, 142), (168, 142)):
        rect(d, rx - 1, ry - 1, rx + 3, ry + 3, INK)
        rect(d, rx, ry, rx + 2, ry + 2, BRASS)
        d.point((rx, ry), fill=BRASS_LIGHT)

    # status badge
    rect(d, 103, 3, 169, 21, INK)
    rect(d, 104, 4, 168, 20, RECESS)
    d.line([(104, 4), (167, 4)], fill=BRASS)
    d.line([(104, 19), (167, 19)], fill=BRASS_DARK)
    d.line([(104, 5), (104, 18)], fill=BRASS_DARK)
    d.line([(167, 5), (167, 18)], fill=BRASS_DARK)

    # gauge frame: outer 24x90, inner 18x84
    rect(d, 10, 24, 36, 116, INK)
    rect(d, 11, 25, 35, 115, BRASS_DARK)
    rect(d, 12, 26, 34, 114, RECESS)
    rect(d, 13, 27, 33, 113, GAUGE_BG)
    d.line([(13, 27), (32, 27)], fill=(34, 27, 21, 255))
    d.line([(13, 27), (13, 112)], fill=(34, 27, 21, 255))

    # 1500 °C redline
    d.line([(14, 38), (31, 38)], fill=(104, 36, 24, 255))
    d.point((32, 38), fill=(164, 62, 36, 255))
    d.point((33, 38), fill=(164, 62, 36, 255))

    # fuel slot
    rect(d, 42, 74, 62, 94, INK)
    rect(d, 43, 75, 61, 93, BRASS_DARK)
    rect(d, 44, 76, 60, 92, RECESS)
    d.line([(44, 76), (59, 76)], fill=(30, 24, 19, 255))
    d.line([(44, 76), (44, 91)], fill=(30, 24, 19, 255))

    # fuel bar recess
    rect(d, 65, 95, 164, 104, INK)
    rect(d, 65, 96, 163, 103, BRASS_DARK)
    rect(d, 66, 97, 162, 102, RECESS)

    # status divider and darker lower strip
    d.line([(10, 117), (166, 117)], fill=BRASS_DARK)
    d.line([(10, 118), (166, 118)], fill=INK)
    rect(d, 3, 119, 173, 148, (33, 28, 22, 255))

    # flame stamp
    flame = [
        (0, -3, (120, 44, 22, 255)),
        (-1, -2, (190, 78, 30, 255)), (0, -2, (220, 112, 42, 255)), (1, -2, (160, 56, 24, 255)),
        (-2, -1, (210, 96, 34, 255)), (-1, -1, (255, 170, 62, 255)), (0, -1, (255, 204, 96, 255)),
        (1, -1, (224, 112, 40, 255)), (2, -1, (150, 50, 22, 255)),
        (-2, 0, (160, 56, 24, 255)), (-1, 0, (236, 138, 48, 255)), (0, 0, (255, 196, 82, 255)),
        (1, 0, (236, 138, 48, 255)), (2, 0, (160, 56, 24, 255)),
        (-1, 1, (120, 44, 22, 255)), (0, 1, (180, 72, 28, 255)), (1, 1, (120, 44, 22, 255)),
    ]
    for (fx, fy, color) in flame:
        d.point((158 + fx, 136 + fy), fill=color)

    os.makedirs(GUI_DIR, exist_ok=True)
    img.save(LEFT_TEXTURE)
    return img


def build_right_texture():
    img, d = panel_base()

    # backpack title strip and inventory label area are dynamic; only the slot grid is baked in
    for row in range(3):
        for column in range(9):
            slot_frame(d, 8 + column * 18, 38 + row * 18)
    for column in range(9):
        slot_frame(d, 8 + column * 18, 96)

    # lower hint strip
    d.line([(10, 118), (166, 118)], fill=BRASS_DARK)
    d.line([(10, 119), (166, 119)], fill=INK)
    rect(d, 3, 120, 173, 148, (33, 28, 22, 255))

    # little brass corner studs on this half
    for (rx, ry) in ((5, 5), (168, 5)):
        rect(d, rx - 1, ry - 1, rx + 3, ry + 3, INK)
        rect(d, rx, ry, rx + 2, ry + 2, BRASS)
        d.point((rx, ry), fill=BRASS_LIGHT)

    img.save(RIGHT_TEXTURE)
    return img


def font(size, bold=False):
    candidates = [
        r"C:\Windows\Fonts\msyhbd.ttc" if bold else r"C:\Windows\Fonts\msyh.ttc",
        r"C:\Windows\Fonts\msyh.ttf" if bold else r"C:\Windows\Fonts\msyh.ttf",
        r"C:\Windows\Fonts\simhei.ttf",
    ]
    for path in candidates:
        try:
            return ImageFont.truetype(path, size)
        except OSError:
            continue
    return ImageFont.load_default()


def vanilla_icon():
    jar = os.path.join(ROOT, "build", "moddev", "artifacts", "neoforge-21.1.265-client-extra-aka-minecraft-resources.jar")
    try:
        with zipfile.ZipFile(jar) as zf:
            data = zf.read("assets/minecraft/textures/item/coal.png")
        return Image.open(io.BytesIO(data)).convert("RGBA")
    except Exception:
        icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        dd = ImageDraw.Draw(icon)
        dd.polygon([(3, 11), (5, 4), (12, 3), (14, 9), (10, 13), (4, 13)], fill=(42, 40, 44, 255))
        dd.line([(6, 5), (11, 4)], fill=(80, 78, 86, 255))
        dd.line([(5, 12), (10, 13)], fill=(24, 22, 26, 255))
        return icon


def build_mock(left, right):
    temperature = 860
    target = 900
    burn = 960
    burn_total = 1600

    panel = Image.new("RGBA", (352, 150), (0, 0, 0, 0))
    panel.paste(left, (0, 0))
    panel.paste(right, (176, 0))
    d = ImageDraw.Draw(panel)

    gx, gy, gw, gh = 14, 28, 18, 84
    fill = round(temperature / 1700 * gh)
    for i in range(fill):
        row_t = round((i + 0.5) / gh * 1700)
        d.rectangle([gx, gy + gh - 1 - i, gx + gw - 1, gy + gh - i], fill=gauge_color(row_t))
    marker_y = gy + gh - fill
    d.line([(gx, marker_y), (gx + gw - 1, marker_y)], fill=(255, 242, 200, 255))
    d.rectangle([gx + gw, marker_y - 1, gx + gw + 1, marker_y + 1], fill=(248, 231, 192, 255))

    target_y = gy + gh - round(target / 1700 * gh)
    d.line([(gx, target_y), (gx + gw - 1, target_y)], fill=(185, 140, 70, 255))
    d.line([(gx - 2, target_y), (gx - 1, target_y)], fill=(217, 180, 102, 255))

    for tick in (500, 900, 1200):
        ty = gy + gh - round(tick / 1700 * gh)
        d.line([(gx + gw - 3, ty), (gx + gw - 1, ty)], fill=(107, 90, 64, 255))

    bar_x, bar_y, bar_w, bar_h = 66, 97, 96, 5
    bar_fill = round(burn / burn_total * bar_w)
    d.rectangle([bar_x, bar_y, bar_x + bar_fill - 1, bar_y + bar_h - 1], fill=(224, 122, 42, 255))
    d.line([(bar_x, bar_y), (bar_x + bar_fill - 1, bar_y)], fill=(255, 196, 106, 255))

    scale = 2
    pw, ph = 352 * scale, 150 * scale
    panel3 = panel.resize((pw, ph), Image.NEAREST)

    margin_x, header_h, footer_h = 30, 78, 38
    canvas = Image.new("RGB", (pw + margin_x * 2, header_h + ph + footer_h), (24, 24, 28))
    draw = ImageDraw.Draw(canvas)
    draw.text((margin_x, 16), "砖炉 · 交互界面", font=font(28, True), fill=(240, 236, 226))
    draw.text((margin_x, 52), "左：炉温 / 燃料 / 状态　右：背包与燃料格（352×150）", font=font(17), fill=(166, 160, 150))
    canvas.paste(panel3, (margin_x, header_h))
    draw.rectangle([margin_x - 1, header_h - 1, margin_x + pw, header_h + ph], outline=(68, 60, 48))

    def p(x, y):
        return margin_x + x * scale, header_h + y * scale

    def text(x, y, s, f, color):
        draw.text(p(x, y - 1), s, font=f, fill=color)

    f_title = font(18, True)
    f_status = font(16, True)
    f_label = font(15)
    f_value = font(21, True)
    f_small = font(14)

    text(10, 6, "砖炉", f_title, PARCHMENT)
    status = "燃烧中"
    sw = draw.textlength(status, font=f_status)
    draw.text((p(136, 7)[0] - sw / 2, p(136, 7)[1]), status, font=f_status, fill=(255, 154, 60))
    draw.rectangle([*p(108, 9), *p(111, 12)], fill=(255, 154, 60))

    text(44, 24, "炉温", f_label, MUTED)
    text(44, 33, "860 °C", f_value, temperature_text_color(temperature))
    text(44, 46, "火色 橙红", f_small, (185, 154, 98))

    text(44, 64, "燃料", f_label, MUTED)
    icon = vanilla_icon().resize((16 * scale, 16 * scale), Image.NEAREST)
    canvas.paste(icon, p(44, 76), icon)

    text(66, 76, "炉内 煤炭 ×2", f_small, PARCHMENT)
    text(66, 87, "本根 900 °C", f_small, (185, 154, 98))
    text(66, 105, "剩 0:48 / 1:20", f_small, MUTED)

    text(14, 121, "状态", f_small, MUTED)
    text(38, 121, "火正旺，随时可以开锤", f_small, (255, 154, 60))
    text(14, 136, "燃料格装料 · 打火石点火", f_small, (111, 98, 80))

    text(184, 6, "背包", f_title, PARCHMENT)
    text(184, 24, "物品栏", f_label, MUTED)
    text(184, 124, "燃料格在左边", f_small, (111, 98, 80))

    draw.text((margin_x, header_h + ph + 12),
              "炉温尺固定 0–1700；金线底温，白线当前温度。燃料预付：点火先扣一根。",
              font=font(15), fill=(150, 144, 134))

    os.makedirs(os.path.dirname(MOCK), exist_ok=True)
    canvas.save(MOCK)
    print(LEFT_TEXTURE)
    print(RIGHT_TEXTURE)
    print(MOCK)


if __name__ == "__main__":
    left = build_left_texture()
    right = build_right_texture()
    build_mock(left, right)
