package fr.ange.modkatana;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public class Forgeron extends PathfinderMob {
    private static final int METAL = 2;
    private static final int ECLAT = 1;
    private static final int TRIBUT = 10;

    public Forgeron(EntityType<? extends Forgeron> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setCustomName(Component.literal("Forgeron des étoiles"));
        setCustomNameVisible(true);
    }

    public static AttributeSupplier.Builder attributs() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;

        ItemStack lame = player.getMainHandItem();
        if (!player.isShiftKeyDown() && Voies.estSabreur(player) && Quetes.ouvertes(lame)) {
            Quetes.parler(player, lame);
            return InteractionResult.CONSUME;
        }
        if (!lame.is(ModContent.KATANA) || !player.isShiftKeyDown()) {
            dire(player, "Contre " + METAL + " métaux de météorite, " + ECLAT + " éclat de gardien et "
                    + TRIBUT + " niveaux, je te forge une autre lame. Le sort choisit. "
                    + "Accroupis-toi et parle-moi, katana en main. Un cœur d'étoile dans l'autre main force le destin.");
            return InteractionResult.CONSUME;
        }
        if (player.getInventory().countItem(ModContent.METAL) < METAL
                || player.getInventory().countItem(ModContent.ECLAT) < ECLAT
                || player.experienceLevel < TRIBUT) {
            dire(player, "Il te manque des ingrédients ou des niveaux.");
            return InteractionResult.CONSUME;
        }
        retirer(player, ModContent.METAL, METAL);
        retirer(player, ModContent.ECLAT, ECLAT);
        player.giveExperienceLevels(-TRIBUT);
        if (KatanaItem.aRune(lame, "feu")) rendre(player, new ItemStack(ModContent.RUNE_FEU));
        if (KatanaItem.aRune(lame, "givre")) rendre(player, new ItemStack(ModContent.RUNE_GIVRE));

        int tirage = random.nextInt(100);
        // le cœur d'étoile tenu dans l'autre main : 35 / 50 / 15 au lieu de 65 / 28 / 7
        boolean catalyse = player.getOffhandItem().is(ModContent.COEUR);
        if (catalyse) player.getOffhandItem().shrink(1);
        int commun = catalyse ? 35 : 65;
        int rare = catalyse ? 50 : 28;
        int rarete = tirage < commun ? 0 : tirage < commun + rare ? 1 : 2;
        int energie = KatanaItem.data(lame).getInt("energie");
        ItemStack neuve = new ItemStack(ModContent.KATANA);
        CustomData.update(DataComponents.CUSTOM_DATA, neuve, tag -> {
            tag.putInt("rarete", rarete);
            tag.putInt("energie", energie);
            if (Quetes.trempe(player)) tag.putBoolean("trempe", true);
        });
        player.setItemInHand(InteractionHand.MAIN_HAND, neuve);
        level().playSound(null, blockPosition(), SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 1.0F, 1.0F);
        dire(player, new String[] {"Une lame commune.", "Une lame rare !", "Une lame légendaire !"}[rarete]);
        return InteractionResult.CONSUME;
    }

    private static void dire(Player player, String texte) {
        player.displayClientMessage(Component.literal("Forgeron : " + texte), false);
    }

    private static void retirer(Player player, Item item, int nombre) {
        player.getInventory().clearOrCountMatchingItems(s -> s.is(item), nombre, player.inventoryMenu.getCraftSlots());
    }

    private static void rendre(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }
}
