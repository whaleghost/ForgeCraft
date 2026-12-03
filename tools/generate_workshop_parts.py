# -*- coding: utf-8 -*-
"""工坊件（甲片、砧具座）的物品贴图生成器。

    python tools/generate_workshop_parts.py

产物：
    src/main/resources/assets/forgecraft/textures/item/armor_plate.png
    src/main/resources/assets/forgecraft/textures/item/anvil_seat.png
    build/preview/workshop_parts_x8_*.png                         （预览，不进版本库）

五个工具头（剑刃、斧刃、镐头、锄头、锹铲）不在这里生成。
它们从原版铁工具贴图上抠下来，放在 refs/part_cutouts/，再接进 assets；
本脚本只负责甲片与砧具座这两件工坊件，免得一跑就把抠图覆盖掉。
原版参考图用 tools/extract_vanilla_iron_tools.py 提取到 refs/vanilla_iron_tools/。
五个工具头已由用户从原版铁工具抠图接入 assets，接入时去掉了交界的木色并居中；
本脚本不生成、不覆盖它们。

设计读法
--------
- 甲片是“片”不是整甲：胸甲形的单片，领口开在中间，中脊一道亮一道暗，
  两颗铆孔；底边收圆，不画肩带与腰腹。
- 砧具座是“座”：上宽下稳，顶上一个方榫眼，腰收进去，底脚放开，一道铁箍。
- 两件都用原版铁器的冷灰与白高光；冷料不上黄铜——黄铜要等它装到砧上、见火之后。

剪影规则
--------
- 16x16、透明底、1px 深色描边；四周至少空 1 格。
- 光从左上：上缘与左缘受光，下缘与右缘压暗。
- 高光用白，不用渐层——原版铁器就是这么两三个灰阶撑起来的。

调色板（照原版铁工具取样）
--------------------------
    描边   #181818
    钢影   #444444
    钢暗   #6B6B6B
    钢     #969696
    钢亮   #C1C1C1
    钢高光 #D8D8D8
    白     #FFFFFF
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSET = os.path.join(ROOT, "src", "main", "resources", "assets", "forgecraft", "textures", "item")
PREVIEW = os.path.join(ROOT, "build", "preview")

P = {
    ".": None,
    "X": (24, 24, 24),       # 描边
    "v": (68, 68, 68),       # 钢影
    "d": (107, 107, 107),    # 钢暗
    "s": (150, 150, 150),    # 钢
    "l": (193, 193, 193),    # 钢亮
    "h": (216, 216, 216),    # 钢高光
    "w": (255, 255, 255),    # 白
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
        if n and w:
            g[y][x] = "w"
        elif n:
            g[y][x] = "h"
        elif w:
            g[y][x] = "l"
        elif s and e:
            g[y][x] = "v"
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


def armor_plate():
    # 甲片是“片”不是整甲：一块收边的方片，四角四颗铆钉。
    # 不画肩带、领口与腰腹——那些是组装成甲之后的事。
    rows = {
        2: [(4, 11)],
        3: [(3, 12)],
        4: [(2, 13)],
        5: [(2, 13)],
        6: [(2, 13)],
        7: [(2, 13)],
        8: [(2, 13)],
        9: [(2, 13)],
        10: [(2, 13)],
        11: [(2, 13)],
        12: [(2, 13)],
        13: [(3, 12)],
        14: [(4, 11)],
    }
    mask = spans_to_mask(rows)
    g = blank()
    shade(g, mask)
    # 内圈倒角：上缘与左缘亮，下缘与右缘暗，片才有一点弧。
    for x in range(4, 12):
        paint(g, [(x, 3)], "h")
    for y in range(4, 13):
        paint(g, [(3, y)], "l")
    for x in range(4, 12):
        paint(g, [(x, 13)], "d")
    for y in range(4, 13):
        paint(g, [(12, y)], "d")
    # 四颗铆钉：暗孔上加一个亮点，读成铆过的钉头。
    for (x, y) in ((5, 5), (10, 5), (5, 11), (10, 11)):
        paint(g, [(x, y)], "v")
        paint(g, [(x, y - 1)], "h")
    paint(g, [(3, 3)], "w")
    return finish(g, mask)


def anvil_seat():
    # 上宽下稳的座：顶面、腰、底脚，各收一次。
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
    # 一道铁箍：冷料，不上黄铜。
    for x in range(4, 12):
        if (x, 12) in mask:
            paint(g, [(x, 12)], "d")
    paint(g, [(4, 12), (11, 12)], "v")
    # 底座压暗，坐得住。
    for x in range(3, 13):
        if (x, 14) in mask:
            paint(g, [(x, 14)], "d")
    return finish(g, mask)


PARTS = {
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
            os.path.join(PREVIEW, "workshop_parts_x8_%s.png" % label))


if __name__ == "__main__":
    main()
