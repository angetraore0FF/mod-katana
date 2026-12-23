package fr.ange.modkatana;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/** Mana (se régénère seul) et cosmos (une base, qui monte au combat). Non sauvegardés. */
public class Energies {
    public static final int MAX = 100;
    public static final int COSMOS_DE_BASE = 40;

    private static final class Etat {
        int mana = MAX;
        int cosmos = COSMOS_DE_BASE;
        int dernierCombat;
        int technique;
        final int[] pretA = new int[4];
    }

    private static final Map<UUID, Etat> ETATS = new HashMap<>();

    private static Etat etat(ServerPlayer joueur) {
        return ETATS.computeIfAbsent(joueur.getUUID(), id -> new Etat());
    }

    public static int mana(ServerPlayer joueur) {
        return etat(joueur).mana;
    }

    public static void depenserMana(ServerPlayer joueur, int cout) {
        Etat etat = etat(joueur);
        etat.mana = Math.max(0, etat.mana - cout);
    }

    public static int cosmos(ServerPlayer joueur) {
        return etat(joueur).cosmos;
    }

    public static void fixerCosmos(ServerPlayer joueur, int valeur) {
        etat(joueur).cosmos = Math.max(0, Math.min(MAX, valeur));
    }

    public static int technique(ServerPlayer joueur) {
        return etat(joueur).technique;
    }

    public static void choisirTechnique(ServerPlayer joueur, int niveau) {
        etat(joueur).technique = niveau;
    }

    /** Ticks restants avant de pouvoir relancer une technique. */
    public static int attente(ServerPlayer joueur, int niveau) {
        return Math.max(0, etat(joueur).pretA[niveau] - joueur.server.getTickCount());
    }

    public static void recharger(ServerPlayer joueur, int niveau, int duree) {
        etat(joueur).pretA[niveau] = joueur.server.getTickCount() + duree;
    }

    /** Le cosmos monte deux fois plus vite quand la vie est basse. */
    private static void embraser(ServerPlayer joueur, int gain) {
        if (!Voies.estChevalier(joueur)) return;
        Etat etat = etat(joueur);
        if (joueur.getHealth() <= 8.0F) gain *= 2;
        etat.cosmos = Math.min(MAX, etat.cosmos + gain);
        etat.dernierCombat = joueur.server.getTickCount();
    }

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((cible, source, montant) -> {
            if (source.getEntity() instanceof ServerPlayer attaquant && attaquant != cible) embraser(attaquant, 8);
            if (cible instanceof ServerPlayer blesse && source.getEntity() != null) embraser(blesse, 6);
            return true;
        });

        // les recharges sont comptées en ticks du serveur : on repart de zéro à chaque démarrage
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ETATS.clear());

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            int temps = server.getTickCount();
            if (temps % 10 != 0) return;
            for (ServerPlayer joueur : server.getPlayerList().getPlayers()) {
                Etat etat = etat(joueur);
                if (!joueur.isAlive()) etat.cosmos = COSMOS_DE_BASE;
                etat.mana = Math.min(MAX, etat.mana + 1);
                // sous la base, le cosmos se reconstitue ; au-dessus, il retombe après le combat
                if (etat.cosmos < COSMOS_DE_BASE) etat.cosmos++;
                else if (etat.cosmos > COSMOS_DE_BASE && temps - etat.dernierCombat > 200) etat.cosmos--;
                int voie = Voies.estChevalier(joueur) ? 1 : Voies.estSabreur(joueur) ? 2 : 0;
                ServerPlayNetworking.send(joueur, new EtatPayload(voie, etat.mana, etat.cosmos, etat.technique));
            }
        });
    }
}
