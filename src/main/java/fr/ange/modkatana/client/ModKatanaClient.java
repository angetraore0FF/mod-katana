package fr.ange.modkatana.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import fr.ange.modkatana.Forgeron;
import fr.ange.modkatana.Gardien;
import fr.ange.modkatana.ModContent;
import fr.ange.modkatana.ModKatana;
import fr.ange.modkatana.Technique;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import org.lwjgl.glfw.GLFW;

public class ModKatanaClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping touche = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.modkatana.technique",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.modkatana"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (touche.consumeClick()) {
                if (client.player != null) ClientPlayNetworking.send(Technique.INSTANCE);
            }
        });
        EntityRendererRegistry.register(ModContent.FORGERON, context -> new Humain<Forgeron>(context, "forgeron", 1.0F));
        EntityRendererRegistry.register(ModContent.GARDIEN, context -> new Humain<Gardien>(context, "gardien", 1.5F));
    }

    private static class Humain<T extends Mob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
        private final ResourceLocation texture;
        private final float taille;

        Humain(EntityRendererProvider.Context context, String nom, float taille) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5F * taille);
            this.texture = ModKatana.id("textures/entity/" + nom + ".png");
            this.taille = taille;
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }

        @Override
        protected void scale(T entity, PoseStack pose, float partialTick) {
            pose.scale(taille, taille, taille);
        }
    }
}
