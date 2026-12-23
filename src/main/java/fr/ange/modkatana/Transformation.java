package fr.ange.modkatana;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Le médaillon habille le chevalier pièce par pièce. Une pièce reste dans le médaillon
 * jusqu'au moment où elle est portée : rien ne se perd si la transformation est coupée.
 */
public class Transformation {
    private static final EquipmentSlot[] ORDRE =
            {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
    private static final int INTERVALLE = 14;
    private static final Map<UUID, Integer> EN_COURS = new HashMap<>();

    private static Item piece(EquipmentSlot emplacement) {
        return switch (emplacement) {
            case HEAD -> ModContent.CASQUE;
            case CHEST -> ModContent.PLASTRON;
            case LEGS -> ModContent.JAMBIERES;
            default -> ModContent.BOTTES;
        };
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ActivationPayload.TYPE,
                (payload, context) -> activer(context.player()));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer joueur : server.getPlayerList().getPlayers()) {
                Integer age = EN_COURS.get(joueur.getUUID());
                if (age == null) continue;
                if (!joueur.isAlive() || !avancer(joueur, age)) EN_COURS.remove(joueur.getUUID());
                else EN_COURS.put(joueur.getUUID(), age + 1);
            }
        });
    }

    public static void declarerPaquets() {
        PayloadTypeRegistry.playC2S().register(ActivationPayload.TYPE, ActivationPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(TransformationPayload.TYPE, TransformationPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(EtatPayload.TYPE, EtatPayload.CODEC);
    }

    private static ItemStack medaillon(ServerPlayer joueur) {
        for (int i = 0; i < joueur.getInventory().getContainerSize(); i++) {
            ItemStack stack = joueur.getInventory().getItem(i);
            if (stack.is(ModContent.MEDAILLON)) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static void activer(ServerPlayer joueur) {
        if (joueur.isSpectator() || EN_COURS.containsKey(joueur.getUUID())) return;
        if (!Voies.estChevalier(joueur)) {
            dire(joueur, "Seul un chevalier peut éveiller le médaillon");
            return;
        }
        ItemStack medaillon = medaillon(joueur);
        if (medaillon.isEmpty()) {
            if (!Coffret.rappeler(joueur)) dire(joueur, "Tu n'as pas ton médaillon sur toi");
        } else if (!MedaillonItem.contenu(medaillon).isEmpty()) {
            EN_COURS.put(joueur.getUUID(), 0);
            joueur.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 3, false, false));
            joueur.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 4, false, false));
            ServerPlayNetworking.send(joueur, TransformationPayload.INSTANCE);
        } else {
            ranger(joueur, medaillon);
        }
    }

    /** Range les pièces portées dans le médaillon. */
    private static void ranger(ServerPlayer joueur, ItemStack medaillon) {
        List<ItemStack> pieces = MedaillonItem.contenu(medaillon);
        for (EquipmentSlot emplacement : ORDRE) {
            ItemStack porte = joueur.getItemBySlot(emplacement);
            if (porte.is(piece(emplacement))) {
                pieces.add(porte.copy());
                joueur.setItemSlot(emplacement, ItemStack.EMPTY);
            }
        }
        if (pieces.isEmpty()) {
            dire(joueur, "Le médaillon est vide : porte l'armure pour la ranger");
            return;
        }
        MedaillonItem.remplir(medaillon, pieces);
        joueur.level().playSound(null, joueur.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(),
                SoundSource.PLAYERS, 1.0F, 0.8F);
        dire(joueur, "L'armure rejoint le médaillon");
    }

    /** Renvoie false quand la transformation est terminée. */
    private static boolean avancer(ServerPlayer joueur, int age) {
        double angle = age * 0.45;
        for (int i = 0; i < 3; i++) {
            double a = angle + i * Math.PI * 2 / 3;
            joueur.serverLevel().sendParticles(ParticleTypes.END_ROD, joueur.getX() + Math.cos(a),
                    joueur.getY() + (age % 56) / 28.0, joueur.getZ() + Math.sin(a), 1, 0, 0, 0, 0);
        }
        if (age % INTERVALLE != 0) return true;
        int etape = age / INTERVALLE;
        if (etape < ORDRE.length) {
            equiper(joueur, ORDRE[etape]);
            return true;
        }
        joueur.serverLevel().sendParticles(ParticleTypes.FLASH, joueur.getX(), joueur.getY() + 1, joueur.getZ(),
                1, 0, 0, 0, 0);
        joueur.level().playSound(null, joueur.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 1.0F, 1.4F);
        return false;
    }

    private static void equiper(ServerPlayer joueur, EquipmentSlot emplacement) {
        ItemStack medaillon = medaillon(joueur);
        if (medaillon.isEmpty()) return;
        List<ItemStack> pieces = MedaillonItem.contenu(medaillon);
        for (int i = 0; i < pieces.size(); i++) {
            if (!(pieces.get(i).getItem() instanceof ArmorItem armure) || armure.getEquipmentSlot() != emplacement) {
                continue;
            }
            ItemStack nouvelle = pieces.remove(i);
            MedaillonItem.remplir(medaillon, pieces);
            ItemStack ancienne = joueur.getItemBySlot(emplacement).copy();
            joueur.setItemSlot(emplacement, nouvelle);
            if (!ancienne.isEmpty() && !joueur.getInventory().add(ancienne)) joueur.drop(ancienne, false);
            joueur.level().playSound(null, joueur.blockPosition(), SoundEvents.ARMOR_EQUIP_GOLD.value(),
                    SoundSource.PLAYERS, 1.0F, 1.0F + emplacement.getIndex() * 0.15F);
            return;
        }
    }

    private static void dire(ServerPlayer joueur, String texte) {
        joueur.displayClientMessage(Component.literal(texte), true);
    }
}
