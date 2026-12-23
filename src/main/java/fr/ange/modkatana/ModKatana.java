package fr.ange.modkatana;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;

public class ModKatana implements ModInitializer {
    public static final String ID = "modkatana";

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    @Override
    public void onInitialize() {
        ModContent.register();
        Voies.register();
        Transformation.declarerPaquets();
        Technique.register();
        Transformation.register();
        Energies.register();
        Cratere.register();
        Gardien.register();
    }
}
