package com.otectus.plantfiber.registry;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import com.otectus.plantfiber.item.ConfigurableBedItem;
import com.otectus.plantfiber.item.GrassArmorItem;
import com.otectus.plantfiber.item.HealingConsumableItem;
import com.otectus.plantfiber.item.RopeBlockItem;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.UseAnim;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PlantFiberMod.MODID);

    public static final DeferredItem<Item> PLANT_FIBER = ITEMS.register("plant_fiber",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> PLANT_MESH = ITEMS.register("plant_mesh",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> REINFORCED_FIBERS = ITEMS.register("reinforced_fibers",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<HealingConsumableItem> GRASS_BANDAGE = ITEMS.register("grass_bandage",
            () -> new HealingConsumableItem(new Item.Properties(),
                    MobEffects.REGENERATION,
                    GameplayConfigSnapshot::enableBandage,
                    GameplayConfigSnapshot::bandageRegenDurationTicks,
                    GameplayConfigSnapshot::bandageRegenAmplifier,
                    GameplayConfigSnapshot::bandageCooldownTicks,
                    24,
                    UseAnim.BOW));

    public static final DeferredItem<HealingConsumableItem> GRASS_PLASTER = ITEMS.register("grass_plaster",
            () -> new HealingConsumableItem(new Item.Properties(),
                    MobEffects.REGENERATION,
                    GameplayConfigSnapshot::enablePlaster,
                    GameplayConfigSnapshot::plasterRegenDurationTicks,
                    GameplayConfigSnapshot::plasterRegenAmplifier,
                    GameplayConfigSnapshot::plasterCooldownTicks,
                    24,
                    UseAnim.BOW));

    // Each piece carries a constant leather baseline (55/80/75/65) as its MAX_DAMAGE component; the
    // configured multiplier is applied per stack by GrassArmorItem#getMaxDamage, never at registration.
    public static final DeferredItem<GrassArmorItem> GRASS_HELMET = ITEMS.register("grass_helmet",
            () -> grassArmor(ArmorItem.Type.HELMET));

    public static final DeferredItem<GrassArmorItem> GRASS_CHESTPLATE = ITEMS.register("grass_chestplate",
            () -> grassArmor(ArmorItem.Type.CHESTPLATE));

    public static final DeferredItem<GrassArmorItem> GRASS_LEGGINGS = ITEMS.register("grass_leggings",
            () -> grassArmor(ArmorItem.Type.LEGGINGS));

    public static final DeferredItem<GrassArmorItem> GRASS_BOOTS = ITEMS.register("grass_boots",
            () -> grassArmor(ArmorItem.Type.BOOTS));

    public static final DeferredItem<BlockItem> GRASS_FIBER_BLOCK_ITEM = ITEMS.register("grass_fiber_block",
            () -> new BlockItem(ModBlocks.GRASS_FIBER_BLOCK.get(), new Item.Properties()));

    public static final DeferredItem<ConfigurableBedItem> GRASS_BED_ITEM = ITEMS.register("grass_bed",
            () -> new ConfigurableBedItem(ModBlocks.GRASS_BED.get(), new Item.Properties()));

    public static final DeferredItem<RopeBlockItem> ROPE_ITEM = ITEMS.register("rope",
            () -> new RopeBlockItem(ModBlocks.ROPE.get(), new Item.Properties()));

    private ModItems() {
    }

    private static GrassArmorItem grassArmor(ArmorItem.Type type) {
        return new GrassArmorItem(ModArmorMaterials.GRASS, type, new Item.Properties()
                .durability(type.getDurability(GrassArmorItem.LEATHER_DURABILITY_FACTOR)));
    }
}
