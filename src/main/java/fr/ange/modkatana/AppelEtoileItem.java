package fr.ange.modkatana;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** Fait tomber une météorite devant le joueur : cratère, gardien et forgeron. */
public class AppelEtoileItem extends Item {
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
        Cratere.generer(server, new BlockPos(x, y - 1, z));

        server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 4, 2, 1, 2, 0);
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4.0F, 0.8F);
        player.displayClientMessage(Component.literal("Une météorite vient de tomber devant toi"), false);
        stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }
}
