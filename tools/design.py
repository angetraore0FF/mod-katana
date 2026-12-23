"""Katana, boussole, gardien et forgeron. Lancer après generer_ressources.py."""
import json, math, random
from pathlib import Path
from PIL import Image, ImageDraw

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/modkatana"
rnd = random.Random(11)
T = (0, 0, 0, 0)

def ecrire(chemin, contenu):
    chemin.write_text(json.dumps(contenu, indent=2) + "\n", encoding="utf-8")

def teinte(c, d):
    return tuple(max(0, min(255, v + d)) for v in c[:3]) + (255,)

# --- Katana 32x32 : forme traditionnelle sobre, la rareté se lit aux détails ---
def katana(acier, garde, tresse):
    img = Image.new("RGBA", (32, 32), T)
    contour = (18, 16, 20, 255)
    def px(x, y, c):
        if 0 <= x < 32 and 0 <= y < 32: img.putpixel((x, y), c)
    for i in range(19):  # lame fine, légèrement courbe
        x = 12 + i
        y = 19 - i - round(math.sin(i / 18 * math.pi) * 1.4)
        px(x - 1, y, contour); px(x, y, teinte(acier, -55)); px(x + 1, y, acier)
        px(x + 1, y + 1, contour)
        suivant = 19 - (i + 1) - round(math.sin((i + 1) / 18 * math.pi) * 1.4)
        if i < 18 and y - suivant > 1:  # comble le saut de la courbe
            px(x + 1, y - 1, acier); px(x, y - 1, teinte(acier, -55))
    px(31, 1, acier)
    px(11, 20, garde); px(12, 20, teinte(garde, 30))  # bague
    for x, y in [(9, 19), (10, 19), (9, 20), (10, 20), (10, 21), (11, 21), (11, 22), (12, 22), (12, 21)]:
        px(x, y, garde)  # petite garde ronde
    for i in range(9):  # longue poignée tressée
        x, y = 9 - i, 22 + i
        px(x, y, contour); px(x + 1, y, tresse if i % 3 else (215, 205, 180, 255)); px(x + 1, y + 1, contour)
    px(0, 31, garde); px(1, 31, garde)
    return img

variantes = [("katana_meteorite", (205, 212, 220, 255), (70, 62, 55, 255), (38, 36, 44, 255)),
             ("katana_rare", (185, 215, 240, 255), (130, 140, 155, 255), (28, 48, 80, 255)),
             ("katana_legendaire", (240, 228, 200, 255), (180, 140, 55, 255), (95, 22, 28, 255))]
for nom, *couleurs in variantes:
    katana(*couleurs).save(A / f"textures/item/{nom}.png")

def modele(nom):
    return {"parent": "minecraft:item/handheld", "textures": {"layer0": f"modkatana:item/{nom}"},
            "display": {
                "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 5.5, 1], "scale": [1.3, 1.3, 1]},
                "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 5.5, 1], "scale": [1.3, 1.3, 1]},
                "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.1, 4, 1], "scale": [0.9, 0.9, 0.7]},
                "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.1, 4, 1], "scale": [0.9, 0.9, 0.7]}}}

for nom, *_ in variantes[1:]:
    ecrire(A / f"models/item/{nom}.json", modele(nom))
base = modele("katana_meteorite")
base["overrides"] = [{"predicate": {"modkatana:rarete": 0.5}, "model": "modkatana:item/katana_rare"},
                     {"predicate": {"modkatana:rarete": 1.0}, "model": "modkatana:item/katana_legendaire"}]
ecrire(A / "models/item/katana_meteorite.json", base)

# --- Boussoles : 32 orientations x 4 niveaux d'éclat ---
def boussole_image(i, niveau, aiguille, fond, lumiere):
    img = Image.new("RGBA", (16, 16), T); d = ImageDraw.Draw(img)
    f = tuple(int(a + (b - a) * niveau / 3) for a, b in zip(fond, lumiere))
    d.ellipse([1, 1, 14, 14], fill=f + (255,), outline=teinte((200, 165, 70), niveau * 25))
    for p in [(4, 4), (11, 5), (5, 11), (10, 11)][:niveau + 1]:
        d.point(p, fill=(255, 255, 255, 255))
    a = (i - 16) * math.tau / 32
    bout = (7.5 + math.sin(a) * 5, 7.5 - math.cos(a) * 5)
    d.line([(7.5, 7.5), bout], fill=aiguille + (255,), width=2)
    d.point((round(bout[0]), round(bout[1])), fill=(255, 255, 255, 255))
    d.point((7, 7), fill=(255, 255, 255, 255))
    if niveau >= 2:  # étincelles autour du cadran
        for p in [(1, 1), (14, 1), (1, 14), (14, 14)] + ([(7, 0), (0, 7), (15, 8), (8, 15)] if niveau == 3 else []):
            d.point(p, fill=(255, 245, 180, 255))
    return img

def modele_plat(texture):
    return {"parent": "minecraft:item/generated", "textures": {"layer0": f"modkatana:item/{texture}"}}

for nom, aiguille, fond, lumiere in [("boussole_stellaire", (255, 210, 60), (35, 30, 60), (170, 70, 230)),
                                     ("boussole_forge", (255, 120, 40), (45, 30, 30), (60, 170, 220))]:
    overrides = []
    for niveau in range(4):
        for i in range(32):
            t = f"{nom}_{niveau}_{i:02d}"
            boussole_image(i, niveau, aiguille, fond, lumiere).save(A / f"textures/item/{t}.png")
            ecrire(A / f"models/item/{t}.json", modele_plat(t))
        for k in range(33):
            overrides.append({"predicate": {"modkatana:proximite": [0.0, 0.3, 0.6, 0.9][niveau],
                                            "modkatana:angle": 0.0 if k == 0 else (2 * k - 1) / 64},
                              "model": f"modkatana:item/{nom}_{niveau}_{(16 + k) % 32:02d}"})
    principal = modele_plat(f"{nom}_0_16")
    principal["overrides"] = overrides
    ecrire(A / f"models/item/{nom}.json", principal)

# --- Médaillon du Lion 32x32, animé : la gemme et l'éclair pulsent ---
def medaillon(phase):
    img = Image.new("RGBA", (32, 32), T); d = ImageDraw.Draw(img)
    pulse = (1 - math.cos(phase * math.tau)) / 2
    # chaîne et anneau
    for x, y in [(8, 0), (10, 2), (12, 4), (23, 0), (21, 2), (19, 4)]:
        d.ellipse([x - 1, y, x + 1, y + 2], outline=(200, 208, 228, 255))
    d.ellipse([13, 4, 18, 9], outline=(240, 190, 70, 255), width=2)
    # crinière en rayons d'or
    for i in range(12):
        a = i * math.tau / 12
        pointe = (15.5 + math.sin(a) * 12.5, 19 - math.cos(a) * 12.5)
        base = [(15.5 + math.sin(a + k) * 8, 19 - math.cos(a + k) * 8) for k in (-0.3, 0.3)]
        d.polygon([pointe] + base, fill=(245, 185, 55, 255) if i % 2 else (190, 125, 35, 255))
    d.ellipse([6, 10, 25, 28], fill=(215, 222, 240, 255), outline=(90, 95, 130, 255))
    d.ellipse([8, 12, 23, 26], fill=(20, 32, 85, 255), outline=(245, 185, 55, 255))
    # gemme et éclair
    bleu = (int(70 + 120 * pulse), int(170 + 80 * pulse), 255, 255)
    d.polygon([(17, 13), (11, 20), (15, 20), (13, 26), (21, 17), (16, 17), (19, 13)], fill=bleu,
              outline=(30, 90, 200, 255))
    d.line([(17, 14), (13, 19)], fill=(255, 255, 255, 255))
    if pulse > 0.6:
        for p in [(4, 13), (27, 24), (26, 11), (5, 27)]:
            d.point(p, fill=(150, 220, 255, 255))
    return img

bande = Image.new("RGBA", (32, 32 * 8), T)
for i in range(8):
    bande.paste(medaillon(i / 8), (0, 32 * i))
bande.save(A / "textures/item/medaillon_lion.png")
ecrire(A / "textures/item/medaillon_lion.png.mcmeta", {"animation": {"frametime": 4, "interpolate": True}})

# --- Personnages 128x128 ---
def boite(img, u, v, l, h, p, couleur, grain=10):
    """Peint les six faces d'un cube ; renvoie le coin de la face avant."""
    faces = [(u + p, v, l, p, 18), (u + p + l, v, l, p, -30), (u, v + p, p, h, -14),
             (u + p, v + p, l, h, 0), (u + p + l, v + p, p, h, -14), (u + 2 * p + l, v + p, l, h, -22)]
    for x0, y0, w, t, ombre in faces:
        for x in range(w):
            for y in range(t):
                img.putpixel((x0 + x, y0 + y), teinte(couleur, ombre + rnd.randint(-grain, grain)))
    return u + p, v + p

# Gardien : golem de roche noire fendu de violet
ROC, ROC2, VIOLET, CLAIR = (34, 58, 92), (52, 90, 122), (255, 120, 30), (255, 225, 90)
OR, POURPRE, TURQUOISE = (232, 180, 50), (150, 30, 70), (40, 210, 200)
g = Image.new("RGBA", (128, 128), T); lueur = Image.new("RGBA", (128, 128), T)
def briller(x, y, c=VIOLET):
    g.putpixel((x, y), c + (255,)); lueur.putpixel((x, y), c + (255,))

tx, ty = boite(g, 0, 0, 8, 8, 8, ROC)
for x in [1, 2, 5, 6]: briller(tx + x, ty + 3, CLAIR)
for x in [1, 6]: briller(tx + x, ty + 4)
for x, y in [(2, 6), (3, 5), (4, 6), (5, 5)]: briller(tx + x, ty + y)
bx, by = boite(g, 16, 16, 8, 12, 4, ROC)
for x, y in [(1, 0), (2, 1), (2, 2), (6, 0), (5, 1), (4, 7), (4, 8), (3, 9), (3, 10), (6, 9), (1, 7)]: briller(bx + x, by + y)
for u, v in [(40, 16), (0, 16)]:
    fx, fy = boite(g, u, v, 4, 12, 4, ROC)
    for x, y in [(1, 2), (2, 3), (2, 4), (1, 8), (1, 9), (2, 10)]: briller(fx + x, fy + y)
boite(g, 0, 64, 2, 7, 2, OR)
for u, v, l, h, p in [(16, 64, 4, 4, 2), (32, 64, 2, 7, 2)]:
    boite(g, u, v, l, h, p, TURQUOISE, 30)
    lueur.paste(g.crop((u, v, u + 2 * (l + p), v + p + h)), (u, v))
for u in (0, 32):
    fx, fy = boite(g, u, 80, 7, 5, 6, POURPRE)
    for x in range(7): g.putpixel((fx + x, fy), OR + (255,))
    for x in range(1, 6): briller(fx + x, fy + 4)
# pointes, mâchoire, poings, roche du dos, genoux et éclats en orbite
def luire(u, v, l, h, p):
    zone = (u, v, u + 2 * (l + p), v + p + h)
    lueur.paste(g.crop(zone), (u, v))
boite(g, 0, 92, 2, 4, 2, OR, 20); luire(0, 92, 2, 4, 2)
jx, jy = boite(g, 12, 92, 8, 3, 2, ROC2)
for x in range(0, 8, 2): briller(jx + x, jy, CLAIR)
for u in (0, 24):
    fx, fy = boite(g, u, 100, 6, 5, 6, POURPRE, 16)
    for x, y in [(1, 1), (2, 2), (2, 3), (4, 2), (4, 3), (5, 4)]: briller(fx + x, fy + y)
boite(g, 48, 100, 10, 8, 3, ROC2, 16)
for x, y in [(3, 1), (4, 2), (4, 3), (5, 4), (6, 5), (6, 6)]: briller(48 + 16 + x, 103 + y)
boite(g, 96, 100, 5, 4, 2, OR, 16); briller(100, 103); briller(100, 104)
boite(g, 80, 92, 2, 5, 2, TURQUOISE, 35); luire(80, 92, 2, 5, 2)
g.save(A / "textures/entity/gardien.png"); lueur.save(A / "textures/entity/gardien_lueur.png")

# Forgeron : tunique, tablier de cuir, barbe blanche et marteau
PEAU, TUNIQUE, CUIR, BARBE, FER = (150, 100, 70), (55, 65, 95), (125, 80, 45), (220, 220, 225), (130, 135, 150)
f = Image.new("RGBA", (128, 128), T); d = ImageDraw.Draw(f)
tx, ty = boite(f, 0, 0, 8, 8, 8, PEAU, 5)
d.rectangle([8, 0, 15, 7], fill=BARBE + (255,))           # dessus du crâne
d.rectangle([0, 8, 31, 9], fill=(170, 40, 35, 255))       # bandeau
d.line([(tx + 1, ty + 3), (tx + 2, ty + 3)], fill=BARBE + (255,))
d.line([(tx + 5, ty + 3), (tx + 6, ty + 3)], fill=BARBE + (255,))
for x in [2, 5]: f.putpixel((tx + x, ty + 4), (30, 20, 15, 255))
bx, by = boite(f, 16, 16, 8, 12, 4, TUNIQUE)
d.line([(bx, by + 8), (bx + 7, by + 8)], fill=(70, 45, 25, 255))
for u, v in [(40, 16), (0, 16)]:
    boite(f, u, v, 4, 12, 4, TUNIQUE if u else (60, 50, 45))
d.rectangle([40, 26, 55, 31], fill=PEAU + (255,))          # avant-bras nus
boite(f, 0, 64, 6, 6, 2, BARBE, 18)
boite(f, 24, 64, 4, 3, 4, BARBE, 18)
ax, ay = boite(f, 48, 64, 8, 12, 1, CUIR)
d.rectangle([ax + 2, ay + 6, ax + 5, ay + 9], outline=(80, 50, 30, 255))
boite(f, 0, 80, 1, 1, 10, (100, 70, 40))
boite(f, 24, 80, 4, 4, 4, FER)
f.save(A / "textures/entity/forgeron.png")
