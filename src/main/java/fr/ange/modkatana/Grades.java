package fr.ange.modkatana;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/** Grades de l'armure : 0 bronze, 1 argent, 2 or. Le grade appartient au chevalier. */
public class Grades {
    public static final String ARGENT = "modkatana_argent";
    public static final String OR = "modkatana_or";
    public static final String[] NOMS = {"Bronze", "Argent", "Or"};

    public static int grade(Player joueur) {
        if (joueur.getTags().contains(OR)) return 2;
        return joueur.getTags().contains(ARGENT) ? 1 : 0;
    }

    public static boolean estArmure(ItemStack stack) {
        return stack.is(ModContent.CASQUE) || stack.is(ModContent.PLASTRON)
                || stack.is(ModContent.JAMBIERES) || stack.is(ModContent.BOTTES);
    }

    public static boolean armureComplete(Player joueur) {
        return joueur.getItemBySlot(EquipmentSlot.HEAD).is(ModContent.CASQUE)
                && joueur.getItemBySlot(EquipmentSlot.CHEST).is(ModContent.PLASTRON)
                && joueur.getItemBySlot(EquipmentSlot.LEGS).is(ModContent.JAMBIERES)
                && joueur.getItemBySlot(EquipmentSlot.FEET).is(ModContent.BOTTES);
    }

    /** La couleur de l'armure suit le grade (lu par le rendu et les icônes). */
    public static void marquer(ItemStack stack, int grade) {
        if (grade == 0) {
            stack.remove(DataComponents.CUSTOM_MODEL_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(grade));
        }
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 5 != 0) return;
            for (ServerPlayer joueur : server.getPlayerList().getPlayers()) {
                if (!Voies.estChevalier(joueur)) continue;
                int grade = grade(joueur);
                for (int i = 0; i < joueur.getInventory().getContainerSize(); i++) {
                    ItemStack stack = joueur.getInventory().getItem(i);
                    if (estArmure(stack)) marquer(stack, grade);
                }
                int bonus = armureComplete(joueur) ? grade * 2 : 0;
                renforcer(joueur, Attributes.ARMOR, "grade_armure", bonus);
                renforcer(joueur, Attributes.ARMOR_TOUGHNESS, "grade_solidite", bonus);
            }
        });
    }

    private static void renforcer(ServerPlayer joueur, Holder<Attribute> attribut, String nom, int bonus) {
        AttributeInstance valeur = joueur.getAttribute(attribut);
        if (valeur == null) return;
        if (bonus == 0) {
            valeur.removeModifier(ModKatana.id(nom));
        } else {
            valeur.addOrUpdateTransientModifier(
                    new AttributeModifier(ModKatana.id(nom), bonus, AttributeModifier.Operation.ADD_VALUE));
        }
    }
}
