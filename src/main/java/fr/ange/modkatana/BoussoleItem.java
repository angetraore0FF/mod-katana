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

/** Pointe vers le cratère ou vers la forge, et brille à l'approche. Clic droit : distance. */
public class BoussoleItem extends Item {
    private final boolean forge;

    public BoussoleItem(boolean forge, Properties properties) {
        super(properties);
        this.forge = forge;
    }

    private BlockPos cible(ServerLevel monde) {
        Cratere cratere = Cratere.get(monde.getServer());
        return forge ? cratere.positionForge() : cratere.position();
    }

    /** 0 (loin) à 3 (tout près). */
    public static int proximite(double distance) {
        return distance > 200 ? 0 : distance > 100 ? 1 : distance > 40 ? 2 : 3;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(level instanceof ServerLevel server)) return;
        BlockPos cible = cible(server);
        if (!stack.has(DataComponents.LODESTONE_TRACKER)) {
            stack.set(DataComponents.LODESTONE_TRACKER,
                    new LodestoneTracker(Optional.of(GlobalPos.of(Level.OVERWORLD, cible)), false));
        }
        boolean tresProche = level.dimension() == Level.OVERWORLD
                && proximite(Math.hypot(entity.getX() - cible.getX(), entity.getZ() - cible.getZ())) == 3;
        if (tresProche != stack.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE)) {
            if (tresProche) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            else stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            String message = "L'étoile ne se lit qu'à la surface";
            if (level.dimension() == Level.OVERWORLD) {
                BlockPos cible = cible(server);
                double distance = Math.hypot(player.getX() - cible.getX(), player.getZ() - cible.getZ());
                message = (forge ? "Forge à " : "Cratère à ") + (int) distance + " blocs";
            }
            player.displayClientMessage(Component.literal(message), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
