package fr.ange.modkatana;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/** Mana (se régénère seul) et cosmos (monte au combat). Non sauvegardés. */
public class Energies {
    public static final int MAX = 100;

    private static final class Etat {
        int mana = MAX;
        int cosmos;
        int dernierCombat;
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

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            int temps = server.getTickCount();
            if (temps % 10 != 0) return;
            for (ServerPlayer joueur : server.getPlayerList().getPlayers()) {
                Etat etat = etat(joueur);
                if (!joueur.isAlive()) etat.cosmos = 0;
                etat.mana = Math.min(MAX, etat.mana + 1);
                if (temps - etat.dernierCombat > 200) etat.cosmos = Math.max(0, etat.cosmos - 1);
                int voie = Voies.estChevalier(joueur) ? 1 : Voies.estSabreur(joueur) ? 2 : 0;
                ServerPlayNetworking.send(joueur, new EtatPayload(voie, etat.mana, etat.cosmos));
            }
        });
    }
}
