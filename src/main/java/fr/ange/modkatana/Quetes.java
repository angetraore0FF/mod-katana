package fr.ange.modkatana;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Les trois quêtes du forgeron, ouvertes dès qu'on manie une lame reforgée. */
public class Quetes {
    private static final String FAITE = "modkatana_quete_faite:";
    private static final String PROGRES = "modkatana_progres:";
    private static final String[] NOMS = {"La soif de la lame", "Le chant de l'onde", "Les voyageurs du vide"};
    private static final String[] BUTS = {
            "tue 15 monstres avec le katana",
            "tue 10 monstres avec l'onde (clic droit)",
            "tue 3 Endermen avec le katana"};
    private static final String[] RECOMPENSES = {
            "40 d'énergie pour ta lame", "un cœur d'étoile", "la trempe : plus de dégâts, onde moins chère"};
    private static final int[] OBJECTIFS = {15, 10, 3};

    /** Vrai pendant que l'onde du katana frappe. */
    static boolean onde;

    public static boolean ouvertes(ItemStack lame) {
        return lame.is(ModContent.KATANA) && KatanaItem.data(lame).contains("rarete");
    }

    public static boolean trempe(Player joueur) {
        return joueur.getTags().contains(FAITE + 2);
    }

    private static int courante(Player joueur) {
        int n = 0;
        while (n < NOMS.length && joueur.getTags().contains(FAITE + n)) n++;
        return n;
    }

    private static int progres(Player joueur) {
        for (String tag : joueur.getTags()) {
            if (tag.startsWith(PROGRES)) return Integer.parseInt(tag.substring(PROGRES.length()));
        }
        return 0;
    }

    private static void noter(Player joueur, int valeur) {
        joueur.getTags().removeIf(tag -> tag.startsWith(PROGRES));
        if (valeur > 0) joueur.addTag(PROGRES + valeur);
    }

    public static void register() {
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((monde, tueur, victime) -> {
            if (tueur instanceof ServerPlayer joueur) compter(joueur, victime);
        });
    }

    private static void compter(ServerPlayer joueur, LivingEntity victime) {
        if (!Voies.estSabreur(joueur) || !(victime instanceof Enemy) || !ouvertes(joueur.getMainHandItem())) return;
        int q = courante(joueur);
        if (q >= NOMS.length) return;
        if (q == 1 && !onde) return;
        if (q == 2 && !(victime instanceof EnderMan)) return;
        int fait = progres(joueur);
        if (fait >= OBJECTIFS[q]) return;
        noter(joueur, ++fait);
        String suite = fait == OBJECTIFS[q] ? " : retourne voir le forgeron" : " : " + fait + " / " + OBJECTIFS[q];
        joueur.displayClientMessage(Component.literal(NOMS[q] + suite), true);
    }

    /** Le forgeron annonce la quête en cours ou remet la récompense. */
    public static void parler(Player joueur, ItemStack lame) {
        int q = courante(joueur);
        if (q >= NOMS.length) {
            dire(joueur, "Ta lame est trempée. Ce qui dort sous le grand cratère remue...");
            return;
        }
        if (progres(joueur) < OBJECTIFS[q]) {
            dire(joueur, "Quête « " + NOMS[q] + " » : " + BUTS[q] + " (" + progres(joueur) + " / " + OBJECTIFS[q]
                    + "). Récompense : " + RECOMPENSES[q] + ".");
            return;
        }
        joueur.addTag(FAITE + q);
        noter(joueur, 0);
        if (q == 0) {
            CustomData.update(DataComponents.CUSTOM_DATA, lame,
                    tag -> tag.putInt("energie", tag.getInt("energie") + 40));
        } else if (q == 1) {
            ItemStack coeur = new ItemStack(ModContent.COEUR);
            if (!joueur.getInventory().add(coeur)) joueur.drop(coeur, false);
        } else {
            CustomData.update(DataComponents.CUSTOM_DATA, lame, tag -> tag.putBoolean("trempe", true));
        }
        joueur.level().playSound(null, joueur.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS, 1.0F, 0.8F);
        dire(joueur, "Quête accomplie ! Tu reçois " + RECOMPENSES[q] + ". Reparle-moi pour la suite.");
    }

    private static void dire(Player joueur, String texte) {
        joueur.displayClientMessage(Component.literal("Forgeron : " + texte), false);
    }
}
