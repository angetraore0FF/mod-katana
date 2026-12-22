package fr.ange.modkatana;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

public class Gardien extends Monster {
    private final ServerBossEvent barre = new ServerBossEvent(Component.literal("Gardien du cratère"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    public Gardien(EntityType<? extends Gardien> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributs() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 120)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        barre.setProgress(getHealth() / getMaxHealth());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        barre.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        barre.removePlayer(player);
    }

    /** À sa mort, le gardien laisse un coffre avec la boussole de la forge. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel monde)) return;
        ItemStack[] butin = {
                new ItemStack(ModContent.BOUSSOLE_FORGE),
                new ItemStack(ModContent.ECLAT),
                new ItemStack(ModContent.METAL, 2),
                new ItemStack(random.nextBoolean() ? ModContent.RUNE_FEU : ModContent.RUNE_GIVRE)};
        BlockPos pos = blockPosition();
        for (int essai = 0; essai < 6 && !monde.getBlockState(pos).canBeReplaced(); essai++) {
            pos = pos.above();
        }
        if (monde.getBlockState(pos).canBeReplaced()) {
            monde.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
            if (monde.getBlockEntity(pos) instanceof ChestBlockEntity coffre) {
                for (int i = 0; i < butin.length; i++) coffre.setItem(10 + i * 2, butin[i]);
                return;
            }
        }
        for (ItemStack stack : butin) spawnAtLocation(stack);
    }
}
