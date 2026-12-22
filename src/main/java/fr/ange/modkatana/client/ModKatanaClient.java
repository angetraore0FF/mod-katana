package fr.ange.modkatana.client;

import com.mojang.blaze3d.platform.InputConstants;
import fr.ange.modkatana.BoussoleItem;
import fr.ange.modkatana.KatanaItem;
import fr.ange.modkatana.ModContent;
import fr.ange.modkatana.ModKatana;
import fr.ange.modkatana.Technique;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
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
        Modeles.register();
        Armure.register();
        Interface.register();

        for (Item boussole : new Item[] {ModContent.BOUSSOLE, ModContent.BOUSSOLE_FORGE}) {
            ItemProperties.register(boussole, ModKatana.id("angle"),
                    new CompassItemPropertyFunction((level, stack, entity) -> cible(stack)));
            ItemProperties.register(boussole, ModKatana.id("proximite"), (stack, level, entity, seed) -> {
                GlobalPos cible = cible(stack);
                if (entity == null || cible == null || entity.level().dimension() != cible.dimension()) return 0;
                double distance = Math.hypot(entity.getX() - cible.pos().getX(), entity.getZ() - cible.pos().getZ());
                return BoussoleItem.proximite(distance) / 3.0F;
            });
        }
        ItemProperties.register(ModContent.KATANA, ModKatana.id("rarete"),
                (stack, level, entity, seed) -> KatanaItem.rarete(stack) / 2.0F);
    }

    private static GlobalPos cible(ItemStack stack) {
        LodestoneTracker suivi = stack.get(DataComponents.LODESTONE_TRACKER);
        return suivi == null ? null : suivi.target().orElse(null);
    }
}
