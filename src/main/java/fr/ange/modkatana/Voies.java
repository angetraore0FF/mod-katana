package fr.ange.modkatana;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Choix de la voie, fait une seule fois par joueur. */
public class Voies {
    private static final String CHEVALIER = "modkatana_chevalier";
    private static final String SABREUR = "modkatana_sabreur";

    private static final String BOUSSOLE = "modkatana_boussole";
    private static final String MEDAILLON = "modkatana_medaillon";

    public static boolean estChevalier(Player player) {
        return player.getTags().contains(CHEVALIER);
    }

    // Les tags ne sont connus que du serveur : côté client, on laisse le serveur décider.
    public static boolean estSabreur(Player player) {
        return player.getTags().contains(SABREUR);
    }

    private static boolean aChoisi(Player player) {
        return estChevalier(player) || estSabreur(player);
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.player;
            if (aChoisi(player)) {
                donnerBoussole(player);
                // chevaliers d'avant le médaillon : ils en reçoivent un vide
                if (estChevalier(player) && player.addTag(MEDAILLON)) donner(player, ModContent.MEDAILLON);
                return;
            }
            player.sendSystemMessage(Component.literal("Les météorites sont tombées. Choisis ta voie :"));
            player.sendSystemMessage(bouton("[Chevalier du Lion]", "/voie chevalier", ChatFormatting.GOLD)
                    .append("   ")
                    .append(bouton("[Porteur du katana]", "/voie katana", ChatFormatting.AQUA)));
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
                dispatcher.register(Commands.literal("voie")
                        .then(Commands.literal("chevalier")
                                .executes(c -> choisir(c.getSource().getPlayerOrException(), true)))
                        .then(Commands.literal("katana")
                                .executes(c -> choisir(c.getSource().getPlayerOrException(), false)))));

        ServerPlayerEvents.COPY_FROM.register((ancien, nouveau, vivant) -> {
            if (estChevalier(ancien)) nouveau.addTag(CHEVALIER);
            if (estSabreur(ancien)) nouveau.addTag(SABREUR);
            if (ancien.getTags().contains(BOUSSOLE)) nouveau.addTag(BOUSSOLE);
            if (ancien.getTags().contains(MEDAILLON)) nouveau.addTag(MEDAILLON);
        });
    }

    private static net.minecraft.network.chat.MutableComponent bouton(String texte, String commande, ChatFormatting couleur) {
        return Component.literal(texte).withStyle(style -> style.withColor(couleur)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, commande)));
    }

    private static int choisir(ServerPlayer player, boolean chevalier) {
        if (aChoisi(player)) {
            player.sendSystemMessage(Component.literal("Ta voie est déjà choisie."));
            return 0;
        }
        player.addTag(chevalier ? CHEVALIER : SABREUR);
        if (chevalier) {
            ItemStack medaillon = new ItemStack(ModContent.MEDAILLON);
            MedaillonItem.remplir(medaillon, java.util.List.of(new ItemStack(ModContent.CASQUE),
                    new ItemStack(ModContent.PLASTRON), new ItemStack(ModContent.JAMBIERES),
                    new ItemStack(ModContent.BOTTES)));
            if (!player.getInventory().add(medaillon)) player.drop(medaillon, false);
            player.addTag(MEDAILLON);
            player.sendSystemMessage(Component.literal(
                    "G active le médaillon. Combats pour embraser ton cosmos, puis rugis avec ta touche technique."));
        } else {
            donner(player, ModContent.KATANA);
            player.sendSystemMessage(Component.literal("Frappe pour éveiller ta lame. Clic droit dès le palier 1."));
        }
        donnerBoussole(player);
        return 1;
    }

    private static void donnerBoussole(ServerPlayer player) {
        if (!player.addTag(BOUSSOLE)) return;
        donner(player, ModContent.BOUSSOLE);
        player.sendSystemMessage(Component.literal("La boussole stellaire pointe vers un cratère."));
    }

    private static void donner(ServerPlayer player, Item item) {
        ItemStack stack = new ItemStack(item);
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }
}
