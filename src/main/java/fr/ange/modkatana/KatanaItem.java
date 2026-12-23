package fr.ange.modkatana;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public class KatanaItem extends SwordItem {
    public static final int MAX_RUNES = 2;
    private static final int[] SEUILS = {0, 20, 60, 150};
    private static final String[] RARETES = {"Commun", "Rare", "Légendaire"};

    public KatanaItem(Properties properties) {
        super(Tiers.DIAMOND, properties);
    }

    public static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static int palier(ItemStack stack) {
        int energie = data(stack).getInt("energie");
        int palier = 0;
        for (int i = 1; i < SEUILS.length; i++) {
            if (energie >= SEUILS[i]) palier = i;
        }
        return palier;
    }

    public static int rarete(ItemStack stack) {
        return Math.max(0, Math.min(2, data(stack).getInt("rarete")));
    }

    public static boolean aRune(ItemStack stack, String rune) {
        return data(stack).getBoolean("rune_" + rune);
    }

    public static int nombreRunes(ItemStack stack) {
        return (aRune(stack, "feu") ? 1 : 0) + (aRune(stack, "givre") ? 1 : 0);
    }

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        if (source.getDirectEntity() instanceof Player player && Voies.estSabreur(player)) {
            ItemStack stack = player.getMainHandItem();
            return palier(stack) * 1.5F + rarete(stack) * 2.0F + (data(stack).getBoolean("trempe") ? 3.0F : 0.0F);
        }
        return 0.0F;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && Voies.estSabreur(player) && !player.level().isClientSide) {
            int avant = palier(stack);
            CustomData.update(DataComponents.CUSTOM_DATA, stack,
                    tag -> tag.putInt("energie", tag.getInt("energie") + (target.isDeadOrDying() ? 5 : 1)));
            if (palier(stack) > avant) {
                player.displayClientMessage(Component.literal("Ta lame s'éveille : palier " + palier(stack))
                        .withStyle(ChatFormatting.AQUA), true);
            }
            if (aRune(stack, "feu")) target.igniteForSeconds(4);
            if (aRune(stack, "givre")) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int palier = palier(stack);
        if (!Voies.estSabreur(player) || palier == 0) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer joueur) {
            int cout = data(stack).getBoolean("trempe") ? 30 : 40;
            if (Energies.mana(joueur) < cout) {
                player.displayClientMessage(Component.literal("Mana insuffisant (" + cout + " requis)"), true);
                return InteractionResultHolder.fail(stack);
            }
            Energies.depenserMana(joueur, cout);
            double rayon = 3.0 + palier;
            float degats = 4.0F + palier * 3.0F + rarete(stack) * 3.0F;
            for (LivingEntity cible : level.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(rayon), e -> e != player && !(e instanceof Player))) {
                Quetes.onde = true;
                cible.hurt(player.damageSources().playerAttack(player), degats);
                Quetes.onde = false;
                if (aRune(stack, "feu")) cible.igniteForSeconds(5);
                if (aRune(stack, "givre")) cible.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2));
            }
            server.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX(), player.getY() + 1, player.getZ(),
                    20, rayon / 2, 0.3, rayon / 2, 0);
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.7F);
            player.getCooldowns().addCooldown(this, 60);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return palier(stack) >= 3 || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        int palier = palier(stack);
        lines.add(Component.literal(RARETES[rarete(stack)]).withStyle(ChatFormatting.GOLD));
        String suite = palier < 3 ? " / " + SEUILS[palier + 1] : "";
        lines.add(Component.literal("Palier " + palier + ", énergie " + data(stack).getInt("energie") + suite)
                .withStyle(ChatFormatting.AQUA));
        String runes = (aRune(stack, "feu") ? "Feu " : "") + (aRune(stack, "givre") ? "Givre" : "");
        lines.add(Component.literal("Runes : " + (runes.isEmpty() ? "aucune" : runes.trim()))
                .withStyle(ChatFormatting.GRAY));
        if (data(stack).getBoolean("trempe")) {
            lines.add(Component.literal("Lame trempée").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
