package fr.ange.modkatana;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;

/** Pointe vers le cratère. Clic droit : distance restante. */
public class BoussoleItem extends Item {
    public BoussoleItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level instanceof ServerLevel server && !stack.has(DataComponents.LODESTONE_TRACKER)) {
            GlobalPos cible = GlobalPos.of(Level.OVERWORLD, Cratere.get(server.getServer()).position());
            stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(cible), false));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            String message = "L'étoile ne se lit qu'à la surface";
            if (level.dimension() == Level.OVERWORLD) {
                BlockPos cible = Cratere.get(server.getServer()).position();
                double distance = Math.hypot(player.getX() - cible.getX(), player.getZ() - cible.getZ());
                message = "Cratère à " + (int) distance + " blocs";
            }
            player.displayClientMessage(Component.literal(message), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
