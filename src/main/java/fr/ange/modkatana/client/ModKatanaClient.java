package fr.ange.modkatana.client;

import com.mojang.blaze3d.platform.InputConstants;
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
import net.minecraft.core.component.DataComponents;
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

        ItemProperties.register(ModContent.BOUSSOLE, ModKatana.id("angle"),
                new CompassItemPropertyFunction((level, stack, entity) -> {
                    LodestoneTracker cible = stack.get(DataComponents.LODESTONE_TRACKER);
                    return cible == null ? null : cible.target().orElse(null);
                }));
        ItemProperties.register(ModContent.KATANA, ModKatana.id("rarete"),
                (stack, level, entity, seed) -> KatanaItem.rarete(stack) / 2.0F);
    }
}
