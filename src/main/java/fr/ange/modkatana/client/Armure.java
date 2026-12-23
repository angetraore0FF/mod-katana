// Généré par tools/armure.py : modifier le script, pas ce fichier.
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
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.CustomModelData;

public class Armure {
    private static final ModelLayerLocation HAUT = new ModelLayerLocation(ModKatana.id("armure_lion"), "haut");
    private static final ModelLayerLocation BAS = new ModelLayerLocation(ModKatana.id("armure_lion"), "bas");
    private static final String[] GRADES = {"", "_argent", "_or"};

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
            int grade = Math.min(2, Math.max(0, pile.getOrDefault(DataComponents.CUSTOM_MODEL_DATA,
                    CustomModelData.DEFAULT).value()));
            if (!bas) {
                for (String aile : new String[] {"aile_d", "aile_g"}) {
                    modele.head.getChild(aile).yScale = grade == 2 ? 1.8F : 1.0F;
                    modele.head.getChild(aile).zScale = grade == 2 ? 1.4F : 1.0F;
                }
            }
            ArmorRenderer.renderPart(pose, tampons, lumiere, pile, modele, ModKatana.id(
                    "textures/entity/armure_lion" + (bas ? "_bas" : "") + GRADES[grade] + ".png"));
        }, ModContent.CASQUE, ModContent.PLASTRON, ModContent.JAMBIERES, ModContent.BOTTES);
    }

    private static void boite(PartDefinition parent, String nom, int u, int v,
            float x, float y, float z, int l, int h, int p, PartPose pose) {
        parent.addOrReplaceChild(nom, CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, l, h, p), pose);
    }

    private static LayerDefinition haut() {
        MeshDefinition maille = HumanoidModel.createMesh(new CubeDeformation(0.8F), 0.0F);
        PartDefinition racine = maille.getRoot();
        boite(racine.getChild("head"), "crete", 0, 32, -1F, -11F, -4F, 2, 3, 8, PartPose.offsetAndRotation(0F, 0F, 0F, 0.0F, 0.0F, 0F));
        boite(racine.getChild("head"), "gemme_front", 20, 32, -1F, -9F, -5.6F, 2, 2, 1, PartPose.offsetAndRotation(0F, 0F, 0F, 0.0F, 0.0F, 0F));
        boite(racine.getChild("head"), "criniere", 26, 32, -5F, -7F, 3.6F, 10, 10, 2, PartPose.offsetAndRotation(0F, 0F, 0F, 0.0F, 0.0F, 0F));
        boite(racine.getChild("head"), "aile_d", 50, 32, -1F, -7F, -1F, 1, 7, 3, PartPose.offsetAndRotation(-5F, -5F, 0F, 0.0F, 0.0F, -0.55F));
        boite(racine.getChild("head"), "aile_g", 58, 32, 0F, -7F, -1F, 1, 7, 3, PartPose.offsetAndRotation(5F, -5F, 0F, 0.0F, 0.0F, 0.55F));
        boite(racine.getChild("body"), "col", 66, 32, -5F, -1F, -3.6F, 10, 2, 1, PartPose.offsetAndRotation(0F, 0F, 0F, 0.0F, 0.0F, 0F));
        boite(racine.getChild("body"), "gemme", 88, 32, -1.5F, 2.5F, -3.6F, 3, 3, 1, PartPose.offsetAndRotation(0F, 0F, 0F, 0.0F, 0.0F, 0F));
        boite(racine.getChild("right_arm"), "epaule", 96, 32, -5F, -4F, -3F, 7, 4, 6, PartPose.offsetAndRotation(0F, 0F, 0F, 0.0F, 0.0F, 0F));
        boite(racine.getChild("right_arm"), "pointe", 0, 44, -1F, -5F, -2F, 2, 5, 4, PartPose.offsetAndRotation(-4F, -2F, 0F, 0.0F, 0.0F, -0.6F));
        boite(racine.getChild("left_arm"), "epaule", 12, 44, -2F, -4F, -3F, 7, 4, 6, PartPose.offsetAndRotation(0F, 0F, 0F, 0.0F, 0.0F, 0F));
        boite(racine.getChild("left_arm"), "pointe", 38, 44, -1F, -5F, -2F, 2, 5, 4, PartPose.offsetAndRotation(4F, -2F, 0F, 0.0F, 0.0F, 0.6F));
        boite(racine.getChild("right_leg"), "aileron", 50, 44, -4F, 6F, -0.5F, 1, 4, 3, PartPose.offsetAndRotation(0F, 0F, 0F, 0.0F, 0.0F, 0F));
        boite(racine.getChild("left_leg"), "aileron", 58, 44, 3F, 6F, -0.5F, 1, 4, 3, PartPose.offsetAndRotation(0F, 0F, 0F, 0.0F, 0.0F, 0F));
        return LayerDefinition.create(maille, 128, 128);
    }

    private static LayerDefinition bas() {
        MeshDefinition maille = HumanoidModel.createMesh(new CubeDeformation(0.45F), 0.0F);
        PartDefinition racine = maille.getRoot();
        boite(racine.getChild("body"), "pan_avant", 0, 32, -2F, 10F, -3.4F, 4, 6, 1, PartPose.offsetAndRotation(0F, 0F, 0F, 0.0F, 0.0F, 0F));
        boite(racine.getChild("body"), "pan_d", 10, 32, -1F, 0F, -2.5F, 2, 6, 5, PartPose.offsetAndRotation(-4F, 10F, 0F, 0.0F, 0.0F, 0.2F));
        boite(racine.getChild("body"), "pan_g", 24, 32, -1F, 0F, -2.5F, 2, 6, 5, PartPose.offsetAndRotation(4F, 10F, 0F, 0.0F, 0.0F, -0.2F));
        boite(racine.getChild("right_leg"), "genou", 38, 32, -1.5F, 4F, -3.2F, 3, 3, 1, PartPose.offsetAndRotation(0F, 0F, 0F, 0.0F, 0.0F, 0F));
        boite(racine.getChild("left_leg"), "genou", 46, 32, -1.5F, 4F, -3.2F, 3, 3, 1, PartPose.offsetAndRotation(0F, 0F, 0F, 0.0F, 0.0F, 0F));
        return LayerDefinition.create(maille, 128, 128);
    }
}
