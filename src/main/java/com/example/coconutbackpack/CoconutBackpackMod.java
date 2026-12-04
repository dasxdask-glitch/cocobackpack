package com.example.coconutbackpack;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.resources.ResourceLocation;

@Mod(CoconutBackpackMod.MODID)
public class CoconutBackpackMod {
    public static final String MODID = "coconutbackpack";
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final RegistryObject<EntityType<CompanionBee>> COMPANION_BEE = ENTITIES.register("companion_bee",
            () -> EntityType.Builder.<CompanionBee>of(CompanionBee::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.6F).clientTrackingRange(8).build(MODID + ":companion_bee"));
    public static final RegistryObject<Item> GUIDEBOOK = ITEMS.register("guidebook",
            () -> new GuidebookItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> ROYAL_JELLY = ITEMS.register("royal_jelly",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> PORTABLE_HIVE = ITEMS.register("portable_hive",
            () -> new PortableHiveItem(new Item.Properties().stacksTo(1)));

    public static final ArmorMaterial COCONUT_MATERIAL = new ArmorMaterial() {
        @Override public int getDurabilityForType(ArmorItem.Type type) { return type == ArmorItem.Type.CHESTPLATE ? 820 : 0; }
        @Override public int getDefenseForType(ArmorItem.Type type) { return type == ArmorItem.Type.CHESTPLATE ? 10 : 0; }
        @Override public int getEnchantmentValue() { return 18; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(net.minecraft.world.item.Items.BROWN_DYE, net.minecraft.world.item.Items.NETHERITE_INGOT); }
        @Override public String getName() { return MODID + ":coconut"; }
        @Override public float getToughness() { return 4.0F; }
        @Override public float getKnockbackResistance() { return 0.12F; }
    };

    public static final RegistryObject<Item> COCONUT_BACKPACK = ITEMS.register("coconut_backpack",
            () -> new CoconutBackpackItem(COCONUT_MATERIAL, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().stacksTo(1).fireResistant()));

    public static final ArmorMaterial DEMON_MATERIAL = new ArmorMaterial() {
        @Override public int getDurabilityForType(ArmorItem.Type type) { return type == ArmorItem.Type.HELMET ? 650 : 0; }
        @Override public int getDefenseForType(ArmorItem.Type type) { return type == ArmorItem.Type.HELMET ? 4 : 0; }
        @Override public int getEnchantmentValue() { return 18; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(net.minecraft.world.item.Items.BLAZE_POWDER, net.minecraft.world.item.Items.NETHERITE_INGOT); }
        @Override public String getName() { return MODID + ":demon"; }
        @Override public float getToughness() { return 4.0F; }
        @Override public float getKnockbackResistance() { return 0.12F; }
    };

    public static final RegistryObject<Item> DEMON_MASK = ITEMS.register("demon_mask",
            () -> new DemonMaskItem(DEMON_MATERIAL, ArmorItem.Type.HELMET,
                    new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<Item> DARK_SCYTHE = ITEMS.register("dark_scythe",
            () -> new DarkScytheItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final ArmorMaterial FIRE_BOOTS_MATERIAL = new ArmorMaterial() {
        @Override public int getDurabilityForType(ArmorItem.Type type) { return type == ArmorItem.Type.BOOTS ? 700 : 0; }
        @Override public int getDefenseForType(ArmorItem.Type type) { return type == ArmorItem.Type.BOOTS ? 4 : 0; }
        @Override public int getEnchantmentValue() { return 18; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(net.minecraft.world.item.Items.BLAZE_POWDER, net.minecraft.world.item.Items.NETHERITE_INGOT); }
        @Override public String getName() { return MODID + ":fire_boots"; }
        @Override public float getToughness() { return 4.0F; }
        @Override public float getKnockbackResistance() { return 0.12F; }
    };

    public static final RegistryObject<Item> FIRE_BOOTS = ITEMS.register("fire_boots",
            () -> new FireBootsItem(FIRE_BOOTS_MATERIAL, ArmorItem.Type.BOOTS,
                    new Item.Properties().stacksTo(1).fireResistant()));

    public static final ArmorMaterial BELT_MATERIAL = new ArmorMaterial() {
        @Override public int getDurabilityForType(ArmorItem.Type type) { return type == ArmorItem.Type.LEGGINGS ? 790 : 0; }
        @Override public int getDefenseForType(ArmorItem.Type type) { return type == ArmorItem.Type.LEGGINGS ? 7 : 0; }
        @Override public int getEnchantmentValue() { return 18; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(net.minecraft.world.item.Items.HONEYCOMB, net.minecraft.world.item.Items.NETHERITE_INGOT); }
        @Override public String getName() { return MODID + ":coconut_belt"; }
        @Override public float getToughness() { return 4.0F; }
        @Override public float getKnockbackResistance() { return 0.12F; }
    };
    public static final RegistryObject<Item> COCONUT_BELT = ITEMS.register("coconut_belt",
            () -> new CoconutBeltItem(BELT_MATERIAL, ArmorItem.Type.LEGGINGS, new Item.Properties().stacksTo(1).fireResistant()));

    private static ArmorMaterial blueMaterial(String name, ArmorItem.Type slot, int durability) {
        return new ArmorMaterial() {
            @Override public int getDurabilityForType(ArmorItem.Type type) { return type == slot ? durability : 0; }
            @Override public int getDefenseForType(ArmorItem.Type type) { return type == slot ? 4 : 0; }
            @Override public int getEnchantmentValue() { return 18; }
            @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_DIAMOND; }
            @Override public Ingredient getRepairIngredient() { return Ingredient.of(net.minecraft.world.item.Items.PRISMARINE_CRYSTALS, net.minecraft.world.item.Items.NETHERITE_INGOT); }
            @Override public String getName() { return MODID + ":" + name; }
            @Override public float getToughness() { return 4.0F; }
            @Override public float getKnockbackResistance() { return 0.12F; }
        };
    }
    public static final RegistryObject<Item> DIAMOND_MASK = ITEMS.register("diamond_mask",
            () -> new DiamondMaskItem(blueMaterial("diamond_mask", ArmorItem.Type.HELMET, 650),
                    ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1).fireResistant()));
    public static final RegistryObject<Item> BUBBLE_BOOTS = ITEMS.register("bubble_boots",
            () -> new BubbleBootsItem(blueMaterial("bubble_boots", ArmorItem.Type.BOOTS, 700),
                    ArmorItem.Type.BOOTS, new Item.Properties().stacksTo(1).fireResistant()));
    public static final RegistryObject<Item> TIDE_POPPER = ITEMS.register("tide_popper",
            () -> new TidePopperItem(new Item.Properties().stacksTo(1).fireResistant()));

    private static final DeferredRegister<com.mojang.serialization.Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MODID);
    static { LOOT_MODIFIERS.register("bee_fortune", () -> BeeFortuneLoot.CODEC); }

    public CoconutBackpackMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        LOOT_MODIFIERS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(this::attributes);
        AbilityHudNetwork.register();
        HiveNetwork.register();
        modBus.addListener(this::addCreative);
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(COMPANION_BEE.get(), CompanionBee.createAttributes().build());
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(GUIDEBOOK);
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(ROYAL_JELLY);
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(COCONUT_BACKPACK);
            event.accept(COCONUT_BELT);
            event.accept(DEMON_MASK);
            event.accept(DARK_SCYTHE);
            event.accept(FIRE_BOOTS);
            event.accept(PORTABLE_HIVE);
            event.accept(DIAMOND_MASK);
            event.accept(BUBBLE_BOOTS);
            event.accept(TIDE_POPPER);
        }
    }
}
