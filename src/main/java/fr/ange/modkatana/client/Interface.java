package fr.ange.modkatana.client;

import com.mojang.blaze3d.platform.InputConstants;
import fr.ange.modkatana.ActivationPayload;
import fr.ange.modkatana.EtatPayload;
import fr.ange.modkatana.Technique;
import fr.ange.modkatana.TransformationPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

/** Jauges, touche du médaillon et caméra de transformation. */
public class Interface {
    private static EtatPayload etat = new EtatPayload(0, 0, 0, 0);
    private static CameraType ancienneCamera;
    private static int camera;

    public static void register() {
        KeyMapping medaillon = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.modkatana.medaillon",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.modkatana"));

        ClientPlayNetworking.registerGlobalReceiver(EtatPayload.TYPE, (payload, context) -> etat = payload);
        ClientPlayNetworking.registerGlobalReceiver(TransformationPayload.TYPE, (payload, context) -> {
            if (camera == 0) ancienneCamera = context.client().options.getCameraType();
            context.client().options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            camera = 70;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (medaillon.consumeClick()) {
                if (client.player != null) ClientPlayNetworking.send(ActivationPayload.INSTANCE);
            }
            if (camera > 0 && --camera == 0) client.options.setCameraType(ancienneCamera);
        });

        HudRenderCallback.EVENT.register((dessin, delta) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.options.hideGui || client.player == null || client.player.isSpectator()) return;
            if (etat.voie() == 1) {
                jauge(dessin, "Cosmos", etat.cosmos(), 0xFFFFA828);
                int niveau = etat.technique();
                String texte = (niveau + 1) + ". " + Technique.NOMS[niveau];
                int couleur = etat.cosmos() >= Technique.COUTS[niveau] ? 0xFFFFD27A : 0xFF8A8A8A;
                dessin.drawString(client.font, texte,
                        dessin.guiWidth() - 10 - client.font.width(texte), dessin.guiHeight() - 36, couleur);
            }
            if (etat.voie() == 2) jauge(dessin, "Mana", etat.mana(), 0xFF3C8CFF);
        });
    }

    /** En bas à droite, à l'écart du chat et de la mini-carte. */
    private static void jauge(GuiGraphics dessin, String nom, int valeur, int couleur) {
        int x = dessin.guiWidth() - 90;
        int y = dessin.guiHeight() - 14;
        dessin.fill(x - 1, y - 1, x + 81, y + 7, 0xFF000000);
        dessin.fill(x, y, x + 80, y + 6, 0xFF2A2A33);
        dessin.fill(x, y, x + valeur * 80 / 100, y + 6, couleur);
        dessin.drawString(Minecraft.getInstance().font, nom + " " + valeur, x, y - 11, 0xFFFFFFFF);
    }
}
