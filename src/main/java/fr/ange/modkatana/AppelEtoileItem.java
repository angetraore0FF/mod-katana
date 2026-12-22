package fr.ange.modkatana;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Fait tomber une météorite devant le joueur : cratère, gardien et forgeron. */
public class AppelEtoileItem extends Item {
    private static final int RAYON = 6;

    public AppelEtoileItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) {
            return InteractionResultHolder.success(stack);
        }
        if (level.dimension() != Level.OVERWORLD) {
            player.displayClientMessage(Component.literal("Les étoiles ne répondent qu'à la surface"), true);
            return InteractionResultHolder.fail(stack);
        }
        int x = player.getBlockX() + player.getDirection().getStepX() * 20;
        int z = player.getBlockZ() + player.getDirection().getStepZ() * 20;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        creuser(server, new BlockPos(x, y - 1, z));

        invoquer(server, ModContent.GARDIEN.create(server), x + 0.5, y - 3, z + 0.5);
        int fx = x - player.getDirection().getStepX() * (RAYON + 2);
        int fz = z - player.getDirection().getStepZ() * (RAYON + 2);
        invoquer(server, ModContent.FORGERON.create(server), fx + 0.5,
                level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz), fz + 0.5);

        server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 4, 2, 1, 2, 0);
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4.0F, 0.8F);
        player.displayClientMessage(Component.literal("Une météorite vient de tomber devant toi"), false);
        stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    private static void invoquer(ServerLevel level, Mob mob, double x, double y, double z) {
        if (mob == null) return;
        mob.moveTo(x, y, z, 0, 0);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
    }

    private static void creuser(ServerLevel level, BlockPos centre) {
        for (int dx = -RAYON; dx <= RAYON; dx++) {
            for (int dz = -RAYON; dz <= RAYON; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > RAYON) continue;
                int profondeur = (int) Math.round((1 - distance / RAYON) * 3);
                for (int dy = 5; dy > -profondeur; dy--) {
                    poser(level, centre.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
                BlockState fond = level.random.nextInt(5) == 0
                        ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
                if (distance < 2.5 && level.random.nextBoolean()) {
                    fond = ModContent.MINERAI.defaultBlockState();
                }
                poser(level, centre.offset(dx, -profondeur, dz), fond);
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            poser(level, centre.offset(dx, -3, 2), ModContent.MINERAI.defaultBlockState());
        }
    }

    /** Ne touche ni aux coffres ni aux blocs incassables. */
    private static void poser(ServerLevel level, BlockPos pos, BlockState state) {
        BlockState actuel = level.getBlockState(pos);
        if (actuel.hasBlockEntity() || actuel.getDestroySpeed(level, pos) < 0) return;
        level.setBlockAndUpdate(pos, state);
    }
}
