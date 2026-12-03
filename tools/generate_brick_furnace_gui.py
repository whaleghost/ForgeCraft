# -*- coding: utf-8 -*-
"""Generate the brick furnace GUI texture and a design mock.

Committed artifact:
  assets/forgecraft/textures/gui/brick_furnace.png   176x220, furnace panel on top, backpack below
The mock under build/mock/ embeds sample text and the vanilla coal and iron ingot icons; it is not shipped.

Pixel layout kept in sync with BrickFurnaceScreen / BrickFurnaceMenu:
  furnace panel   0..121    (no status strip: the bottom two text rows are gone)
  backpack panel  122..219  (inventory label y=128, rows 140/158/176, hotbar 198)
  stock slot      (44, 76)  fuel slot (66, 76)  temper slot (88, 76)
  gauge fill 14..31 x 28..111  burn bar 66..165 x 94..104
  temper bar     106..164 x 82..90
"""

import io
import os
import zipfile

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GUI_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "forgecraft", "textures", "gui")
TEXTURE = os.path.join(GUI_DIR, "brick_furnace.png")
MOCK = os.path.join(ROOT, "build", "mock", "brick_furnace_gui_mock.png")

PANEL_W = 176
FURNACE_H = 122
BACKPACK_H = 98
IMAGE_H = FURNACE_H + BACKPACK_H

INV_LABEL_Y = 128
INV_ROWS = (140, 158, 176)
HOTBAR_Y = 198

INK = (16, 13, 10, 255)
PANEL = (37, 31, 25, 255)
PANEL_LIGHT = (49, 41, 33, 255)
BRASS_DARK = (86, 63, 30, 255)
BRASS = (146, 109, 51, 255)
BRASS_LIGHT = (198, 158, 82, 255)
PARCHMENT = (232, 217, 184, 255)
MUTED = (154, 138, 112, 255)
LABEL = (154, 139, 114, 255)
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


def panel_base(height):
    img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    rect(d, 0, 0, PANEL_W, height, INK)
    rect(d, 1, 1, PANEL_W - 1, height - 1, BRASS_DARK)
    rect(d, 2, 2, PANEL_W - 2, height - 2, PANEL)

    # top title strip
    rect(d, 2, 2, PANEL_W - 2, 21, PANEL_LIGHT)
    rect(d, 3, 3, PANEL_W - 3, 20, PANEL_LIGHT)
    d.line([(2, 22), (PANEL_W - 3, 22)], fill=INK)
    d.line([(3, 21), (PANEL_W - 4, 21)], fill=BRASS_DARK)

    d.line([(2, 2), (PANEL_W - 3, 2)], fill=BRASS_LIGHT)
    d.line([(2, 2), (2, height - 3)], fill=BRASS)
    d.line([(3, height - 2), (PANEL_W - 3, height - 2)], fill=INK)
    d.line([(PANEL_W - 3, 3), (PANEL_W - 3, height - 2)], fill=INK)
    return img, d


def build_texture():
    img, d = panel_base(IMAGE_H)

    grain = [(4, 24, 4, 119), (40, 24, 40, 119), (170, 24, 170, 119)]
    for x0, y0, x1, y1 in grain:
        d.line([(x0, y0), (x1, y1)], fill=(44, 37, 29, 255))

    # only the top corners still carry studs: the lower edge now continues into the backpack
    for (rx, ry) in ((5, 5), (168, 5)):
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

    # three slots on one row: stock (44), fuel (66), temper (88)
    for sx in (44, 66, 88):
        rect(d, sx - 2, 74, sx + 18, 94, INK)
        rect(d, sx - 1, 75, sx + 17, 93, BRASS_DARK)
        rect(d, sx, 76, sx + 16, 92, RECESS)
        d.line([(sx, 76), (sx + 15, 76)], fill=(30, 24, 19, 255))
        d.line([(sx, 76), (sx, 91)], fill=(30, 24, 19, 255))

    # burn-remaining bar recess: the only fuel readout left besides the base temperature
    rect(d, 66, 94, 166, 105, INK)
    rect(d, 67, 95, 165, 104, BRASS_DARK)
    rect(d, 68, 96, 164, 103, RECESS)

    # temper progress bar recess: right of the temper slot
    rect(d, 106, 82, 165, 91, INK)
    rect(d, 107, 83, 164, 90, BRASS_DARK)
    rect(d, 108, 84, 163, 89, RECESS)

    # seam between the furnace door and the backpack page
    d.line([(3, 120), (172, 120)], fill=BRASS_DARK)
    d.line([(3, 121), (172, 121)], fill=INK)

    # backpack slot grid; no baked title, the label is drawn by the screen
    for row, sy in enumerate(INV_ROWS):
        for column in range(9):
            slot_frame(d, 8 + column * 18, sy)
    for column in range(9):
        slot_frame(d, 8 + column * 18, HOTBAR_Y)

    os.makedirs(GUI_DIR, exist_ok=True)
    img.save(TEXTURE)
    return img.crop((0, 0, PANEL_W, IMAGE_H))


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


def vanilla_icon(name="coal.png"):
    jar = os.path.join(ROOT, "build", "moddev", "artifacts", "neoforge-21.1.265-client-extra-aka-minecraft-resources.jar")
    try:
        with zipfile.ZipFile(jar) as zf:
            data = zf.read("assets/minecraft/textures/item/" + name)
        return Image.open(io.BytesIO(data)).convert("RGBA")
    except Exception:
        icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        dd = ImageDraw.Draw(icon)
        dd.polygon([(3, 11), (5, 4), (12, 3), (14, 9), (10, 13), (4, 13)], fill=(42, 40, 44, 255))
        dd.line([(6, 5), (11, 4)], fill=(80, 78, 86, 255))
        dd.line([(5, 12), (10, 13)], fill=(24, 22, 26, 255))
        return icon


def draw_gauge(d, temperature, target):
    gx, gy, gw, gh = 14, 28, 18, 84
    fill = round(temperature / 1700 * gh)
    for i in range(fill):
        row_t = round((i + 0.5) / gh * 1700)
        d.rectangle([gx, gy + gh - 1 - i, gx + gw - 1, gy + gh - i], fill=gauge_color(row_t))

    if target > 0:
        target_y = gy + gh - round(target / 1700 * gh)
        d.line([(gx, target_y), (gx + gw - 1, target_y)], fill=(185, 140, 70, 255))
        d.line([(gx - 2, target_y), (gx - 1, target_y)], fill=(217, 180, 102, 255))

    for tick in (500, 900, 1200):
        ty = gy + gh - round(tick / 1700 * gh)
        d.line([(gx + gw - 3, ty), (gx + gw - 1, ty)], fill=(107, 90, 64, 255))

    if fill > 0:
        marker_y = gy + gh - fill
        d.line([(gx, marker_y), (gx + gw - 1, marker_y)], fill=(255, 242, 200, 255))
        d.rectangle([gx + gw, marker_y - 1, gx + gw + 1, marker_y + 1], fill=(248, 231, 192, 255))


def draw_burn_bar(d, burn, burn_total):
    if burn <= 0 or burn_total <= 0:
        return
    bar_x, bar_y, bar_w, bar_h = 68, 97, 96, 5
    bar_fill = max(1, round(burn / burn_total * bar_w))
    d.rectangle([bar_x, bar_y, bar_x + bar_fill - 1, bar_y + bar_h - 1], fill=(224, 122, 42, 255))
    d.line([(bar_x, bar_y), (bar_x + bar_fill - 1, bar_y)], fill=(255, 196, 106, 255))


def draw_temper_bar(d, ticks):
    if ticks <= 0:
        return
    bar_x, bar_y, bar_w, bar_h = 108, 84, 55, 5
    bar_fill = max(1, round(ticks / 200 * bar_w))
    d.rectangle([bar_x, bar_y, bar_x + bar_fill - 1, bar_y + bar_h - 1], fill=(154, 106, 48, 255))
    d.line([(bar_x, bar_y), (bar_x + bar_fill - 1, bar_y)], fill=(200, 148, 84, 255))


def mod_item_icon(name):
    path = os.path.join(ROOT, "src", "main", "resources", "assets", "forgecraft", "textures", "item", name)
    try:
        return Image.open(path).convert("RGBA")
    except OSError:
        return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def tint_icon(icon, color):
    """Primitive heat tint for the mock; the real game uses HeatColor per quad."""
    out = icon.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a:
                px[x, y] = (r * color[0] // 255, g * color[1] // 255, b * color[2] // 255, a)
    return out


def build_mock(panel):
    scale = 3
    pw, ph = PANEL_W * scale, IMAGE_H * scale

    margin_x, header_h, footer_h, gap = 36, 96, 66, 28
    canvas_w = margin_x * 2 + pw * 2 + gap
    canvas = Image.new("RGB", (canvas_w, header_h + ph + footer_h), (24, 24, 28))
    draw = ImageDraw.Draw(canvas)
    draw.text((margin_x, 16), "砖炉 · 交互界面", font=font(30, True), fill=(240, 236, 226))
    draw.text((margin_x, 54),
              "上：炉门（料 / 燃料 / 回火 / 炉温 / 底温 / 状态）　下：背包　176×220",
              font=font(18), fill=(166, 160, 150))

    def p(x, y, ox=0):
        return margin_x + ox + x * scale, header_h + y * scale

    def text(x, y, s, f, color, ox=0):
        draw.text((p(x, y - 1, ox)[0], p(x, y - 1, ox)[1]), s, font=f, fill=color)

    def drawing(ox):
        canvas.paste(panel3, (margin_x + ox, header_h), panel3)
        draw.rectangle([margin_x + ox - 1, header_h - 1, margin_x + ox + pw, header_h + ph],
                       outline=(68, 60, 48))

    f_title = font(27, True)
    f_status = font(24, True)
    f_label = font(21)
    f_value = font(30, True)
    f_small = font(21)

    # left: burning, right: cold and empty
    states = [
        dict(ox=0, temperature=860, target=900, fuel_heat=900, lit=True,
             status="燃烧中", status_color=(255, 154, 60), fire="火色 橙红",
             burn=960, burn_total=1600, stock=980, temper=True, temper_ticks=120),
        dict(ox=pw + gap, temperature=20, target=0, fuel_heat=0, lit=False,
             status="空炉", status_color=(138, 138, 138), fire="火色 冷",
             burn=0, burn_total=0, stock=0, temper=False, temper_ticks=0),
    ]

    for st in states:
        ox = st["ox"]
        # bake the state into a 1:1 panel first, then scale the whole thing
        state_panel = panel.copy()
        sd = ImageDraw.Draw(state_panel)
        draw_gauge(sd, st["temperature"], st["target"])
        draw_burn_bar(sd, st["burn"], st["burn_total"])
        if st["fuel_heat"] > 0:
            state_panel.alpha_composite(vanilla_icon("coal.png"), (66, 76))
        if st["stock"] >= 500:
            state_panel.alpha_composite(tint_icon(vanilla_icon("iron_ingot.png"), (255, 166, 92)), (44, 76))
        elif st["stock"] > 0:
            state_panel.alpha_composite(vanilla_icon("iron_ingot.png"), (44, 76))
        if st["temper"]:
            state_panel.alpha_composite(mod_item_icon("sword_blade.png"), (88, 76))
        draw_temper_bar(sd, st["temper_ticks"])
        panel3 = state_panel.resize((pw, ph), Image.NEAREST)
        drawing(ox)

        text(10, 6, "砖炉", f_title, PARCHMENT, ox)
        sw = draw.textlength(st["status"], font=f_status)
        draw.text((p(136, 7, ox)[0] - sw / 2, p(136, 7, ox)[1]), st["status"],
                  font=f_status, fill=st["status_color"])
        draw.rectangle([*p(108, 9, ox), *p(111, 12, ox)], fill=st["status_color"])

        text(44, 24, "炉温", f_label, MUTED, ox)
        text(44, 33, "%d °C" % st["temperature"], f_value,
             temperature_text_color(st["temperature"]), ox)
        text(44, 46, st["fire"], f_small, (185, 154, 98), ox)

        text(44, 64, "料", f_label, MUTED, ox)
        text(66, 64, "燃料", f_label, MUTED, ox)
        text(88, 64, "回火", f_label, MUTED, ox)
        if st["fuel_heat"] > 0:
            text(90, 106, "底温 %d °C" % st["fuel_heat"], f_small,
                 temperature_text_color(st["fuel_heat"]) if st["lit"] else (185, 154, 98), ox)
        else:
            text(90, 106, "底温 —", f_small, MUTED, ox)

        # 底部的状态行与操作提示已撤，炉门到进度条下方就收口
        text(8, INV_LABEL_Y, "物品栏", f_label, LABEL, ox)

    draw.text((margin_x, header_h + ph + 14),
              "炉温尺固定 0–1700；金线底温，白线当前温度。燃料块只留底温与燃烧进度条；回火格只画 10 秒进度条。",
              font=font(17), fill=(150, 144, 134))
    draw.text((margin_x, header_h + ph + 36),
              "上下结构：炉门在上、背包在下；底部状态行与操作提示已撤，炉门收到 122 高。",
              font=font(17), fill=(150, 144, 134))

    os.makedirs(os.path.dirname(MOCK), exist_ok=True)
    canvas.save(MOCK)
    print(TEXTURE)
    print(MOCK)


if __name__ == "__main__":
    build_mock(build_texture())
