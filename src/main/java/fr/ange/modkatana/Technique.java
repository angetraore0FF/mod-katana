package fr.ange.modkatana;

import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Les quatre techniques du Lion. La touche lance ; accroupi, elle change de niveau. */
public record Technique() implements CustomPacketPayload {
    public static final Technique INSTANCE = new Technique();
    public static final Type<Technique> TYPE = new Type<>(ModKatana.id("technique"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Technique> CODEC = StreamCodec.unit(INSTANCE);

    public static final String[] NOMS = {"Griffe d'orage", "Rugissement du tonnerre", "Bond fulgurant", "Couronne de tempête"};
    public static final int[] COUTS = {5, 20, 50, 80};
    private static final DustParticleOptions ETINCELLE =
            new DustParticleOptions(new Vector3f(0.2F, 0.6F, 1.0F), 1.2F);
    private static final int[] RECHARGES = {20, 100, 200, 1200};

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(TYPE, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> utiliser(context.player()));
    }

    private static void utiliser(ServerPlayer joueur) {
        if (joueur.isSpectator()) return;
        if (!Voies.estChevalier(joueur)) {
            dire(joueur, "Tu n'as pas choisi la voie du chevalier (tape /voie chevalier)");
            return;
        }
        if (joueur.isShiftKeyDown()) {
            int suivante = (Energies.technique(joueur) + 1) % (Grades.grade(joueur) + 2);
            Energies.choisirTechnique(joueur, suivante);
            dire(joueur, "Niveau " + (suivante + 1) + " : " + NOMS[suivante] + " (" + COUTS[suivante] + " cosmos)");
            return;
        }
        if (!joueur.getItemBySlot(EquipmentSlot.HEAD).is(ModContent.CASQUE)
                || !joueur.getItemBySlot(EquipmentSlot.CHEST).is(ModContent.PLASTRON)
                || !joueur.getItemBySlot(EquipmentSlot.LEGS).is(ModContent.JAMBIERES)
                || !joueur.getItemBySlot(EquipmentSlot.FEET).is(ModContent.BOTTES)) {
            dire(joueur, "Il te faut l'armure du Lion complète");
            return;
        }
        // bronze : niveaux 1 et 2, argent : 3, or : l'arcane
        int niveau = Math.min(Energies.technique(joueur), Grades.grade(joueur) + 1);
        int attente = Energies.attente(joueur, niveau);
        if (attente > 0) {
            dire(joueur, NOMS[niveau] + " se recharge : " + (attente / 20 + 1) + " s");
            return;
        }
        int cosmos = Energies.cosmos(joueur);
        if (cosmos < COUTS[niveau]) {
            dire(joueur, "Cosmos insuffisant (" + COUTS[niveau] + " requis)");
            return;
        }
        // le cosmos accumulé au-delà du coût renforce le coup
        float bonus = 1.0F + cosmos / 200.0F;
        switch (niveau) {
            case 0 -> griffe(joueur, 6.0F * bonus);
            case 1 -> rugissement(joueur, 10.0F * bonus);
            case 2 -> bond(joueur, 18.0F * bonus);
            default -> couronne(joueur, 35.0F * bonus);
        }
        Energies.fixerCosmos(joueur, cosmos - COUTS[niveau]);
        Energies.recharger(joueur, niveau, RECHARGES[niveau]);
    }

    /** Coup de griffe devant soi, à courte portée. */
    private static void griffe(ServerPlayer joueur, float degats) {
        Vec3 regard = joueur.getLookAngle();
        for (LivingEntity cible : cibles(joueur, joueur.getBoundingBox().inflate(4),
                e -> e.position().subtract(joueur.position()).normalize().dot(regard) > 0.4)) {
            cible.hurt(joueur.damageSources().playerAttack(joueur), degats);
            etourdir(cible, 20);
        }
        Vec3 devant = joueur.getEyePosition().add(regard.scale(2));
        particules(joueur, ParticleTypes.SWEEP_ATTACK, devant, 3, 0.5);
        particules(joueur, ETINCELLE, devant, 40, 0.5);
        son(joueur, SoundEvents.PLAYER_ATTACK_SWEEP, 1.3F);
    }

    /** Onde tout autour, qui repousse et donne de la force. */
    private static void rugissement(ServerPlayer joueur, float degats) {
        for (LivingEntity cible : cibles(joueur, joueur.getBoundingBox().inflate(6), e -> true)) {
            cible.hurt(joueur.damageSources().playerAttack(joueur), degats);
            cible.knockback(1.6, joueur.getX() - cible.getX(), joueur.getZ() - cible.getZ());
            etourdir(cible, 40);
        }
        joueur.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 0));
        particules(joueur, ETINCELLE, joueur.position().add(0, 1, 0), 250, 2.5);
        son(joueur, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.4F);
        son(joueur, SoundEvents.RAVAGER_ROAR, 1.2F);
    }

    /** Élan vers l'avant qui frappe tout sur son passage. */
    private static void bond(ServerPlayer joueur, float degats) {
        Vec3 regard = joueur.getLookAngle();
        Vec3 plat = new Vec3(regard.x, 0, regard.z).normalize();
        AABB couloir = joueur.getBoundingBox().expandTowards(plat.scale(9)).inflate(1.5);
        for (LivingEntity cible : cibles(joueur, couloir, e -> true)) {
            cible.hurt(joueur.damageSources().playerAttack(joueur), degats);
            cible.knockback(1.0, -plat.x, -plat.z);
            etourdir(cible, 60);
            eclair(joueur, cible.position());
        }
        for (int i = 1; i <= 9; i++) {
            particules(joueur, ETINCELLE,
                    joueur.position().add(plat.scale(i)).add(0, 0.5, 0), 20, 0.3);
        }
        joueur.push(plat.x * 1.8, 0.45, plat.z * 1.8);
        joueur.hurtMarked = true;
        // amortit la retombée
        joueur.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false));
        son(joueur, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2F);
    }

    /** Arcane de l'armure : la tempête s'abat autour du chevalier. */
    private static void couronne(ServerPlayer joueur, float degats) {
        for (LivingEntity cible : cibles(joueur, joueur.getBoundingBox().inflate(10), e -> true)) {
            cible.hurt(joueur.damageSources().playerAttack(joueur), degats);
            etourdir(cible, 100);
            eclair(joueur, cible.position());
            cible.push(0, 0.9, 0);
            cible.hurtMarked = true;
        }
        joueur.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
        Vec3 centre = joueur.position().add(0, 1, 0);
        for (int anneau = 2; anneau <= 10; anneau += 2) {
            for (int i = 0; i < anneau * 8; i++) {
                double a = Math.PI * 2 * i / (anneau * 8);
                particules(joueur, ETINCELLE,
                        centre.add(Math.cos(a) * anneau, 0, Math.sin(a) * anneau), 1, 0.05);
            }
        }
        particules(joueur, ParticleTypes.EXPLOSION_EMITTER, centre, 2, 1.0);
        particules(joueur, ParticleTypes.END_ROD, centre.add(0, 3, 0), 120, 1.0);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            eclair(joueur, joueur.position().add(Math.cos(a) * 6, 0, Math.sin(a) * 6));
        }
        son(joueur, SoundEvents.ENDER_DRAGON_GROWL, 1.4F);
    }

    private static void etourdir(LivingEntity cible, int duree) {
        cible.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duree, 3));
    }

    /** Éclair décoratif : ni feu ni dégâts, les coups sont comptés à part. */
    private static void eclair(ServerPlayer joueur, Vec3 pos) {
        LightningBolt foudre = EntityType.LIGHTNING_BOLT.create(joueur.serverLevel());
        if (foudre == null) return;
        foudre.moveTo(pos.x, pos.y, pos.z);
        foudre.setVisualOnly(true);
        joueur.serverLevel().addFreshEntity(foudre);
    }

    /** Épargne les joueurs, les villageois et les animaux apprivoisés. */
    private static List<LivingEntity> cibles(ServerPlayer joueur, AABB zone, Predicate<LivingEntity> filtre) {
        return joueur.level().getEntitiesOfClass(LivingEntity.class, zone, e -> e != joueur
                && !(e instanceof Player) && !(e instanceof AbstractVillager)
                && !(e instanceof TamableAnimal animal && animal.isTame()) && filtre.test(e));
    }

    private static void particules(ServerPlayer joueur, ParticleOptions type,
            Vec3 pos, int nombre, double etendue) {
        ServerLevel monde = joueur.serverLevel();
        monde.sendParticles(type, pos.x, pos.y, pos.z, nombre, etendue, etendue * 0.4, etendue, 0.02);
    }

    private static void son(ServerPlayer joueur, SoundEvent son, float hauteur) {
        joueur.level().playSound(null, joueur.blockPosition(), son, SoundSource.PLAYERS, 1.0F, hauteur);
    }

    private static void dire(ServerPlayer joueur, String texte) {
        joueur.displayClientMessage(Component.literal(texte), true);
    }
}
