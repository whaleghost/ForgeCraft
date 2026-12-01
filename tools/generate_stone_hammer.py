# -*- coding: utf-8 -*-
"""石锤（stone_hammer）物品贴图生成器。

    python tools/generate_stone_hammer.py

产物：
    src/main/resources/assets/forgecraft/textures/item/stone_hammer.png   （16x16 RGBA）
    build/preview/stone_hammer_x*.png                                     （预览，不进版本库）

设计读法
--------
一块圆石横绑在木柄上，柄颈缠一圈麻绳。石锤是开局第一件工具，所以它必须
一眼看上去就"粗"：石头是磕掉一角的整块，不修边；绳是随手缠的，绳头还翘着。
到了铁锤那一档，剪影照旧（头在右上、柄向左下 45 度、交手处有箍），只是换成
锻造过的头和铁箍——玩家不用读名字，看形状就知道是同一件东西的升级。

剪影规则（整个工具家族共用）
----------------------------
- 16x16、透明底、1px 深色描边；四周至少空 1 格，别顶到边。
- 柄 3px 宽，45 度，从锤头底下斜向左下，末两格收窄。
- 头压在柄顶上：先画柄、后画头，所以接缝处没有黑线，读起来是一件东西。
- 光从左上；顶面一行受光就够，不铺渐层——渐层会读成金属反光。

调色板（DESIGN.md 4.8：煤黑、黄铜、赤热橙、羊皮纸；石锤只用得起其中两色）
------------------------------------------------------------------
    描边  #282624  煤黑，整件的轮廓，不用纯黑
    石    #7E7E80  石头本色
    石亮  #989898  顶面
    石高光#AAAAA8  一格，只给一格
    石暗  #666668  击打面一侧
    石碎亮#8C8C8E  碎点，打散平涂
    石碎暗#707072
    木    #764E2E  柄
    木亮  #966A3E
    木暗  #50361E
    麻绳  #C6AE80  缠口
    麻绳暗#92784C

为什么不给石锤加黄铜或橙：那是过火、入淬之后才有的颜色，石锤还没资格有。
它和木钳一起，是这条线上最寒酸的一套。

变体记录
--------
- 无绳版（石头直接坐在柄上）：干净，但看不出"绑"这件事，砍掉了。
- 通体贯穿式（柄头从石头顶上冒出来）：像塞了个楔子，更像木工活，留作铁锤以后的思路。
- 圆石包柄（大圆头）：16x16 下会读成棒槌/蘑菇，头一圆就压不住"锤"的字面。
"""
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSET = os.path.join(ROOT, "src", "main", "resources", "assets", "forgecraft", "textures", "item")
PREVIEW = os.path.join(ROOT, "build", "preview")
NAME = "stone_hammer"

P = {
    ".": None,
    "X": (40, 38, 36),      # 描边
    "s": (126, 126, 128),   # 石头
    "l": (152, 152, 152),   # 顶面
    "h": (170, 170, 168),   # 高光
    "d": (102, 102, 106),   # 击打面一侧
    "n": (140, 140, 142),   # 石面碎点·亮
    "p": (112, 112, 114),   # 石面碎点·暗
    "w": (118, 80, 46),     # 木
    "W": (150, 106, 62),    # 木亮
    "v": (80, 54, 30),      # 木暗
    "c": (198, 174, 128),   # 麻绳
    "C": (146, 120, 76),    # 麻绳暗
}

# 锤头：按行给区间，描边自动生成；CHIPS 是磕掉的角
SPANS = {1: (7, 12), 2: (6, 13), 3: (6, 13), 4: (6, 13), 5: (6, 13), 6: (7, 12)}
CHIPS = [(12, 1), (13, 2)]
HANDLE_TOP = (10, 6)


def build():
    mask = set()
    for y, (x0, x1) in SPANS.items():
        for x in range(x0, x1 + 1):
            mask.add((x, y))
    for c in CHIPS:
        mask.discard(c)

    g = [["." for _ in range(16)] for _ in range(16)]

    # 柄先画，头压在上面（接缝处不留黑线）
    for t in range(9):
        x, y = HANDLE_TOP[0] - t, HANDLE_TOP[1] + t
        if y > 15:
            break
        g[y][x] = "W"
        g[y][x + 1] = "w"
        g[y][x + 2] = "v"

    for (x, y) in mask:
        g[y][x] = "s"
    edge = set()
    for (x, y) in mask:
        if any((x + dx, y + dy) not in mask
               for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            edge.add((x, y))
            g[y][x] = "X"

    # 石面：顶面受光、击打面（右端）压暗，其余平涂
    face = mask - edge
    top = min(y for _, y in face)
    right = max(x for x, _ in face)
    for (x, y) in face:
        if y == top:
            g[y][x] = "l"
        if x == right:
            g[y][x] = "d"
    g[top][min(x for x, y in face if y == top) + 1] = "h"

    # 几个碎点：把平涂的石面打碎，免得读成铁板
    for (x, y, ch) in [(8, 3, "n"), (10, 3, "n"), (11, 4, "p"), (9, 5, "p"), (7, 4, "n")]:
        if g[y][x] in ("s", "l", "d"):
            g[y][x] = ch

    # 麻绳：柄颈一圈，绳头朝左下翘出来
    for x in (9, 10, 11):
        g[7][x] = "c"
    g[8][8] = "C"
    return g


def render(g):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            ch = g[y][x]
            if ch == ".":
                continue
            img.putpixel((x, y), P[ch] + (255,))
    return img


def on_bg(img, color, k):
    out = Image.new("RGBA", (16 * k, 16 * k), color + (255,))
    out.alpha_composite(img.resize((16 * k, 16 * k), Image.NEAREST))
    return out


def main():
    os.makedirs(ASSET, exist_ok=True)
    os.makedirs(PREVIEW, exist_ok=True)
    g = build()
    img = render(g)
    img.save(os.path.join(ASSET, NAME + ".png"))

    for k in (1, 2, 3, 4, 8, 16):
        img.resize((16 * k, 16 * k), Image.NEAREST).save(
            os.path.join(PREVIEW, "%s_x%d.png" % (NAME, k)))
    on_bg(img, (198, 198, 198), 8).save(os.path.join(PREVIEW, "stone_hammer_on_light.png"))
    on_bg(img, (46, 44, 42), 8).save(os.path.join(PREVIEW, "stone_hammer_on_dark.png"))

    print("\n".join("".join(r) for r in g))
    print("saved:", os.path.join(ASSET, NAME + ".png"))


if __name__ == "__main__":
    main()
