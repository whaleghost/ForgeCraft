# -*- coding: utf-8 -*-
"""生成砧的界面贴图，配色与结构全部照 brick_furnace.png 取样。

砖炉那张 GUI 的画法反推出来是这样：
  外框 1px (16,13,10)
  顶上三层黄铜：(16,13,10) / (86,63,30) / (198,158,82)
  头条带 (49,41,33) 13px，下面压一条 (16,13,10)
  右上角一块下沉的铭牌，状态词写在里面
  凹槽 = 1px 暗框 + 内侧上左 (30,24,19) + 底 (12,10,8) + 内侧下右 (52,44,36)
这里只换布局，不换颜色，也不换凹槽的画法，所以和炉门是一套。
"""

from PIL import Image

W, H = 176, 180

BORDER = (16, 13, 10)
BRASS_DARK = (86, 63, 30)
BRASS_HI = (198, 158, 82)
PANEL = (37, 31, 25)
HEAD = (49, 41, 33)
DEEP = (12, 10, 8)
CELL = (30, 24, 19)
EDGE = (52, 44, 36)

# 布局，和 AnvilMenu 的常量一一对应
TYPE_ROW_X, TYPE_ROW_Y, TYPE_STEP = 19, 26, 20
SLOT_X, SLOT_Y = 80, 52
PLATE_X, PLATE_Y, PLATE_W, PLATE_H = 105, 5, 62, 14  # 照炉门右上那块实测的尺寸
SEP_Y = 74
INV_LABEL_Y = 84
INV_ROW_Y, HOTBAR_Y = 96, 156


def recess(px, x, y, w, h, fill=DEEP):
    """一块下沉的方框：1px 暗框，内侧上左偏亮、下右更亮。"""
    for i in range(w):
        px[x + i, y] = BORDER
        px[x + i, y + h - 1] = BORDER
    for i in range(h):
        px[x, y + i] = BORDER
        px[x + w - 1, y + i] = BORDER
    for i in range(1, w - 1):
        px[x + i, y + 1] = CELL
        px[x + i, y + h - 2] = EDGE
    for i in range(1, h - 1):
        px[x + 1, y + i] = CELL
        px[x + w - 2, y + i] = EDGE
    for yy in range(y + 2, y + h - 2):
        for xx in range(x + 2, x + w - 2):
            px[xx, yy] = fill


def cell(px, x, y, fill=DEEP):
    recess(px, x, y, 18, 18, fill)


# MC 的 blit 按 256×256 取 UV：图补到 256 见方，面板放左上角。
# 砖炉那张也是这么做的（256×256，内容 176×220）。
im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
px = im.load()

for y in range(H):
    for x in range(W):
        px[x, y] = PANEL

# 四面一圈：最外一道暗线，往里两道黄铜。炉门就是这么收口的。
for x in range(W):
    px[x, 0] = BORDER
    px[x, 1] = BRASS_DARK
    px[x, 2] = BRASS_HI
    px[x, H - 1] = BORDER
    px[x, H - 2] = BRASS_HI
    px[x, H - 3] = BRASS_DARK
for y in range(H):
    px[0, y] = BORDER
    px[1, y] = BRASS_DARK
    px[2, y] = BRASS_HI
    px[W - 1, y] = BORDER
    px[W - 2, y] = BRASS_HI
    px[W - 3, y] = BRASS_DARK

# 头条带：黄铜之内才有
for y in range(3, 16):
    for x in range(3, W - 3):
        px[x, y] = HEAD
for x in range(3, W - 3):
    px[x, 16] = BORDER

# 右上铭牌：状态词写在里面，和炉门那颗“空炉/燃烧中”同一个位置
recess(px, PLATE_X, PLATE_Y, PLATE_W, PLATE_H, DEEP)

# 左上那颗铆钉
px[4, 4] = BRASS_HI
px[5, 4] = BRASS_DARK
px[4, 5] = BRASS_DARK
px[5, 5] = BRASS_DARK

# 一排七个件：格子比料格浅，读起来是“按的”
for i in range(7):
    cell(px, TYPE_ROW_X + i * TYPE_STEP, TYPE_ROW_Y, CELL)

# 料/件格
cell(px, SLOT_X - 1, SLOT_Y - 1)

# 分隔：一道黄铜、一道暗线
for x in range(8, W - 8):
    px[x, SEP_Y] = BRASS_DARK
    px[x, SEP_Y + 1] = BORDER

# 玩家背包
for row in range(3):
    for col in range(9):
        cell(px, 8 + col * 18 - 1, INV_ROW_Y + row * 18 - 1)
for col in range(9):
    cell(px, 8 + col * 18 - 1, HOTBAR_Y - 1)

im.save(r"src\main\resources\assets\forgecraft\textures\gui\anvil.png")
print("saved", W, H)
