package fr.ange.modkatana;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class ModContent {
    private static final List<Item> ITEMS = new ArrayList<>();

    public static Item METAL, ECLAT, RUNE_FEU, RUNE_GIVRE, APPEL, KATANA, BOUSSOLE, BOUSSOLE_FORGE, MEDAILLON, SCEAU, COEUR;
    public static Item CASQUE, PLASTRON, JAMBIERES, BOTTES;
    public static Block MINERAI;
    public static EntityType<Forgeron> FORGERON;
    public static EntityType<Gardien> GARDIEN;

    private static Item item(String name, Item item) {
        Registry.register(BuiltInRegistries.ITEM, ModKatana.id(name), item);
        ITEMS.add(item);
        return item;
    }

    private static Item armor(String name, Holder<ArmorMaterial> material, ArmorItem.Type type) {
        return item(name, new ArmorItem(material, type, new Item.Properties().durability(type.getDurability(30))));
    }

    public static void register() {
        METAL = item("metal_meteorite", new Item(new Item.Properties()));
        COEUR = item("coeur_etoile", new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
        ECLAT = item("eclat_gardien", new Item(new Item.Properties()));
        RUNE_FEU = item("rune_feu", new RuneItem("feu", new Item.Properties().stacksTo(16)));
        RUNE_GIVRE = item("rune_givre", new RuneItem("givre", new Item.Properties().stacksTo(16)));
        APPEL = item("appel_etoile", new AppelEtoileItem(new Item.Properties().stacksTo(16)));
        BOUSSOLE = item("boussole_stellaire", new BoussoleItem(false, new Item.Properties().stacksTo(1)));
        BOUSSOLE_FORGE = item("boussole_forge", new BoussoleItem(true, new Item.Properties().stacksTo(1)));
        SCEAU = item("sceau_epreuve", new SceauItem(new Item.Properties().stacksTo(1)));
        MEDAILLON = item("medaillon_lion", new MedaillonItem(new Item.Properties().stacksTo(1)));
        KATANA = item("katana_meteorite", new KatanaItem(new Item.Properties()
                .attributes(SwordItem.createAttributes(Tiers.DIAMOND, 3, -2.0F))));

        MINERAI = Registry.register(BuiltInRegistries.BLOCK, ModKatana.id("minerai_meteorite"),
                new Block(BlockBehaviour.Properties.of().strength(3.0F, 6.0F).requiresCorrectToolForDrops()
                        .lightLevel(state -> 7).sound(SoundType.ANCIENT_DEBRIS)));
        item("minerai_meteorite", new BlockItem(MINERAI, new Item.Properties()));

        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.HELMET, 3);
        defense.put(ArmorItem.Type.CHESTPLATE, 7);
        defense.put(ArmorItem.Type.LEGGINGS, 6);
        defense.put(ArmorItem.Type.BOOTS, 3);
        defense.put(ArmorItem.Type.BODY, 7);
        Holder<ArmorMaterial> lion = Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, ModKatana.id("lion"),
                new ArmorMaterial(defense, 15, SoundEvents.ARMOR_EQUIP_GOLD, () -> Ingredient.of(METAL),
                        List.of(new ArmorMaterial.Layer(ModKatana.id("lion"))), 2.0F, 0.05F));
        CASQUE = armor("casque_lion", lion, ArmorItem.Type.HELMET);
        PLASTRON = armor("plastron_lion", lion, ArmorItem.Type.CHESTPLATE);
        JAMBIERES = armor("jambieres_lion", lion, ArmorItem.Type.LEGGINGS);
        BOTTES = armor("bottes_lion", lion, ArmorItem.Type.BOOTS);

        FORGERON = Registry.register(BuiltInRegistries.ENTITY_TYPE, ModKatana.id("forgeron"),
                EntityType.Builder.of(Forgeron::new, MobCategory.MISC).sized(0.6F, 1.95F).build("forgeron"));
        GARDIEN = Registry.register(BuiltInRegistries.ENTITY_TYPE, ModKatana.id("gardien"),
                EntityType.Builder.of(Gardien::new, MobCategory.MONSTER).sized(1.5F, 3.4F).build("gardien"));
        FabricDefaultAttributeRegistry.register(FORGERON, Forgeron.attributs());
        FabricDefaultAttributeRegistry.register(GARDIEN, Gardien.attributs());

        CreativeModeTab tab = FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.modkatana"))
                .icon(() -> new ItemStack(KATANA))
                .displayItems((params, output) -> ITEMS.forEach(output::accept))
                .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ModKatana.id("onglet"), tab);
    }
}
