package fr.ange.modkatana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Argent : trois vagues puis un champion. Or : un duel sans refuge contre le chevalier d'or.
 * Une défaite ne tue pas.
 */
public class Epreuves {
    private static final int HAUTEUR = 260;
    private static final String RETOUR = "modkatana_retour:";
    private static final String MONSTRE = "modkatana_epreuve";
    private static final Map<UUID, Epreuve> EN_COURS = new HashMap<>();

    private static class Epreuve {
        final int grade;
        final BlockPos centre;
        final List<UUID> ennemis = new ArrayList<>();
        int etape;
        int attente = 60;
        int age;
        Vec3 foudre;

        Epreuve(int grade, BlockPos centre) {
            this.grade = grade;
            this.centre = centre;
        }
    }

    public static void commencer(ServerPlayer joueur) {
        if (EN_COURS.containsKey(joueur.getUUID())) return;
        int suivant = Grades.grade(joueur) + 1;
        String refus = null;
        if (!Voies.estChevalier(joueur)) refus = "Seul un chevalier peut passer l'épreuve";
        else if (suivant > 2) refus = "Tu portes déjà le grade d'or";
        else if (!Grades.armureComplete(joueur)) refus = "Revêts l'armure complète (touche G)";
        else if (suivant == 2 && !joueur.getTags().contains("modkatana_vainqueur")) refus = "Bats d'abord le gardien";
        else if (joueur.level().dimension() != Level.OVERWORLD || joueur.getY() > 200) refus = "Pas ici";
        else if (joueur.level().getDifficulty() == Difficulty.PEACEFUL) refus = "Impossible en mode paisible";
        if (refus != null) {
            joueur.displayClientMessage(Component.literal(refus), true);
            return;
        }

        ServerLevel monde = joueur.serverLevel();
        BlockPos retour = joueur.blockPosition();
        BlockPos centre = new BlockPos(retour.getX(), HAUTEUR, retour.getZ());
        Gardien.batirArene(monde, centre, suivant == 1);
        nettoyer(monde, centre);
        joueur.addTag(RETOUR + retour.getX() + ":" + retour.getY() + ":" + retour.getZ());
        joueur.teleportTo(monde, centre.getX() + 0.5, centre.getY() + 1, centre.getZ() + 12.5, 180.0F, 0.0F);
        EN_COURS.put(joueur.getUUID(), new Epreuve(suivant, centre));
        joueur.sendSystemMessage(Component.literal("Épreuve du grade " + Grades.NOMS[suivant] + " !"));
        monde.playSound(null, centre, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (UUID id : new ArrayList<>(EN_COURS.keySet())) {
                Epreuve epreuve = EN_COURS.get(id);
                ServerPlayer joueur = server.getPlayerList().getPlayer(id);
                if (joueur == null) {
                    nettoyer(server.overworld(), epreuve.centre);
                    EN_COURS.remove(id);
                } else if (joueur.isAlive()) {
                    avancer(joueur, epreuve);
                }
            }
        });

        ServerLivingEntityEvents.ALLOW_DEATH.register((victime, source, montant) -> {
            if (!(victime instanceof ServerPlayer joueur) || !EN_COURS.containsKey(joueur.getUUID())) return true;
            joueur.setHealth(6.0F);
            joueur.clearFire();
            terminer(joueur, false);
            return false;
        });

        // déconnexion ou arrêt du jeu en pleine épreuve : on ramène le joueur au sol
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!EN_COURS.containsKey(handler.player.getUUID())) rentrer(handler.player);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> EN_COURS.clear());
    }

    private static void avancer(ServerPlayer joueur, Epreuve epreuve) {
        if (joueur.level().dimension() != Level.OVERWORLD || joueur.getY() < HAUTEUR - 3
                || joueur.distanceToSqr(Vec3.atCenterOf(epreuve.centre)) > 40 * 40) {
            terminer(joueur, false);
            return;
        }
        ServerLevel monde = joueur.serverLevel();
        epreuve.age++;
        boolean reste = false;
        for (UUID id : epreuve.ennemis) {
            if (monde.getEntity(id) instanceof Mob ennemi && ennemi.isAlive()) {
                reste = true;
                if (epreuve.age % 20 == 0) ennemi.setTarget(joueur);
            }
        }
        if (reste) {
            if (epreuve.grade == 2) foudroyer(joueur, epreuve);
            return;
        }
        if (epreuve.attente > 0) {
            epreuve.attente--;
            return;
        }
        int dernieres = epreuve.grade == 1 ? 4 : 1;
        if (epreuve.etape == dernieres) {
            terminer(joueur, true);
            return;
        }
        lancerEtape(joueur, epreuve);
        epreuve.etape++;
        epreuve.attente = 60;
    }

    private static void lancerEtape(ServerPlayer joueur, Epreuve epreuve) {
        if (epreuve.grade == 2) {
            champion(joueur, epreuve, "Chevalier d'or", 2, 140, Items.DIAMOND_SWORD);
            joueur.sendSystemMessage(Component.literal("Le chevalier d'or se dresse. Fuis les étincelles au sol !"));
            return;
        }
        if (epreuve.etape == 3) {
            champion(joueur, epreuve, "Champion d'argent", 1, 60, Items.IRON_SWORD);
            joueur.sendSystemMessage(Component.literal("Le champion d'argent entre dans l'arène !"));
            return;
        }
        int[][] vagues = {{4, 0}, {3, 2}, {5, 2}};
        for (int i = 0; i < vagues[epreuve.etape][0]; i++) {
            placer(joueur, epreuve, EntityType.HUSK, i, null);
        }
        for (int i = 0; i < vagues[epreuve.etape][1]; i++) {
            Mob archer = placer(joueur, epreuve, EntityType.SKELETON, i + 5, new ItemStack(Items.BOW));
            // un casque pour ne pas brûler au soleil
            if (archer != null) archer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        }
        joueur.sendSystemMessage(Component.literal("Vague " + (epreuve.etape + 1) + " / 3"));
    }

    private static <T extends Mob> T placer(ServerPlayer joueur, Epreuve epreuve, EntityType<T> type,
            int rang, ItemStack arme) {
        ServerLevel monde = joueur.serverLevel();
        T ennemi = type.create(monde);
        if (ennemi == null) return null;
        double a = Math.PI * 2 * rang / 8;
        ennemi.moveTo(epreuve.centre.getX() + 0.5 + Math.cos(a) * 9, epreuve.centre.getY() + 1,
                epreuve.centre.getZ() + 0.5 + Math.sin(a) * 9, 0, 0);
        if (arme != null) ennemi.setItemSlot(EquipmentSlot.MAINHAND, arme);
        for (EquipmentSlot emplacement : EquipmentSlot.values()) ennemi.setDropChance(emplacement, 0);
        ennemi.addTag(MONSTRE);
        ennemi.setPersistenceRequired();
        ennemi.setTarget(joueur);
        monde.addFreshEntity(ennemi);
        epreuve.ennemis.add(ennemi.getUUID());
        monde.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, ennemi.getX(), ennemi.getY() + 1, ennemi.getZ(),
                20, 0.3, 0.6, 0.3, 0.02);
        return ennemi;
    }

    private static void champion(ServerPlayer joueur, Epreuve epreuve, String nom, int grade,
            double vie, Item epee) {
        Mob champion = placer(joueur, epreuve, EntityType.HUSK, 6, new ItemStack(epee));
        if (champion == null) return;
        Item[] armure = {ModContent.CASQUE, ModContent.PLASTRON, ModContent.JAMBIERES, ModContent.BOTTES};
        EquipmentSlot[] places = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < armure.length; i++) {
            ItemStack piece = new ItemStack(armure[i]);
            Grades.marquer(piece, grade);
            champion.setItemSlot(places[i], piece);
        }
        champion.getAttribute(Attributes.MAX_HEALTH).setBaseValue(vie);
        // l'épée fait l'essentiel des dégâts
        champion.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(1);
        champion.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.6);
        champion.setHealth((float) vie);
        champion.setCustomName(Component.literal(nom));
        champion.setCustomNameVisible(true);
    }

    /** La foudre du chevalier d'or : annoncée une seconde avant, on peut l'esquiver. */
    private static void foudroyer(ServerPlayer joueur, Epreuve epreuve) {
        ServerLevel monde = joueur.serverLevel();
        int temps = epreuve.age % 100;
        if (temps == 60) epreuve.foudre = joueur.position();
        if (epreuve.foudre == null) return;
        if (temps >= 60 && temps < 80) {
            monde.sendParticles(ParticleTypes.ELECTRIC_SPARK, epreuve.foudre.x, epreuve.foudre.y + 0.2,
                    epreuve.foudre.z, 8, 1.0, 0.1, 1.0, 0.01);
        } else if (temps == 80) {
            LightningBolt eclair = EntityType.LIGHTNING_BOLT.create(monde);
            if (eclair != null) {
                eclair.moveTo(epreuve.foudre.x, epreuve.foudre.y, epreuve.foudre.z);
                eclair.setVisualOnly(true);
                monde.addFreshEntity(eclair);
            }
            if (joueur.position().distanceTo(epreuve.foudre) < 2.5) {
                joueur.hurt(joueur.damageSources().magic(), 5.0F);
            }
            epreuve.foudre = null;
        }
    }

    private static void terminer(ServerPlayer joueur, boolean victoire) {
        Epreuve epreuve = EN_COURS.remove(joueur.getUUID());
        if (epreuve == null) return;
        nettoyer(joueur.server.overworld(), epreuve.centre);
        rentrer(joueur);
        if (!victoire) {
            joueur.sendSystemMessage(Component.literal("Épreuve échouée. Reviens plus fort."));
            return;
        }
        joueur.addTag(epreuve.grade == 1 ? Grades.ARGENT : Grades.OR);
        joueur.sendSystemMessage(Component.literal("Ton armure s'éveille au grade "
                + Grades.NOMS[epreuve.grade] + " ! Nouvelle technique : "
                + Technique.NOMS[epreuve.grade + 1]));
        joueur.level().playSound(null, joueur.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void nettoyer(ServerLevel monde, BlockPos centre) {
        AABB zone = new AABB(centre).inflate(32, 16, 32);
        monde.getEntitiesOfClass(Mob.class, zone, e -> e.getTags().contains(MONSTRE)).forEach(Mob::discard);
    }

    private static void rentrer(ServerPlayer joueur) {
        for (String tag : new ArrayList<>(joueur.getTags())) {
            if (!tag.startsWith(RETOUR)) continue;
            String[] p = tag.substring(RETOUR.length()).split(":");
            joueur.teleportTo(joueur.server.overworld(), Integer.parseInt(p[0]) + 0.5, Integer.parseInt(p[1]),
                    Integer.parseInt(p[2]) + 0.5, joueur.getYRot(), 0.0F);
            joueur.fallDistance = 0;
            joueur.removeTag(tag);
        }
    }
}
