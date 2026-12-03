# -*- coding: utf-8 -*-
"""件（剑刃、斧刃、镐头……）的物品贴图生成器。

    python tools/generate_forge_parts.py

产物：
    src/main/resources/assets/forgecraft/textures/item/<name>.png   （16x16 RGBA）
    build/preview/forge_parts_x8_*.png                               （预览，不进版本库）

设计读法
--------
七个件是“料”不是“器”：没有柄、没有箍、没有缠绳，只有一块锻出来的形状。
所以它们的剪影必须和已经装柄的成品分开——剑刃是竖着的、直的；斧刃是扇面加
一个装柄的方孔；镐头是一道拱；锄头是 L；锹铲是带銎的铲形；甲片是胸甲形的片；
砧具座是一块带榫眼的座。

剪影规则（与石锤同一套）
------------------------
- 16x16、透明底、1px 深色描边；四周至少空 1 格。
- 光从左上：上缘与左缘受光，下缘与右缘压暗；刃口另给一亮边。
- 不通体渐层；只给一两格高光，免得读成玻璃。
- 件是冷料，不上黄铜、不上赤热橙——那些颜色等过火、入淬之后才出现。

调色板（DESIGN.md 4.8：煤黑、黄铜、赤热橙、羊皮纸）
--------------------------------------------------
    描边  #282624
    钢    #8A8F96
    钢亮  #ACB2BA
    钢高光#D2D8E0（一格，只给一格）
    钢暗  #5C6169
    钢影  #3E4249
    黄铜  #B98C46（只给砧具座一道箍）
    黄铜暗#8E6A34
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSET = os.path.join(ROOT, "src", "main", "resources", "assets", "forgecraft", "textures", "item")
PREVIEW = os.path.join(ROOT, "build", "preview")

P = {
    ".": None,
    "X": (40, 38, 36),       # 描边
    "s": (138, 143, 150),    # 钢
    "l": (172, 178, 186),    # 钢亮
    "h": (210, 216, 224),    # 钢高光
    "d": (92, 97, 105),      # 钢暗
    "v": (62, 66, 73),       # 钢影
    "B": (185, 140, 70),     # 黄铜
    "b": (142, 106, 52),     # 黄铜暗
}

SIZE = 16


def blank():
    return [["." for _ in range(SIZE)] for _ in range(SIZE)]


def add(mask, x0, x1, y0, y1):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if 0 <= x < SIZE and 0 <= y < SIZE:
                mask.add((x, y))


def spans_to_mask(rows):
    """rows: {y: [(x0, x1), ...]}；按行给区间，比逐格写好看。"""
    mask = set()
    for y, ranges in rows.items():
        for x0, x1 in ranges:
            add(mask, x0, x1, y, y)
    return mask


def outline(mask):
    edge = set()
    for (x, y) in mask:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in mask:
                edge.add((x, y))
                break
    return edge


def shade(g, mask):
    """只铺面，不描边；左上受光、右下压暗，薄的件也站得住。描边最后统一加。"""
    edge = outline(mask)
    for (x, y) in mask:
        if (x, y) in edge:
            continue
        n = (x, y - 1) not in mask
        w = (x - 1, y) not in mask
        s = (x, y + 1) not in mask
        e = (x + 1, y) not in mask
        if n or w:
            g[y][x] = "l"
        elif s or e:
            g[y][x] = "d"
        else:
            g[y][x] = "s"


def paint(g, cells, ch):
    for (x, y) in cells:
        if 0 <= x < SIZE and 0 <= y < SIZE:
            g[y][x] = ch


def finish(g, mask):
    """描边放在最后：任何细节都不许把轮廓咬掉。"""
    for (x, y) in outline(mask):
        g[y][x] = "X"
    return g


def sword_blade():
    mask = set()
    mask.add((7, 1))
    add(mask, 6, 8, 2, 3)
    add(mask, 5, 9, 4, 12)
    add(mask, 6, 8, 13, 13)
    mask.add((7, 14))
    g = blank()
    shade(g, mask)
    # 剑脊：左刃受光，中间一道暗脊，右面留亮；这是“刃”，不是一根铁条。
    for y in range(4, 13):
        paint(g, [(6, y)], "h")
        paint(g, [(7, y)], "d")
        paint(g, [(8, y)], "l")
    for y in range(2, 4):
        paint(g, [(7, y)], "h")
    paint(g, [(7, 13)], "s")
    return finish(g, mask)


def axe_blade():
    rows = {
        1: [(12, 13)],
        2: [(11, 13)],
        3: [(10, 13)],
        4: [(5, 13)],
        5: [(5, 13)],
        6: [(5, 13)],
        7: [(5, 13)],
        8: [(5, 13)],
        9: [(5, 13)],
        10: [(5, 13)],
        11: [(7, 13)],
        12: [(9, 13)],
        13: [(11, 13)],
    }
    mask = spans_to_mask(rows)
    add(mask, 1, 4, 4, 9)  # 装柄的座
    g = blank()
    shade(g, mask)
    # 刃口在右弧：最外一格给亮边，往里一格给高光。
    for y in range(3, 14):
        xs = [x for x in range(SIZE) if (x, y) in mask]
        if xs:
            paint(g, [(max(xs) - 1, y)], "h")
            paint(g, [(max(xs), y)], "l")
    # 方孔：两格宽，压暗，读作装柄的眼；两格外都是面，轮廓留到最后。
    paint(g, [(2, 6), (3, 6), (2, 7), (3, 7)], "v")
    paint(g, [(2, 5)], "h")
    return finish(g, mask)


def pick_head():
    rows = {
        2: [(5, 10)],
        3: [(3, 12)],
        4: [(2, 13)],
        5: [(1, 14)],
        6: [(1, 14)],
        7: [(1, 14)],
        8: [(2, 4), (11, 13)],
        9: [(3, 4), (11, 12)],
    }
    mask = spans_to_mask(rows)
    g = blank()
    shade(g, mask)
    # 中间的眼：两格见方，上下左右都有肉，才读成“装柄的眼”而不是一道缝。
    paint(g, [(7, 4), (8, 4), (7, 5), (8, 5)], "v")
    # 拱背受光，两头刃口提亮。
    for x in range(4, 12):
        if (x, 3) in mask:
            paint(g, [(x, 3)], "h")
    for y in (7, 8, 9):
        xs = [x for x in range(SIZE) if (x, y) in mask]
        if xs:
            paint(g, [(min(xs), y)], "l")
            paint(g, [(max(xs), y)], "l")
    return finish(g, mask)


def hoe_head():
    rows = {
        2: [(10, 12)],
        3: [(10, 12)],
        4: [(10, 12)],
        5: [(10, 12)],
        6: [(9, 12)],
        7: [(6, 12)],
        8: [(3, 12)],
        9: [(1, 12)],
        10: [(1, 12)],
        11: [(1, 12)],
        12: [(1, 12)],
    }
    mask = spans_to_mask(rows)
    g = blank()
    shade(g, mask)
    # 銎：竖着的箍，压暗，留一个眼。
    paint(g, [(11, 3), (11, 4), (11, 5)], "v")
    paint(g, [(10, 3), (10, 4), (10, 5)], "d")
    # 刃口在左缘与下缘：最外一格给亮边；这一面是刮土的，不是砍木的。
    for y in range(9, 13):
        paint(g, [(1, y)], "h")
        paint(g, [(2, y)], "l")
    for x in range(2, 13):
        if (x, 12) in mask:
            paint(g, [(x, 12)], "l")
    return finish(g, mask)


def shovel():
    rows = {
        1: [(7, 8)],
        2: [(7, 8)],
        3: [(6, 9)],
        4: [(4, 11)],
        5: [(3, 12)],
        6: [(2, 13)],
        7: [(2, 13)],
        8: [(2, 13)],
        9: [(2, 13)],
        10: [(2, 13)],
        11: [(3, 12)],
        12: [(4, 11)],
        13: [(6, 9)],
        14: [(7, 8)],
    }
    mask = spans_to_mask(rows)
    g = blank()
    shade(g, mask)
    # 銎：两根竖边，中间压暗；这是装柄的口。
    paint(g, [(7, 1), (7, 2), (7, 3)], "v")
    paint(g, [(8, 1), (8, 2), (8, 3)], "d")
    # 铲面：一道中脊，左亮右暗。
    for y in range(5, 11):
        paint(g, [(7, y)], "l")
        paint(g, [(8, y)], "d")
    # 刃口在下缘：外圈提亮。
    for x in range(3, 12):
        if (x, 12) in mask:
            paint(g, [(x, 12)], "l")
    for y in range(13, 15):
        xs = [x for x in range(SIZE) if (x, y) in mask]
        if xs:
            paint(g, [(min(xs), y), (max(xs), y)], "h")
    return finish(g, mask)


def armor_plate():
    rows = {
        1: [(3, 5), (10, 12)],
        2: [(3, 5), (10, 12)],
        3: [(2, 13)],
        4: [(2, 13)],
        5: [(2, 13)],
        6: [(2, 13)],
        7: [(2, 13)],
        8: [(2, 13)],
        9: [(2, 13)],
        10: [(2, 13)],
        11: [(3, 12)],
        12: [(3, 12)],
        13: [(4, 11)],
        14: [(5, 10)],
    }
    mask = spans_to_mask(rows)
    g = blank()
    shade(g, mask)
    # 领口：肩下收进来的一道弧，压两格暗。
    paint(g, [(6, 3), (7, 3), (8, 3), (9, 3)], "d")
    paint(g, [(6, 4), (9, 4)], "v")
    # 中脊：一列亮一列暗，读成甲片压出来的弧。
    for y in range(5, 11):
        paint(g, [(7, y)], "l")
        paint(g, [(8, y)], "d")
    # 两颗铆孔。
    paint(g, [(4, 5), (11, 5)], "v")
    paint(g, [(4, 6), (11, 6)], "d")
    paint(g, [(3, 3)], "h")
    return finish(g, mask)


def anvil_seat():
    rows = {
        2: [(4, 11)],
        3: [(3, 12)],
        4: [(3, 12)],
        5: [(4, 11)],
        6: [(4, 11)],
        7: [(4, 11)],
        8: [(4, 11)],
        9: [(5, 10)],
        10: [(5, 10)],
        11: [(4, 11)],
        12: [(3, 12)],
        13: [(2, 13)],
        14: [(2, 13)],
    }
    mask = spans_to_mask(rows)
    g = blank()
    shade(g, mask)
    # 榫眼：座顶一个方孔，孔底压暗。
    paint(g, [(7, 3), (8, 3), (7, 4), (8, 4)], "v")
    # 一道黄铜箍：工坊件，不是活器件，唯一允许的黄铜。
    for x in range(4, 12):
        if (x, 12) in mask:
            paint(g, [(x, 12)], "B")
    paint(g, [(4, 12), (11, 12)], "b")
    # 底座压暗，坐得住。
    for x in range(3, 13):
        if (x, 14) in mask:
            paint(g, [(x, 14)], "d")
    return finish(g, mask)


PARTS = {
    "sword_blade": sword_blade,
    "axe_blade": axe_blade,
    "pick_head": pick_head,
    "hoe_head": hoe_head,
    "shovel": shovel,
    "armor_plate": armor_plate,
    "anvil_seat": anvil_seat,
}


def render(g):
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for y in range(SIZE):
        for x in range(SIZE):
            ch = g[y][x]
            if ch == ".":
                continue
            img.putpixel((x, y), P[ch] + (255,))
    return img


def main():
    os.makedirs(ASSET, exist_ok=True)
    os.makedirs(PREVIEW, exist_ok=True)
    images = []
    for name, build in PARTS.items():
        g = build()
        img = render(g)
        img.save(os.path.join(ASSET, name + ".png"))
        images.append((name, img))
        print(name)
        print("\n".join("".join(row) for row in g))
        print()

    gap = 2
    sheet_w = SIZE * len(images) + gap * (len(images) - 1)
    for label, bg in (("dark", (46, 44, 42)), ("light", (198, 198, 198))):
        sheet = Image.new("RGBA", (sheet_w, SIZE), bg + (255,))
        for i, (_, img) in enumerate(images):
            sheet.alpha_composite(img, (i * (SIZE + gap), 0))
        sheet.resize((sheet_w * 8, SIZE * 8), Image.NEAREST).save(
            os.path.join(PREVIEW, "forge_parts_x8_%s.png" % label))


if __name__ == "__main__":
    main()
