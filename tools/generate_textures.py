
import os, random
from PIL import Image, ImageDraw

BASE = os.path.join("src", "main", "resources", "assets", "forgecraft", "textures")
ITEM = os.path.join(BASE, "item")
BLOCK = os.path.join(BASE, "block")
ENTITY = os.path.join(BASE, "entity")
for d in (ITEM, BLOCK, ENTITY):
    os.makedirs(d, exist_ok=True)

T = (0, 0, 0, 0)

def new():
    return Image.new("RGBA", (16, 16), T)

def save(img, folder, name):
    img.save(os.path.join(folder, name + ".png"))

def rect(d, x0, y0, x1, y1, c):
    d.rectangle([x0, y0, x1 - 1, y1 - 1], fill=c)

def line(d, x0, y0, x1, y1, c, width=1):
    d.line([x0, y0, x1, y1], fill=c, width=width)

def ingot(body, light, dark, accent=None):
    img = new(); d = ImageDraw.Draw(img)
    d.polygon([(3, 10), (5, 6), (12, 6), (13, 10), (11, 13), (4, 13)], fill=body)
    d.line([(5, 6), (12, 6)], fill=light)
    d.line([(3, 10), (4, 13), (11, 13), (13, 10)], fill=dark)
    if accent:
        d.line([(6, 8), (11, 8)], fill=accent)
    return img

def dust(colors, seed, glow=None):
    img = new(); d = ImageDraw.Draw(img); rnd = random.Random(seed)
    for i in range(26):
        x = rnd.randint(3, 12); y = rnd.randint(7, 13)
        c = colors[rnd.randrange(len(colors))]
        d.point((x, y), fill=c)
        if rnd.random() < 0.5:
            d.point((x + 1, y), fill=c)
    for i in range(5):
        x = rnd.randint(5, 10); y = rnd.randint(5, 7)
        d.point((x, y), fill=colors[-1])
    if glow:
        for (x, y) in [(4, 11), (8, 6), (12, 10), (6, 13)]:
            d.point((x, y), fill=glow)
    return img

def bottle(liquid, glass=(210, 225, 235, 255), cork=(120, 88, 56, 255)):
    img = new(); d = ImageDraw.Draw(img)
    rect(d, 7, 2, 9, 3, cork)
    rect(d, 7, 3, 9, 5, glass)
    rect(d, 5, 5, 11, 14, glass)
    rect(d, 6, 7, 10, 13, liquid)
    rect(d, 6, 5, 10, 6, (255, 255, 255, 90))
    d.point((6, 8), fill=(255, 255, 255, 160))
    return img

def crystal():
    img = new(); d = ImageDraw.Draw(img)
    d.polygon([(8, 2), (12, 8), (8, 14), (4, 8)], fill=(188, 210, 255, 255))
    d.polygon([(8, 2), (10, 8), (8, 14)], fill=(235, 245, 255, 255))
    d.line([(4, 8), (12, 8)], fill=(140, 160, 225, 255))
    d.point((8, 6), fill=(255, 255, 255, 255))
    return img

def scrap():
    img = new(); d = ImageDraw.Draw(img); rnd = random.Random(7)
    for i in range(7):
        x = rnd.randint(2, 11); y = rnd.randint(4, 12)
        w = rnd.randint(2, 4); h = rnd.randint(1, 3)
        rect(d, x, y, x + w, y + h, (128, 128, 132, 255) if i % 2 else (96, 96, 100, 255))
    return img

def sword(blade, blade_light, guard, handle, gem=None):
    img = new(); d = ImageDraw.Draw(img)
    d.line([(3, 13), (11, 5)], fill=(40, 38, 44, 255), width=4)
    d.line([(4, 12), (11, 5)], fill=blade, width=2)
    d.line([(5, 11), (11, 5)], fill=blade_light, width=1)
    d.point((12, 4), fill=(255, 255, 255, 255))
    d.line([(3, 9), (7, 13)], fill=guard, width=2)
    d.line([(2, 14), (3, 13)], fill=handle, width=2)
    if gem:
        d.point((3, 9), fill=gem)
        d.point((4, 8), fill=gem)
    return img

def axe(blade, blade_light, handle):
    img = new(); d = ImageDraw.Draw(img)
    d.line([(4, 14), (11, 3)], fill=(52, 40, 30, 255), width=2)
    d.line([(5, 13), (11, 4)], fill=handle, width=1)
    d.polygon([(11, 3), (13, 5), (12, 9), (8, 6)], fill=blade)
    d.line([(12, 4), (12, 8)], fill=blade_light)
    return img

def mace(head, head_light, handle):
    img = new(); d = ImageDraw.Draw(img)
    d.line([(6, 15), (10, 5)], fill=handle, width=2)
    d.polygon([(8, 1), (14, 3), (14, 7), (9, 8), (6, 5)], fill=head)
    d.line([(9, 2), (13, 4)], fill=head_light)
    d.point((8, 4), fill=(255, 255, 255, 255))
    return img

def hammer(head, head_light, handle):
    img = new(); d = ImageDraw.Draw(img)
    d.line([(4, 14), (10, 6)], fill=handle, width=2)
    rect(d, 8, 2, 14, 6, head)
    d.line([(8, 2), (13, 2)], fill=head_light)
    d.line([(8, 5), (13, 5)], fill=(40, 40, 44, 255))
    return img

def blade_core():
    img = new(); d = ImageDraw.Draw(img)
    d.ellipse([2, 2, 13, 13], fill=(38, 34, 40, 255), outline=(90, 84, 96, 255))
    d.line([(8, 3), (10, 8), (6, 10), (8, 13)], fill=(232, 124, 40, 255))
    d.line([(4, 6), (7, 8)], fill=(255, 190, 64, 255))
    d.line([(11, 9), (12, 12)], fill=(255, 190, 64, 255))
    return img

def clockwork():
    img = new(); d = ImageDraw.Draw(img)
    d.ellipse([2, 2, 13, 13], fill=(196, 156, 68, 255), outline=(120, 92, 40, 255))
    d.ellipse([5, 5, 10, 10], fill=(60, 52, 44, 255))
    for (x, y) in [(7, 1), (7, 14), (1, 7), (14, 7), (3, 3), (12, 12), (12, 3), (3, 12)]:
        d.point((x, y), fill=(230, 196, 110, 255))
    d.line([(8, 8), (8, 5)], fill=(240, 224, 170, 255))
    d.line([(8, 8), (10, 8)], fill=(240, 224, 170, 255))
    return img

save(ingot((168, 172, 184, 255), (216, 220, 230, 255), (96, 100, 112, 255)), ITEM, "steel_ingot")
save(ingot((96, 104, 122, 255), (150, 160, 178, 255), (54, 58, 70, 255), (196, 156, 68, 255)), ITEM, "deepstone_steel_ingot")
save(dust([(180, 82, 30, 255), (220, 120, 44, 255), (140, 60, 24, 255)], 3), ITEM, "ember_dust")
save(dust([(230, 130, 50, 255), (255, 186, 72, 255), (176, 84, 32, 255)], 11, (255, 236, 160, 255)), ITEM, "pure_ember_dust")
save(bottle((120, 84, 40, 255)), ITEM, "quench_oil")
save(bottle((142, 28, 34, 255), (220, 210, 214, 255)), ITEM, "blood_quench_vial")
save(bottle((214, 70, 48, 255), (200, 214, 222, 255)), ITEM, "dragonflame_essence")
save(crystal(), ITEM, "starfire_crystal")
save(scrap(), ITEM, "scrap_iron")
save(hammer((150, 156, 168, 255), (206, 212, 222, 255), (110, 78, 48, 255)), ITEM, "forging_hammer")
save(blade_core(), ITEM, "blade_core")
save(clockwork(), ITEM, "clockwork_of_regret")
save(sword((226, 118, 40, 255), (255, 196, 96, 255), (196, 156, 68, 255), (86, 62, 40, 255), (255, 236, 160, 255)), ITEM, "emberblade")
save(axe((88, 84, 96, 255), (140, 136, 150, 255), (72, 54, 36, 255)), ITEM, "gravekeeper")
save(mace((96, 116, 140, 255), (160, 184, 208, 255), (70, 56, 40, 255)), ITEM, "inquisitor")
save(sword((214, 218, 228, 255), (255, 255, 255, 255), (200, 200, 208, 255), (120, 96, 60, 255)), ITEM, "silver_needle")

# ---------- anvil block textures ----------
def anvil_texture(base, edge, light, rivet):
    img = Image.new("RGBA", (16, 16), base); d = ImageDraw.Draw(img)
    for y in range(16):
        shade = 0
        if y < 2: shade = 12
        elif y > 13: shade = -18
        c = tuple(max(0, min(255, base[i] + shade)) for i in range(3)) + (255,)
        d.line([(0, y), (15, y)], fill=c)
    d.line([(0, 4), (15, 4)], fill=edge)
    d.line([(0, 9), (15, 9)], fill=edge)
    d.line([(0, 10), (15, 10)], fill=light)
    for x in (2, 6, 10, 14):
        d.point((x, 12), fill=rivet)
    d.line([(0, 0), (0, 15)], fill=edge)
    d.line([(15, 0), (15, 15)], fill=edge)
    return img

anvils = {
    "crude": ((118, 114, 108), (70, 68, 64), (140, 136, 128), (90, 86, 80)),
    "steel": ((148, 158, 172), (86, 92, 106), (184, 196, 210), (208, 216, 228)),
    "dwarf": ((96, 84, 72), (58, 50, 44), (128, 112, 94), (200, 160, 72)),
    "meteoric": ((86, 80, 100), (52, 48, 64), (118, 110, 138), (180, 176, 220)),
    "dragonflame": ((112, 52, 46), (66, 30, 28), (148, 76, 62), (240, 150, 70)),
}
for name, (base, edge, light, rivet) in anvils.items():
    save(anvil_texture(base, edge, light, rivet), BLOCK, name + "_anvil")

# ---------- workshop blocks ----------
def noisy(base, edge, seed, density=0.25):
    img = Image.new("RGBA", (16, 16), base); d = ImageDraw.Draw(img); rnd = random.Random(seed)
    for i in range(26):
        x = rnd.randint(0, 15); y = rnd.randint(0, 15)
        c = tuple(max(0, min(255, base[j] + rnd.randint(-18, 18))) for j in range(3)) + (255,)
        d.point((x, y), fill=c)
    d.rectangle([0, 0, 15, 15], outline=edge)
    return img

# forge hearth: sooty stone sides, coal bed top
save(noisy((92, 86, 80), (54, 50, 46), 21), BLOCK, "forge_hearth_side")
save(noisy((58, 52, 48), (34, 30, 28), 22), BLOCK, "forge_hearth_top")
lit = noisy((96, 40, 16), (60, 24, 10), 23)
d = ImageDraw.Draw(lit)
rnd = random.Random(5)
for i in range(40):
    x = rnd.randint(1, 14); y = rnd.randint(1, 14)
    c = (255, 150 + rnd.randint(0, 80), 40, 255) if rnd.random() < 0.6 else (220, 80, 20, 255)
    d.point((x, y), fill=c)
save(lit, BLOCK, "forge_hearth_top_lit")

# bellows: wood box with leather straps and an iron nozzle
bellows_side = noisy((124, 88, 52), (78, 54, 30), 31)
d = ImageDraw.Draw(bellows_side)
for y in (4, 8, 12):
    d.line([(0, y), (15, y)], fill=(76, 50, 28, 255))
d.line([(7, 0), (7, 15)], fill=(196, 160, 90, 255))
save(bellows_side, BLOCK, "bellows_side")
bellows_top = noisy((136, 98, 58), (86, 60, 34), 32)
d = ImageDraw.Draw(bellows_top)
d.rectangle([3, 6, 12, 9], fill=(150, 150, 158, 255))
d.rectangle([3, 7, 12, 8], fill=(70, 70, 76, 255))
save(bellows_top, BLOCK, "bellows_top")
bellows_front = noisy((112, 80, 48), (70, 48, 28), 33)
d = ImageDraw.Draw(bellows_front)
d.rectangle([5, 5, 10, 10], fill=(150, 150, 158, 255))
d.rectangle([6, 6, 9, 9], fill=(40, 40, 44, 255))
save(bellows_front, BLOCK, "bellows_front")

# quench barrel: staves and iron hoops
barrel_side = noisy((104, 72, 40), (62, 42, 22), 41)
d = ImageDraw.Draw(barrel_side)
for x in (2, 6, 10, 14):
    d.line([(x, 0), (x, 15)], fill=(72, 50, 28, 255))
for y in (2, 13):
    d.line([(0, y), (15, y)], fill=(120, 120, 128, 255))
save(barrel_side, BLOCK, "quench_barrel_side")
barrel_top = noisy((52, 46, 40), (30, 26, 22), 42)
save(barrel_top, BLOCK, "quench_barrel_top")
filled = Image.new("RGBA", (16, 16), (40, 40, 44, 255))
d = ImageDraw.Draw(filled)
d.ellipse([1, 1, 14, 14], fill=(60, 92, 104, 255))
d.ellipse([3, 3, 12, 12], fill=(74, 112, 124, 255))
d.point((6, 6), fill=(150, 190, 200, 255)); d.point((10, 9), fill=(150, 190, 200, 255))
save(filled, BLOCK, "quench_barrel_top_filled")

# ---------- entity texture (player 64x64 layout) ----------
img = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
robe = (44, 48, 62, 255); robe_dark = (30, 32, 44, 255); trim = (170, 132, 60, 255)
skin = (214, 172, 138, 255); boot = (52, 40, 30, 255); brass = (206, 168, 86, 255)

def fill_box(x0, y0, x1, y1, c):
    d.rectangle([x0, y0, x1 - 1, y1 - 1], fill=c)

# head
fill_box(0, 0, 32, 16, robe_dark)
fill_box(8, 0, 16, 8, robe)          # top of head / hood
fill_box(8, 8, 16, 16, skin)         # face
fill_box(9, 10, 10, 11, (40, 30, 26, 255))  # eye
fill_box(13, 10, 14, 11, (40, 30, 26, 255))
fill_box(8, 8, 16, 9, robe_dark)     # hood brim
fill_box(7, 7, 17, 8, trim)          # brass band
# body
fill_box(16, 16, 40, 32, robe)
fill_box(16, 16, 40, 18, robe_dark)
fill_box(24, 20, 32, 22, trim)       # belt line
fill_box(27, 23, 29, 25, brass)      # clock on chest
# arms
fill_box(40, 16, 56, 32, robe)
fill_box(40, 16, 56, 18, robe_dark)
fill_box(44, 30, 52, 32, skin)
# legs
fill_box(0, 16, 16, 32, robe_dark)
fill_box(4, 30, 12, 32, boot)
# overlay layer left mostly transparent
save(img, ENTITY, "time_traveler")
print("textures written")