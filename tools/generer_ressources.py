"""Génère les textures et les fichiers JSON du mod. Relancer après modification."""
import json, random
from pathlib import Path
from PIL import Image, ImageDraw

R = Path(__file__).resolve().parent.parent / "src/main/resources"
A = R / "assets/modkatana"
D = R / "data/modkatana"
rnd = random.Random(7)

def ecrire(chemin, contenu):
    chemin.parent.mkdir(parents=True, exist_ok=True)
    chemin.write_text(json.dumps(contenu, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

def sauver(img, chemin):
    chemin.parent.mkdir(parents=True, exist_ok=True)
    img.save(chemin)

def vide(w=16, h=16):
    return Image.new("RGBA", (w, h), (0, 0, 0, 0))

def bruit(w, h, base, v=14):
    img = vide(w, h)
    for x in range(w):
        for y in range(h):
            d = rnd.randint(-v, v)
            img.putpixel((x, y), tuple(max(0, min(255, c + d)) for c in base) + (255,))
    return img

# Objets
k = vide(); d = ImageDraw.Draw(k)
d.line([(5, 10), (13, 2)], fill=(190, 215, 255, 255), width=2)
d.line([(14, 1), (14, 1)], fill=(255, 255, 255, 255))
d.line([(3, 9), (7, 13)], fill=(230, 180, 60, 255), width=1)
d.line([(1, 14), (4, 11)], fill=(70, 30, 110, 255), width=2)
sauver(k, A / "textures/item/katana_meteorite.png")

def gemme(nom, couleur, clair):
    img = vide(); d = ImageDraw.Draw(img)
    d.polygon([(8, 1), (13, 7), (10, 14), (4, 12), (2, 6)], fill=couleur, outline=(25, 20, 35, 255))
    d.line([(7, 3), (4, 7)], fill=clair)
    sauver(img, A / f"textures/item/{nom}.png")

gemme("metal_meteorite", (90, 100, 140, 255), (170, 200, 255, 255))
gemme("eclat_gardien", (140, 60, 190, 255), (230, 170, 255, 255))

for nom, c in [("rune_feu", (255, 140, 40, 255)), ("rune_givre", (120, 220, 255, 255))]:
    img = vide(); d = ImageDraw.Draw(img)
    d.rounded_rectangle([3, 1, 12, 14], 3, fill=(70, 70, 80, 255), outline=(30, 30, 35, 255))
    d.line([(8, 3), (5, 7), (10, 9), (7, 12)], fill=c)
    sauver(img, A / f"textures/item/{nom}.png")

img = vide(); d = ImageDraw.Draw(img)
d.polygon([(8, 0), (10, 6), (15, 8), (10, 10), (8, 15), (6, 10), (1, 8), (6, 6)], fill=(255, 225, 100, 255))
d.point((8, 8), fill=(255, 255, 255, 255))
sauver(img, A / "textures/item/appel_etoile.png")

OR, BORD, ROUGE = (225, 170, 45, 255), (110, 70, 15, 255), (170, 35, 30, 255)
def piece(nom, formes):
    img = vide(); d = ImageDraw.Draw(img)
    for f in formes:
        d.rectangle(f, fill=OR, outline=BORD)
    d.point((8, 6), fill=ROUGE)
    sauver(img, A / f"textures/item/{nom}.png")

piece("casque_lion", [[3, 3, 12, 8], [3, 8, 5, 12], [10, 8, 12, 12]])
piece("plastron_lion", [[1, 2, 5, 7], [10, 2, 14, 7], [4, 4, 11, 13]])
piece("jambieres_lion", [[3, 2, 12, 5], [3, 5, 6, 14], [9, 5, 12, 14]])
piece("bottes_lion", [[2, 7, 6, 13], [9, 7, 13, 13]])

# Armure portée
for couche in (1, 2):
    sauver(bruit(64, 32, (215, 160, 40)), A / f"textures/models/armor/lion_layer_{couche}.png")

# Minerai
m = bruit(16, 16, (45, 40, 50))
for _ in range(14):
    x, y = rnd.randint(1, 14), rnd.randint(1, 14)
    m.putpixel((x, y), (150, 200, 255, 255)); m.putpixel((x - 1, y), (100, 120, 220, 255))
sauver(m, A / "textures/block/minerai_meteorite.png")

# Personnages (format 64x64, visage en 8,8)
for nom, peau, corps, yeux in [("forgeron", (150, 100, 70), (80, 55, 35), (25, 15, 10, 255)),
                               ("gardien", (50, 45, 65), (35, 30, 50), (200, 120, 255, 255))]:
    img = bruit(64, 64, corps)
    img.paste(bruit(32, 16, peau, 8), (0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([9, 11, 10, 12], fill=yeux); d.rectangle([13, 11, 14, 12], fill=yeux)
    if nom == "forgeron":
        d.rectangle([10, 14, 13, 15], fill=(210, 210, 210, 255))
    sauver(img, A / f"textures/entity/{nom}.png")

# Modèles
objets = ["metal_meteorite", "eclat_gardien", "rune_feu", "rune_givre", "appel_etoile",
          "casque_lion", "plastron_lion", "jambieres_lion", "bottes_lion"]
for n in objets + ["katana_meteorite"]:
    parent = "minecraft:item/handheld" if n == "katana_meteorite" else "minecraft:item/generated"
    ecrire(A / f"models/item/{n}.json", {"parent": parent, "textures": {"layer0": f"modkatana:item/{n}"}})
ecrire(A / "models/block/minerai_meteorite.json",
       {"parent": "minecraft:block/cube_all", "textures": {"all": "modkatana:block/minerai_meteorite"}})
ecrire(A / "models/item/minerai_meteorite.json", {"parent": "modkatana:block/minerai_meteorite"})
ecrire(A / "blockstates/minerai_meteorite.json", {"variants": {"": {"model": "modkatana:block/minerai_meteorite"}}})

noms = {"item.modkatana.metal_meteorite": "Métal de météorite", "item.modkatana.eclat_gardien": "Éclat de gardien",
        "item.modkatana.rune_feu": "Rune de feu", "item.modkatana.rune_givre": "Rune de givre",
        "item.modkatana.appel_etoile": "Appel de l'étoile", "item.modkatana.katana_meteorite": "Katana météorique",
        "item.modkatana.casque_lion": "Casque du Lion", "item.modkatana.plastron_lion": "Plastron du Lion",
        "item.modkatana.jambieres_lion": "Jambières du Lion", "item.modkatana.bottes_lion": "Bottes du Lion",
        "block.modkatana.minerai_meteorite": "Minerai de météorite", "entity.modkatana.forgeron": "Forgeron des étoiles",
        "entity.modkatana.gardien": "Gardien du cratère", "itemGroup.modkatana": "Lames des Météores",
        "key.modkatana.technique": "Technique du chevalier", "category.modkatana": "Lames des Météores"}
for langue in ("fr_fr", "en_us"):
    ecrire(A / f"lang/{langue}.json", noms)

# Butin, outils et recettes
ecrire(D / "loot_table/blocks/minerai_meteorite.json", {"type": "minecraft:block", "pools": [{
    "rolls": 1, "entries": [{"type": "minecraft:item", "name": "modkatana:metal_meteorite"}]}]})
for tag in ("mineable/pickaxe", "needs_iron_tool"):
    ecrire(R / f"data/minecraft/tags/block/{tag}.json", {"replace": False, "values": ["modkatana:minerai_meteorite"]})
ecrire(R / "data/minecraft/tags/item/swords.json", {"replace": False, "values": ["modkatana:katana_meteorite"]})

M = "modkatana:metal_meteorite"
def forme(nom, motif, cles):
    ecrire(D / f"recipe/{nom}.json", {"type": "minecraft:crafting_shaped", "pattern": motif,
           "key": {k: {"item": v} for k, v in cles.items()}, "result": {"id": f"modkatana:{nom}", "count": 1}})

forme("katana_meteorite", ["  M", " M ", "S  "], {"M": M, "S": "minecraft:stick"})
forme("rune_feu", [" B ", "BMB", " B "], {"M": M, "B": "minecraft:blaze_powder"})
forme("rune_givre", [" B ", "BMB", " B "], {"M": M, "B": "minecraft:snowball"})
forme("appel_etoile", [" I ", "IDI", " I "], {"I": "minecraft:iron_ingot", "D": "minecraft:diamond"})
forme("casque_lion", ["MMM", "M M"], {"M": M})
forme("plastron_lion", ["M M", "MMM", "MMM"], {"M": M})
forme("jambieres_lion", ["MMM", "M M", "M M"], {"M": M})
forme("bottes_lion", ["M M", "M M"], {"M": M})
