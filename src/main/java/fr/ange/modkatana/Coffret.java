package fr.ange.modkatana;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;

/** L'armure est liée au chevalier : à sa mort elle attend ici qu'il la rappelle. */
public class Coffret extends SavedData {
    private final CompoundTag gardes;

    private Coffret(CompoundTag gardes) {
        this.gardes = gardes;
    }

    private static Coffret de(ServerPlayer joueur) {
        Factory<Coffret> fabrique = new Factory<>(() -> new Coffret(new CompoundTag()),
                (tag, registres) -> new Coffret(tag.getCompound("gardes").copy()), DataFixTypes.LEVEL);
        return joueur.getServer().overworld().getDataStorage().computeIfAbsent(fabrique, "modkatana_coffret");
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registres) {
        tag.put("gardes", gardes.copy());
        return tag;
    }

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DEATH.register((victime, source, montant) -> {
            if (victime instanceof ServerPlayer joueur && Voies.estChevalier(joueur)
                    && !joueur.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
                garder(joueur);
            }
            return true;
        });
    }

    private static boolean estArmure(ItemStack stack) {
        return stack.is(ModContent.CASQUE) || stack.is(ModContent.PLASTRON)
                || stack.is(ModContent.JAMBIERES) || stack.is(ModContent.BOTTES);
    }

    private static void garder(ServerPlayer joueur) {
        Coffret coffret = de(joueur);
        String cle = joueur.getStringUUID();
        ItemStack garde = coffret.gardes.contains(cle)
                ? ItemStack.parseOptional(joueur.registryAccess(), coffret.gardes.getCompound(cle))
                : ItemStack.EMPTY;
        List<ItemStack> pieces = garde.isEmpty() ? new ArrayList<>() : MedaillonItem.contenu(garde);
        boolean trouve = false;

        for (int i = 0; i < joueur.getInventory().getContainerSize(); i++) {
            ItemStack stack = joueur.getInventory().getItem(i);
            if (stack.is(ModContent.MEDAILLON)) {
                pieces.addAll(MedaillonItem.contenu(stack));
                if (garde.isEmpty()) garde = stack.copy();
            } else if (estArmure(stack)) {
                pieces.add(stack.copy());
            } else {
                continue;
            }
            joueur.getInventory().setItem(i, ItemStack.EMPTY);
            trouve = true;
        }
        if (!trouve) return;

        if (garde.isEmpty()) garde = new ItemStack(ModContent.MEDAILLON);
        MedaillonItem.remplir(garde, pieces);
        coffret.gardes.put(cle, (CompoundTag) garde.save(joueur.registryAccess()));
        coffret.setDirty();
    }

    /** Rend le médaillon gardé. Renvoie false s'il n'y en a pas. */
    public static boolean rappeler(ServerPlayer joueur) {
        Coffret coffret = de(joueur);
        String cle = joueur.getStringUUID();
        if (!coffret.gardes.contains(cle)) return false;
        ItemStack medaillon = ItemStack.parseOptional(joueur.registryAccess(), coffret.gardes.getCompound(cle));
        coffret.gardes.remove(cle);
        coffret.setDirty();
        if (medaillon.isEmpty()) return false;
        if (!joueur.getInventory().add(medaillon)) joueur.drop(medaillon, false);
        joueur.sendSystemMessage(Component.literal("Le médaillon te revient. Appuie encore sur G pour revêtir l'armure."));
        return true;
    }
}
