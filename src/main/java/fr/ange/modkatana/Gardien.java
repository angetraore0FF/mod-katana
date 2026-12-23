package fr.ange.modkatana;

import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

public class Gardien extends Monster {
    private final ServerBossEvent barre = new ServerBossEvent(Component.literal("Gardien du cratère"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    private static final int HAUTEUR_ARENE = 220;

    private BlockPos origine;
    private UUID challenger;
    private int repos;

    public Gardien(EntityType<? extends Gardien> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributs() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 120)
                .add(Attributes.ATTACK_DAMAGE, 5)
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
        if (!(level() instanceof ServerLevel monde) || !isAlive()) return;
        if (origine == null) {
            defier(monde);
        } else {
            surveillerArene();
        }
    }

    /** Un joueur qui approche ou qui frappe est emmené dans l'arène. */
    private void defier(ServerLevel monde) {
        if (repos > 0) {
            repos--;
            return;
        }
        if (tickCount < 40 || monde.dimension() != Level.OVERWORLD) return;
        for (ServerPlayer joueur : monde.players()) {
            if (joueur.isCreative() || joueur.isSpectator() || !joueur.isAlive()) continue;
            boolean proche = joueur.distanceToSqr(this) < 9 * 9;
            if (!proche && getLastHurtByMob() != joueur) continue;

            origine = blockPosition();
            challenger = joueur.getUUID();
            BlockPos sol = new BlockPos(origine.getX(), HAUTEUR_ARENE, origine.getZ());
            batirArene(monde, sol, true);
            teleportTo(sol.getX() + 0.5, sol.getY() + 1, sol.getZ() - 11.5);
            joueur.teleportTo(monde, sol.getX() + 0.5, sol.getY() + 1, sol.getZ() + 12.5, 180.0F, 0.0F);
            setHealth(getMaxHealth());
            setTarget(joueur);
            joueur.sendSystemMessage(Component.literal("Le gardien t'entraîne dans son arène !"));
            monde.playSound(null, sol, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1.0F, 1.2F);
            return;
        }
    }

    private void surveillerArene() {
        ServerPlayer joueur = adversaire();
        if (joueur == null || !joueur.isAlive() || joueur.level() != level()
                || joueur.getY() < HAUTEUR_ARENE - 3 || joueur.distanceToSqr(this) > 64 * 64) {
            abandonner(joueur);
        } else if (getY() < HAUTEUR_ARENE - 3) {
            teleportTo(origine.getX() + 0.5, HAUTEUR_ARENE + 1, origine.getZ() + 0.5);
        } else if (getTarget() == null) {
            setTarget(joueur);
        }
    }

    /** Le combat s'arrête : le gardien retourne au cratère et récupère ses forces. */
    public void abandonner(ServerPlayer joueur) {
        if (origine == null) return;
        if (joueur != null && joueur.isAlive()) renvoyer(joueur, origine.offset(12, 0, 0));
        teleportTo(origine.getX() + 0.5, origine.getY(), origine.getZ() + 0.5);
        setHealth(getMaxHealth());
        setTarget(null);
        setLastHurtByMob(null);
        origine = null;
        challenger = null;
        repos = 200;
    }

    private ServerPlayer adversaire() {
        if (challenger == null || !(level() instanceof ServerLevel monde)) return null;
        return monde.getServer().getPlayerList().getPlayer(challenger);
    }

    public boolean combat(ServerPlayer joueur) {
        return origine != null && joueur.getUUID().equals(challenger);
    }

    private static void renvoyer(ServerPlayer joueur, BlockPos pos) {
        ServerLevel monde = joueur.serverLevel();
        int y = monde.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        joueur.teleportTo(monde, pos.getX() + 2.5, Math.max(y, pos.getY()), pos.getZ() + 0.5,
                joueur.getYRot(), 0.0F);
        joueur.fallDistance = 0;
    }

    static void batirArene(ServerLevel monde, BlockPos centre, boolean refuges) {
        int rayon = 24;
        for (int dx = -rayon - 1; dx <= rayon + 1; dx++) {
            for (int dz = -rayon - 1; dz <= rayon + 1; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > rayon + 1) continue;
                if (d > rayon) {
                    // muret, puis barrière invisible pour empêcher la chute
                    for (int dy = 0; dy <= 9; dy++) {
                        BlockState mur = dy <= 2 ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                                : Blocks.BARRIER.defaultBlockState();
                        monde.setBlockAndUpdate(centre.offset(dx, dy, dz), mur);
                    }
                    continue;
                }
                boolean cercle = Math.abs(d - 7) < 0.6 || Math.abs(d - 16) < 0.6;
                monde.setBlockAndUpdate(centre.offset(dx, 0, dz), cercle
                        ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                        : Blocks.POLISHED_BLACKSTONE.defaultBlockState());
                for (int dy = 1; dy <= 9; dy++) {
                    monde.setBlockAndUpdate(centre.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * 2 * i / 4;
            BlockPos pilier = centre.offset((int) Math.round(Math.cos(a) * 14), 0,
                    (int) Math.round(Math.sin(a) * 14));
            for (int dy = 1; dy <= 4; dy++) {
                monde.setBlockAndUpdate(pilier.above(dy), Blocks.POLISHED_BASALT.defaultBlockState());
            }
            monde.setBlockAndUpdate(pilier.above(5), Blocks.SOUL_LANTERN.defaultBlockState());
        }
        if (!refuges) return;
        for (int sx : new int[] {-13, 13}) {
            for (int sz : new int[] {-13, 13}) {
                batirRefuge(monde, centre.offset(sx, 0, sz), Integer.signum(sz));
            }
        }
    }

    /** Abri pour souffler et manger : l'entrée est trop étroite et trop basse pour le gardien. */
    private static void batirRefuge(ServerLevel monde, BlockPos centre, int cote) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean mur = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                boolean porte = dx == 0 && dz == -2 * cote;
                for (int dy = 1; dy <= 3; dy++) {
                    if (mur && !(porte && dy <= 2)) {
                        monde.setBlockAndUpdate(centre.offset(dx, dy, dz),
                                Blocks.DEEPSLATE_TILES.defaultBlockState());
                    }
                }
                monde.setBlockAndUpdate(centre.offset(dx, 4, dz), Blocks.DEEPSLATE_TILES.defaultBlockState());
            }
        }
        monde.setBlockAndUpdate(centre, Blocks.SHROOMLIGHT.defaultBlockState());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (origine != null) tag.putLong("origine", origine.asLong());
        if (challenger != null) tag.putUUID("challenger", challenger);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        origine = tag.contains("origine") ? BlockPos.of(tag.getLong("origine")) : null;
        challenger = tag.hasUUID("challenger") ? tag.getUUID("challenger") : null;
    }

    /** Dans l'arène, la défaite ne tue pas : le joueur est renvoyé au bord du cratère. */
    public static void register() {
        ServerLivingEntityEvents.ALLOW_DEATH.register((victime, source, montant) -> {
            if (!(victime instanceof ServerPlayer joueur)) return true;
            for (Gardien gardien : joueur.level().getEntitiesOfClass(Gardien.class,
                    joueur.getBoundingBox().inflate(64), g -> g.combat(joueur))) {
                joueur.setHealth(6.0F);
                joueur.clearFire();
                gardien.abandonner(joueur);
                joueur.sendSystemMessage(Component.literal("Vaincu... Le gardien t'épargne. Reviens plus fort."));
                return false;
            }
            return true;
        });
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
        ServerPlayer vainqueur = adversaire();
        boolean depuisArene = origine != null;
        if (depuisArene && !level().isClientSide) {
            teleportTo(origine.getX() + 0.5, origine.getY(), origine.getZ() + 0.5);
        }
        super.die(source);
        if (!(level() instanceof ServerLevel monde)) return;
        // ouvre l'épreuve d'or
        if (source.getEntity() instanceof ServerPlayer tueur) tueur.addTag("modkatana_vainqueur");
        if (depuisArene) {
            if (vainqueur != null && vainqueur.isAlive()) {
                renvoyer(vainqueur, origine);
                vainqueur.sendSystemMessage(Component.literal("Victoire ! Un coffre t'attend dans le cratère."));
            }
            origine = null;
            challenger = null;
        }
        ItemStack[] butin = {
                new ItemStack(ModContent.BOUSSOLE_FORGE),
                new ItemStack(ModContent.ECLAT),
                new ItemStack(ModContent.COEUR),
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
