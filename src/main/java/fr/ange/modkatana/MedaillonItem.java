package fr.ange.modkatana;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;

/** Garde les pièces d'armure rangées, avec leur usure et leurs enchantements. */
public class MedaillonItem extends Item {
    public MedaillonItem(Properties properties) {
        super(properties);
    }

    public static List<ItemStack> contenu(ItemStack medaillon) {
        ItemContainerContents contenu = medaillon.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        return new ArrayList<>(contenu.nonEmptyStream().map(ItemStack::copy).toList());
    }

    public static void remplir(ItemStack medaillon, List<ItemStack> pieces) {
        medaillon.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(pieces));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Pièces rangées : " + contenu(stack).size() + " / 4")
                .withStyle(ChatFormatting.GOLD));
    }
}
