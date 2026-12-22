package fr.ange.modkatana;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Rugissement du Lion. */
public record Technique() implements CustomPacketPayload {
    public static final Technique INSTANCE = new Technique();
    public static final Type<Technique> TYPE = new Type<>(ModKatana.id("technique"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Technique> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(TYPE, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> rugir(context.player()));
    }

    private static void rugir(ServerPlayer player) {
        if (player.isSpectator()) return;
        if (!Voies.estChevalier(player)) {
            player.displayClientMessage(Component.literal(
                    "Tu n'as pas choisi la voie du chevalier (tape /voie chevalier)"), true);
            return;
        }
        if (!player.getItemBySlot(EquipmentSlot.HEAD).is(ModContent.CASQUE)
                || !player.getItemBySlot(EquipmentSlot.CHEST).is(ModContent.PLASTRON)
                || !player.getItemBySlot(EquipmentSlot.LEGS).is(ModContent.JAMBIERES)
                || !player.getItemBySlot(EquipmentSlot.FEET).is(ModContent.BOTTES)) {
            player.displayClientMessage(Component.literal("Il te faut l'armure du Lion complète"), true);
            return;
        }
        if (player.getCooldowns().isOnCooldown(ModContent.PLASTRON)) {
            player.displayClientMessage(Component.literal("Le rugissement se recharge"), true);
            return;
        }

        int cosmos = Energies.cosmos(player);
        if (cosmos < 40) {
            player.displayClientMessage(Component.literal("Cosmos insuffisant (40 requis)"), true);
            return;
        }
        for (LivingEntity cible : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(6), e -> e != player && !(e instanceof Player))) {
            cible.hurt(player.damageSources().playerAttack(player), 10.0F + cosmos * 0.1F);
            cible.knockback(1.6, player.getX() - cible.getX(), player.getZ() - cible.getZ());
        }
        Energies.fixerCosmos(player, cosmos - 40);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 0));
        player.serverLevel().sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1, player.getZ(),
                150, 2.5, 0.8, 2.5, 0.05);
        player.level().playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.getCooldowns().addCooldown(ModContent.PLASTRON, 100);
    }
}
