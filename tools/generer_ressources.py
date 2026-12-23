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

img = vide(); d = ImageDraw.Draw(img)
d.polygon([(8, 14), (2, 8), (2, 4), (5, 2), (8, 5), (11, 2), (14, 4), (14, 8)], fill=(235, 70, 150, 255), outline=(90, 15, 70, 255))
d.polygon([(8, 5), (9, 7), (12, 8), (9, 9), (8, 12), (7, 9), (4, 8), (7, 7)], fill=(255, 235, 140, 255))
d.point((5, 4), fill=(255, 255, 255, 255))
sauver(img, A / "textures/item/coeur_etoile.png")

# Armure portée
for couche in (1, 2):
    sauver(bruit(64, 32, (215, 160, 40)), A / f"textures/models/armor/lion_layer_{couche}.png")

# Minerai
m = bruit(16, 16, (45, 40, 50))
for _ in range(14):
    x, y = rnd.randint(1, 14), rnd.randint(1, 14)
    m.putpixel((x, y), (150, 200, 255, 255)); m.putpixel((x - 1, y), (100, 120, 220, 255))
sauver(m, A / "textures/block/minerai_meteorite.png")

# Modèles
img = vide(); d = ImageDraw.Draw(img)
d.line([(3, 0), (7, 5)], fill=(200, 208, 228, 255)); d.line([(12, 0), (8, 5)], fill=(200, 208, 228, 255))
d.ellipse([3, 4, 12, 14], fill=(38, 50, 105, 255), outline=(200, 208, 228, 255))
d.polygon([(8, 6), (10, 9), (8, 12), (6, 9)], fill=(255, 168, 40, 255))
d.point((7, 8), fill=(255, 250, 220, 255))
sauver(img, A / "textures/item/medaillon_lion.png")

objets = ["coeur_etoile", "medaillon_lion", "metal_meteorite", "eclat_gardien", "rune_feu", "rune_givre", "appel_etoile",
          "casque_lion", "plastron_lion", "jambieres_lion", "bottes_lion"]
for n in objets:
    ecrire(A / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"modkatana:item/{n}"}})
ecrire(A / "models/block/minerai_meteorite.json",
       {"parent": "minecraft:block/cube_all", "textures": {"all": "modkatana:block/minerai_meteorite"}})
ecrire(A / "models/item/minerai_meteorite.json", {"parent": "modkatana:block/minerai_meteorite"})
ecrire(A / "blockstates/minerai_meteorite.json", {"variants": {"": {"model": "modkatana:block/minerai_meteorite"}}})

noms = {"item.modkatana.coeur_etoile": "Cœur d'étoile", "item.modkatana.metal_meteorite": "Métal de météorite", "item.modkatana.medaillon_lion": "Médaillon du Lion", "item.modkatana.sceau_epreuve": "Sceau d'épreuve", "key.modkatana.medaillon": "Activer le médaillon", "item.modkatana.eclat_gardien": "Éclat de gardien",
        "item.modkatana.rune_feu": "Rune de feu", "item.modkatana.rune_givre": "Rune de givre",
        "item.modkatana.appel_etoile": "Appel de l'étoile", "item.modkatana.boussole_stellaire": "Boussole stellaire", "item.modkatana.boussole_forge": "Boussole de la forge", "item.modkatana.katana_meteorite": "Katana météorique",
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
forme("boussole_stellaire", [" M ", "MRM", " M "], {"M": "minecraft:iron_ingot", "R": M})
forme("appel_etoile", [" I ", "IDI", " I "], {"I": "minecraft:iron_ingot", "D": "minecraft:diamond"})
forme("sceau_epreuve", ["GMG", " G "], {"G": "minecraft:gold_ingot", "M": M})
forme("medaillon_lion", [" G ", "GMG", " G "], {"G": "minecraft:gold_ingot", "M": M})
forme("casque_lion", ["MMM", "M M"], {"M": M})
forme("plastron_lion", ["M M", "MMM", "MMM"], {"M": M})
forme("jambieres_lion", ["MMM", "M M", "M M"], {"M": M})
forme("bottes_lion", ["M M", "M M"], {"M": M})
