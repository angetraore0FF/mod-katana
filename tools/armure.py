"""Armure du Lion : formes, textures, icônes et Modèle Java. Source unique des pièces en relief."""
import math, random, sys
from pathlib import Path
from PIL import Image, ImageDraw

RACINE = Path(__file__).resolve().parent.parent
A = RACINE / "src/main/resources/assets/modkatana/textures"
rnd = random.Random(5)
NUIT, ARGENT, AMBRE, CRIN = (38, 50, 105), (200, 208, 228), (255, 168, 40), (150, 90, 50)
T = (0, 0, 0, 0)

def teinte(c, d):
    return tuple(max(0, min(255, v + d)) for v in c[:3]) + (255,)

# partie, nom, matière, x, y, z, l, h, p, pivot, angle
HAUT = [
    ("head", "crete", ARGENT, -1, -11, -4, 2, 3, 8, (0, 0, 0), 0),
    ("head", "gemme_front", AMBRE, -1, -9, -5.6, 2, 2, 1, (0, 0, 0), 0),
    ("head", "criniere", CRIN, -5, -7, 3.6, 10, 10, 2, (0, 0, 0), 0),
    ("head", "aile_d", ARGENT, -1, -7, -1, 1, 7, 3, (-5, -5, 0), -0.55),
    ("head", "aile_g", ARGENT, 0, -7, -1, 1, 7, 3, (5, -5, 0), 0.55),
    ("body", "col", ARGENT, -5, -1, -3.6, 10, 2, 1, (0, 0, 0), 0),
    ("body", "gemme", AMBRE, -1.5, 2.5, -3.6, 3, 3, 1, (0, 0, 0), 0),
    ("right_arm", "epaule", ARGENT, -5, -4, -3, 7, 4, 6, (0, 0, 0), 0),
    ("right_arm", "pointe", NUIT, -1, -5, -2, 2, 5, 4, (-4, -2, 0), -0.6),
    ("left_arm", "epaule", ARGENT, -2, -4, -3, 7, 4, 6, (0, 0, 0), 0),
    ("left_arm", "pointe", NUIT, -1, -5, -2, 2, 5, 4, (4, -2, 0), 0.6),
    ("right_leg", "aileron", ARGENT, -4, 6, -0.5, 1, 4, 3, (0, 0, 0), 0),
    ("left_leg", "aileron", ARGENT, 3, 6, -0.5, 1, 4, 3, (0, 0, 0), 0),
]
BAS = [
    ("body", "pan_avant", ARGENT, -2, 10, -3.4, 4, 6, 1, (0, 0, 0), 0),
    ("body", "pan_d", NUIT, -1, 0, -2.5, 2, 6, 5, (-4, 10, 0), 0.2),
    ("body", "pan_g", NUIT, -1, 0, -2.5, 2, 6, 5, (4, 10, 0), -0.2),
    ("right_leg", "genou", AMBRE, -1.5, 4, -3.2, 3, 3, 1, (0, 0, 0), 0),
    ("left_leg", "genou", AMBRE, -1.5, 4, -3.2, 3, 3, 1, (0, 0, 0), 0),
]

def placer(pieces):
    """Range les dépliés des cubes à partir de la ligne 32 d'une texture 128x128."""
    u, v, ligne, sortie = 0, 32, 0, []
    for piece in pieces:
        l, h, p = piece[6:9]
        largeur, hauteur = 2 * (l + p), p + h
        if u + largeur > 128:
            u, v, ligne = 0, v + ligne, 0
        sortie.append((piece, u, v))
        u, ligne = u + largeur, max(ligne, hauteur)
    assert v + ligne <= 128
    return sortie

def faces(u, v, l, h, p):
    return {"haut": (u + p, v, l, p), "bas": (u + p + l, v, l, p), "droite": (u, v + p, p, h),
            "avant": (u + p, v + p, l, h), "gauche": (u + p + l, v + p, p, h), "arriere": (u + 2 * p + l, v + p, l, h)}

OMBRE = {"haut": 28, "bas": -34, "droite": -14, "avant": 0, "gauche": -14, "arriere": -22}

def peindre(img, rect, couleur, ombre, lignes=None, lisere=ARGENT):
    """Plaque avec liseré ; lignes=(début, fin) limite la hauteur peinte."""
    x0, y0, l, h = rect
    a, b = lignes or (0, h)
    for x in range(l):
        for y in range(a, b):
            bord = y in (a, b - 1) and l > 2 and b - a > 2
            base = lisere if bord else couleur
            d = ombre + rnd.randint(-6, 6) + int(16 - 32 * (y - a) / max(1, b - a - 1))
            img.putpixel((x0 + x, y0 + y), teinte(base, d))

def texture(pieces, haut):
    img = Image.new("RGBA", (128, 128), T)
    d = ImageDraw.Draw(img)
    if haut:
        for nom, r in faces(0, 0, 8, 8, 8).items():  # casque ouvert sur le visage
            if nom != "bas": peindre(img, r, NUIT, OMBRE[nom])
        d.rectangle([9, 11, 14, 15], fill=T)
        d.line([(8, 8), (15, 8)], fill=teinte(ARGENT, 0))
        for nom, r in faces(16, 16, 8, 12, 4).items():
            peindre(img, r, NUIT, OMBRE[nom])
        # constellation du Lion sur le dos, plastron en V devant
        etoiles = [(33, 29), (35, 27), (37, 22), (35, 21), (33, 23), (38, 30)]
        d.line(etoiles, fill=(120, 140, 210, 255))
        for e in etoiles: d.point(e, fill=teinte(AMBRE, 40))
        d.line([(20, 21), (23, 27), (24, 27), (27, 21)], fill=teinte(ARGENT, 10))
        for nom, r in faces(40, 16, 4, 12, 4).items():
            if nom == "haut": peindre(img, r, ARGENT, OMBRE[nom])
            elif nom != "bas":
                peindre(img, r, NUIT, OMBRE[nom], (0, 4))
                peindre(img, r, ARGENT, OMBRE[nom], (7, 11), AMBRE)
        for nom, r in faces(0, 16, 4, 12, 4).items():  # bottes
            if nom == "bas": peindre(img, r, NUIT, OMBRE[nom])
            elif nom != "haut": peindre(img, r, ARGENT, OMBRE[nom], (6, 12), AMBRE)
    else:
        for nom, r in faces(16, 16, 8, 12, 4).items():  # ceinture
            if nom not in ("haut", "bas"): peindre(img, r, ARGENT, OMBRE[nom], (8, 12), AMBRE)
        for nom, r in faces(0, 16, 4, 12, 4).items():  # cuisses
            if nom not in ("haut", "bas"): peindre(img, r, NUIT, OMBRE[nom], (0, 9))
    for piece, u, v in placer(pieces):
        matiere, (l, h, p) = piece[2], piece[6:9]
        for nom, r in faces(u, v, l, h, p).items():
            peindre(img, r, matiere, OMBRE[nom], lisere=ARGENT if matiere == NUIT else teinte(matiere, 45))
        if matiere == CRIN:  # mèches
            for x in range(u, u + 2 * (l + p), 2):
                d.line([(x, v + p + 2), (x, v + p + h - 1)], fill=teinte(CRIN, -40))
        if matiere == AMBRE:
            d.point((u + p, v + p), fill=(255, 250, 220, 255))
    return img

haut, bas = texture(HAUT, True), texture(BAS, False)
(A / "entity").mkdir(exist_ok=True)
haut.save(A / "entity/armure_lion.png"); bas.save(A / "entity/armure_lion_bas.png")

# --- Modèle Java ---
def java(pieces, nom, gonflement):
    lignes = [f"    private static LayerDefinition {nom}() {{",
              f"        MeshDefinition maille = HumanoidModel.createMesh(new CubeDeformation({gonflement}F), 0.0F);",
              "        PartDefinition racine = maille.getRoot();"]
    for (partie, n, _, x, y, z, l, h, p, piv, angle), u, v in placer(pieces):
        lignes.append(f'        boite(racine.getChild("{partie}"), "{n}", {u}, {v}, {x}F, {y}F, {z}F, {l}, {h}, {p}, '
                      f"PartPose.offsetAndRotation({piv[0]}F, {piv[1]}F, {piv[2]}F, 0.0F, 0.0F, {angle}F));")
    lignes += ["        return LayerDefinition.create(maille, 128, 128);", "    }"]
    return "\n".join(lignes)

code = '''// Généré par tools/armure.py : modifier le script, pas ce fichier.
package fr.ange.modkatana.client;

import fr.ange.modkatana.ModContent;
import fr.ange.modkatana.ModKatana;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

public class Armure {
    private static final ModelLayerLocation HAUT = new ModelLayerLocation(ModKatana.id("armure_lion"), "haut");
    private static final ModelLayerLocation BAS = new ModelLayerLocation(ModKatana.id("armure_lion"), "bas");
    private static final ResourceLocation TEXTURE_HAUT = ModKatana.id("textures/entity/armure_lion.png");
    private static final ResourceLocation TEXTURE_BAS = ModKatana.id("textures/entity/armure_lion_bas.png");

    private static HumanoidModel<LivingEntity> modeleHaut;
    private static HumanoidModel<LivingEntity> modeleBas;

    public static void register() {
        EntityModelLayerRegistry.registerModelLayer(HAUT, Armure::haut);
        EntityModelLayerRegistry.registerModelLayer(BAS, Armure::bas);

        ArmorRenderer.register((pose, tampons, pile, entite, emplacement, lumiere, porteur) -> {
            if (modeleHaut == null) {
                modeleHaut = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(HAUT));
                modeleBas = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(BAS));
            }
            boolean bas = emplacement == EquipmentSlot.LEGS;
            HumanoidModel<LivingEntity> modele = bas ? modeleBas : modeleHaut;
            porteur.copyPropertiesTo(modele);
            modele.setAllVisible(false);
            modele.head.visible = emplacement == EquipmentSlot.HEAD;
            modele.body.visible = emplacement == EquipmentSlot.CHEST || bas;
            modele.rightArm.visible = modele.leftArm.visible = emplacement == EquipmentSlot.CHEST;
            modele.rightLeg.visible = modele.leftLeg.visible = bas || emplacement == EquipmentSlot.FEET;
            ArmorRenderer.renderPart(pose, tampons, lumiere, pile, modele, bas ? TEXTURE_BAS : TEXTURE_HAUT);
        }, ModContent.CASQUE, ModContent.PLASTRON, ModContent.JAMBIERES, ModContent.BOTTES);
    }

    private static void boite(PartDefinition parent, String nom, int u, int v,
            float x, float y, float z, int l, int h, int p, PartPose pose) {
        parent.addOrReplaceChild(nom, CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, l, h, p), pose);
    }

''' + java(HAUT, "haut", 0.8) + "\n\n" + java(BAS, "bas", 0.45) + "\n}\n"
(RACINE / "src/main/java/fr/ange/modkatana/client/Armure.java").write_text(code, encoding="utf-8")

# --- Icônes d'inventaire ---
def icone(nom, rects, gemme):
    img = Image.new("RGBA", (16, 16), T); d = ImageDraw.Draw(img)
    for r, c in rects:
        d.rectangle(r, fill=teinte(c, 0), outline=teinte(c, -70))
    d.point(gemme, fill=teinte(AMBRE, 0))
    img.save(A / f"item/{nom}.png")

icone("casque_lion", [([3, 4, 12, 9], NUIT), ([3, 9, 5, 13], NUIT), ([10, 9, 12, 13], NUIT), ([1, 1, 3, 7], ARGENT), ([12, 1, 14, 7], ARGENT), ([7, 1, 8, 5], ARGENT)], (7, 6))
icone("plastron_lion", [([4, 4, 11, 14], NUIT), ([0, 2, 5, 6], ARGENT), ([10, 2, 15, 6], ARGENT), ([5, 3, 10, 5], ARGENT)], (8, 8))
icone("jambieres_lion", [([3, 2, 12, 5], ARGENT), ([3, 5, 6, 14], NUIT), ([9, 5, 12, 14], NUIT), ([7, 5, 8, 10], ARGENT)], (4, 9))
icone("bottes_lion", [([2, 6, 6, 13], ARGENT), ([9, 6, 13, 13], ARGENT), ([1, 7, 2, 10], NUIT), ([13, 7, 14, 10], NUIT)], (4, 6))

# --- Aperçu de face ---
def apercu(chemin):
    E = 16
    toile = Image.new("RGBA", (26 * E, 40 * E), (120, 120, 125, 255))
    ox, oy = 13 * E, 12 * E
    pivots = {"head": (0, 0), "body": (0, 0), "right_arm": (-5, 2), "left_arm": (5, 2), "right_leg": (-1.9, 12), "left_leg": (1.9, 12)}
    cubes = []  # profondeur, image, partie, x, y, l, h, pivot local, angle
    base = [("head", 0, 0, -4, -8, -4, 8, 8, 8), ("body", 16, 16, -4, 0, -2, 8, 12, 4), ("right_arm", 40, 16, -3, -2, -2, 4, 12, 4),
            ("left_arm", 40, 16, -1, -2, -2, 4, 12, 4), ("right_leg", 0, 16, -2, 0, -2, 4, 12, 4), ("left_leg", 0, 16, -2, 0, -2, 4, 12, 4)]
    for img, pieces, g in [(haut, HAUT, 0.8), (bas, BAS, 0.45)]:
        for partie, u, v, x, y, z, l, h, p in base:
            av = img.crop((u + p, v + p, u + p + l, v + p + h))
            cubes.append((z - g, av, partie, x - g, y - g, l + 2 * g, h + 2 * g, (0, 0), 0))
        for (partie, _, _, x, y, z, l, h, p, piv, angle), u, v in placer(pieces):
            av = img.crop((u + p, v + p, u + p + l, v + p + h))
            cubes.append((z, av, partie, x, y, l, h, piv[:2], angle))
    # corps témoin derrière l'armure
    d = ImageDraw.Draw(toile)
    for partie, u, v, x, y, z, l, h, p in base:
        px, py = pivots[partie]
        d.rectangle([ox + (px + x) * E, oy + (py + y) * E, ox + (px + x + l) * E, oy + (py + y + h) * E], fill=(165, 120, 90, 255))
    d.rectangle([ox - 2 * E, oy - 5 * E, ox - E, oy - 4 * E], fill=(40, 30, 25, 255))
    d.rectangle([ox + E, oy - 5 * E, ox + 2 * E, oy - 4 * E], fill=(40, 30, 25, 255))
    for _, av, partie, x, y, l, h, piv, angle in sorted(cubes, key=lambda c: -c[0]):
        couche = Image.new("RGBA", toile.size, T)
        px, py = ox + (pivots[partie][0] + piv[0]) * E, oy + (pivots[partie][1] + piv[1]) * E
        couche.alpha_composite(av.resize((round(l * E), round(h * E)), 0), (round(px + x * E), round(py + y * E)))
        if angle:
            couche = couche.rotate(-math.degrees(angle), 0, center=(px, py))
        toile.alpha_composite(couche)
    toile.save(chemin)

if len(sys.argv) > 1:
    apercu(sys.argv[1])
