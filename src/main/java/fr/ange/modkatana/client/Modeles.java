package fr.ange.modkatana.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.ange.modkatana.Forgeron;
import fr.ange.modkatana.Gardien;
import fr.ange.modkatana.ModContent;
import fr.ange.modkatana.ModKatana;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** Formes du gardien et du forgeron. Les zones de texture sont peintes par tools/design.py. */
public class Modeles {
    private static final ModelLayerLocation GARDIEN = new ModelLayerLocation(ModKatana.id("gardien"), "main");
    private static final ModelLayerLocation FORGERON = new ModelLayerLocation(ModKatana.id("forgeron"), "main");

    public static void register() {
        EntityModelLayerRegistry.registerModelLayer(GARDIEN, Modeles::gardien);
        EntityModelLayerRegistry.registerModelLayer(FORGERON, Modeles::forgeron);
        EntityRendererRegistry.register(ModContent.GARDIEN,
                context -> new Humain<Gardien>(context, GARDIEN, "gardien", 1.75F, true));
        EntityRendererRegistry.register(ModContent.FORGERON,
                context -> new Humain<Forgeron>(context, FORGERON, "forgeron", 1.0F, false));
    }

    private static void boite(PartDefinition parent, String nom, int u, int v,
            float x, float y, float z, int l, int h, int p, PartPose pose) {
        parent.addOrReplaceChild(nom, CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, l, h, p), pose);
    }

    private static LayerDefinition gardien() {
        MeshDefinition maille = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition racine = maille.getRoot();
        PartDefinition tete = racine.getChild("head");
        PartDefinition corps = racine.getChild("body");
        boite(tete, "corne_droite", 0, 64, -1, -7, -1, 2, 7, 2, PartPose.offsetAndRotation(-4, -6, 0, 0, 0, -0.6F));
        boite(tete, "corne_gauche", 0, 64, -1, -7, -1, 2, 7, 2, PartPose.offsetAndRotation(4, -6, 0, 0, 0, 0.6F));
        boite(corps, "coeur", 16, 64, -2, -2, -1, 4, 4, 2, PartPose.offsetAndRotation(0, 4, -2.2F, 0, 0, 0.785F));
        boite(corps, "cristal_1", 32, 64, -1, -6, -1, 2, 7, 2, PartPose.offsetAndRotation(-2, 3, 3, -0.7F, 0, -0.35F));
        boite(corps, "cristal_2", 32, 64, -1, -6, -1, 2, 7, 2, PartPose.offsetAndRotation(2, 4, 3, -0.7F, 0, 0.35F));
        boite(racine.getChild("right_arm"), "epaule", 0, 80, -5, -4, -3, 7, 5, 6, PartPose.ZERO);
        boite(racine.getChild("left_arm"), "epaule", 32, 80, -2, -4, -3, 7, 5, 6, PartPose.ZERO);
        boite(tete, "pointe_droite", 0, 92, -1, -4, -1, 2, 4, 2, PartPose.offsetAndRotation(-7.7F, -11.5F, 0, 0, 0, 0.25F));
        boite(tete, "pointe_gauche", 0, 92, -1, -4, -1, 2, 4, 2, PartPose.offsetAndRotation(7.7F, -11.5F, 0, 0, 0, -0.25F));
        boite(tete, "machoire", 12, 92, -4, 0, -1, 8, 3, 2, PartPose.offsetAndRotation(0, -1, -4, 0.25F, 0, 0));
        boite(tete, "couronne", 32, 64, -1, -5, -1, 2, 7, 2, PartPose.offsetAndRotation(0, -8, 1, -0.3F, 0, 0));
        boite(corps, "roche_dos", 48, 100, -5, 0, 0, 10, 8, 3, PartPose.offset(0, 0, 1.5F));
        boite(racine.getChild("right_arm"), "poing", 0, 100, -4, 6, -3, 6, 5, 6, PartPose.ZERO);
        boite(racine.getChild("left_arm"), "poing", 24, 100, -2, 6, -3, 6, 5, 6, PartPose.ZERO);
        boite(racine.getChild("right_leg"), "genou", 96, 100, -2.5F, 4, -3, 5, 4, 2, PartPose.ZERO);
        boite(racine.getChild("left_leg"), "genou", 96, 100, -2.5F, 4, -3, 5, 4, 2, PartPose.ZERO);
        // trois éclats qui tournent autour de lui
        PartDefinition orbite = corps.addOrReplaceChild("orbite", CubeListBuilder.create(), PartPose.offset(0, 3, 0));
        for (int i = 0; i < 3; i++) {
            float a = (float) (Math.PI * 2 * i / 3);
            boite(orbite, "eclat_" + i, 80, 92, -1, -2.5F, -1, 2, 5, 2,
                    PartPose.offsetAndRotation((float) Math.cos(a) * 12, i * 2 - 2, (float) Math.sin(a) * 12,
                            0.3F, a, 0.3F));
        }
        return LayerDefinition.create(maille, 128, 128);
    }

    private static LayerDefinition forgeron() {
        MeshDefinition maille = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition racine = maille.getRoot();
        PartDefinition tete = racine.getChild("head");
        boite(tete, "barbe", 0, 64, -3, 0, -1, 6, 6, 2, PartPose.offset(0, -1, -3.6F));
        boite(tete, "chignon", 24, 64, -2, -3, -2, 4, 3, 4, PartPose.offset(0, -8, 1));
        boite(racine.getChild("body"), "tablier", 48, 64, -4, 0, 0, 8, 12, 1, PartPose.offset(0, 5, -3));
        PartDefinition bras = racine.getChild("right_arm");
        boite(bras, "manche", 0, 80, -0.5F, -0.5F, -8, 1, 1, 10, PartPose.offset(-1, 9, -1));
        boite(bras, "marteau", 24, 80, -2, -2, -2, 4, 4, 4, PartPose.offset(-1, 9, -9));
        return LayerDefinition.create(maille, 128, 128);
    }

    /** Fait tourner la pièce « orbite » quand le modèle en a une. */
    private static class Anime<T extends Mob> extends HumanoidModel<T> {
        Anime(ModelPart racine) {
            super(racine);
        }

        @Override
        public void setupAnim(T entite, float balancement, float amplitude, float age, float lacet, float tangage) {
            super.setupAnim(entite, balancement, amplitude, age, lacet, tangage);
            if (body.hasChild("orbite")) body.getChild("orbite").yRot = age * 0.06F;
        }
    }

    private static class Humain<T extends Mob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
        private final ResourceLocation texture;
        private final float taille;

        Humain(EntityRendererProvider.Context context, ModelLayerLocation forme, String nom,
                float taille, boolean lueur) {
            super(context, new Anime<>(context.bakeLayer(forme)), 0.5F * taille);
            this.texture = ModKatana.id("textures/entity/" + nom + ".png");
            this.taille = taille;
            if (lueur) {
                RenderType brillance = RenderType.eyes(ModKatana.id("textures/entity/" + nom + "_lueur.png"));
                addLayer(new EyesLayer<T, HumanoidModel<T>>(this) {
                    @Override
                    public RenderType renderType() {
                        return brillance;
                    }
                });
            }
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }

        @Override
        protected void scale(T entity, PoseStack pose, float partialTick) {
            float largeur = entity instanceof Gardien ? 1.35F : 1.0F;
            pose.scale(taille * largeur, taille, taille * largeur);
        }
    }
}
