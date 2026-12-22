package fr.ange.modkatana;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public class RuneItem extends Item {
    private final String rune;

    public RuneItem(String rune, Properties properties) {
        super(properties);
        this.rune = rune;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack autre = player.getItemInHand(
                hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (!autre.is(ModContent.KATANA)) {
            player.displayClientMessage(Component.literal("Tiens ton katana dans l'autre main"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (KatanaItem.aRune(autre, rune) || KatanaItem.nombreRunes(autre) >= KatanaItem.MAX_RUNES) {
            player.displayClientMessage(Component.literal("Cette rune ne peut pas être ajoutée"), true);
            return InteractionResultHolder.fail(stack);
        }
        CustomData.update(DataComponents.CUSTOM_DATA, autre, tag -> tag.putBoolean("rune_" + rune, true));
        stack.shrink(1);
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
        return InteractionResultHolder.consume(stack);
    }
}
