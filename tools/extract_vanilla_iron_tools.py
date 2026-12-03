# -*- coding: utf-8 -*-
"""把原版铁质武器/工具的贴图提取到 refs/vanilla_iron_tools/，供手工抠图。

    python tools/extract_vanilla_iron_tools.py

只写本地参考目录（/refs/ 已在 .gitignore 里），不进 jar，也不提交。
来源：NeoForge 的 1.21.1 客户端资源 jar，路径在 build/moddev/artifacts/ 下。
"""
import glob
import os
import zipfile

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "refs", "vanilla_iron_tools")
CUTOUTS = os.path.join(ROOT, "refs", "part_cutouts")

# 原版贴图名 -> 件名。剑刃、斧刃、镐头、锄头、锹铲各取自己那一块。
ITEMS = [
    ("iron_sword", "剑刃"),
    ("iron_axe", "斧刃"),
    ("iron_pickaxe", "镐头"),
    ("iron_hoe", "锄头"),
    ("iron_shovel", "锹铲"),
]
# 甲片由我们自己画，这张胸甲只作参考，不用抠。
REFERENCE = [("iron_chestplate", "甲片参考")]

JAR_GLOB = os.path.join(ROOT, "build", "moddev", "artifacts",
                        "*client-extra*minecraft*resources*.jar")


def find_jar():
    jars = sorted(glob.glob(JAR_GLOB), key=os.path.getmtime, reverse=True)
    if not jars:
        raise SystemExit("找不到客户端资源 jar：先跑一次 gradlew build，"
                         "再运行本脚本。\n查找位置：" + JAR_GLOB)
    return jars[0]


def extract(jar, name, out_dir):
    path = "assets/minecraft/textures/item/%s.png" % name
    with zipfile.ZipFile(jar) as z:
        if path not in z.namelist():
            raise SystemExit("jar 里没有 " + path)
        raw = z.read(path)
    # 16x16 原样落盘，不重新采样。
    out16 = os.path.join(out_dir, name + ".png")
    os.makedirs(os.path.dirname(out16), exist_ok=True)
    with open(out16, "wb") as f:
        f.write(raw)
    img = Image.open(out16).convert("RGBA")
    if img.size != (16, 16):
        raise SystemExit("%s 不是 16x16：%s" % (name, img.size))
    # 16 倍最近邻：每个源像素变成 16x16 的方块，抠图时看得清边界。
    out256 = os.path.join(out_dir, "x16", name + ".png")
    os.makedirs(os.path.dirname(out256), exist_ok=True)
    img.resize((256, 256), Image.Resampling.NEAREST).save(out256)
    return img


def checkerboard(size, cell=16, dark=(58, 56, 54), light=(74, 72, 70)):
    board = Image.new("RGBA", (size, size), dark + (255,))
    draw = ImageDraw.Draw(board)
    for y in range(0, size, cell):
        for x in range(0, size, cell):
            if ((x // cell) + (y // cell)) % 2:
                draw.rectangle([x, y, x + cell - 1, y + cell - 1], fill=light + (255,))
    return board


def sheet(images):
    scale = 8
    gap = 8
    label_h = 18
    cell = 16 * scale
    width = len(images) * cell + (len(images) - 1) * gap
    out = Image.new("RGBA", (width, cell + label_h), (46, 44, 42, 255))
    draw = ImageDraw.Draw(out)
    for i, (name, img) in enumerate(images):
        x = i * (cell + gap)
        bg = checkerboard(cell)
        bg.alpha_composite(img.resize((cell, cell), Image.Resampling.NEAREST))
        out.alpha_composite(bg, (x, 0))
        draw.text((x + 2, cell + 3), name, fill=(232, 217, 184, 255))
    return out


def main():
    jar = find_jar()
    print("source:", jar)
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(CUTOUTS, exist_ok=True)

    images = []
    for name, label in ITEMS:
        img = extract(jar, name, OUT)
        images.append((name, img))
        print("ok %-12s %s  ->  %s" % (name, label, os.path.join(OUT, name + ".png")))

    for name, label in REFERENCE:
        ref_dir = os.path.join(OUT, "reference")
        extract(jar, name, ref_dir)
        print("ok %-12s %s（参考，不用抠）" % (name, label))

    sheet(images).save(os.path.join(OUT, "sheet_x8.png"))
    print("sheet:", os.path.join(OUT, "sheet_x8.png"))
    print("cutouts:", CUTOUTS)


if __name__ == "__main__":
    main()
