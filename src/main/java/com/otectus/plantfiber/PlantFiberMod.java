package com.otectus.plantfiber;

import com.mojang.logging.LogUtils;
import com.otectus.plantfiber.config.PlantFiberConfig;
import com.otectus.plantfiber.registry.ModArmorMaterials;
import com.otectus.plantfiber.registry.ModBlockEntities;
import com.otectus.plantfiber.registry.ModBlocks;
import com.otectus.plantfiber.registry.ModConditions;
import com.otectus.plantfiber.registry.ModCreativeTabs;
import com.otectus.plantfiber.registry.ModEntities;
import com.otectus.plantfiber.registry.ModItems;
import com.otectus.plantfiber.registry.ModLootModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(PlantFiberMod.MODID)
public class PlantFiberMod {
    public static final String MODID = "plantfiber";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PlantFiberMod(IEventBus modBus, ModContainer container) {
        // Every registration is unconditional: disabled features keep their IDs so saved content still loads.
        ModArmorMaterials.ARMOR_MATERIALS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModLootModifiers.LOOT_MODIFIERS.register(modBus);
        ModConditions.CONDITION_CODECS.register(modBus);

        // config/plantfiber-common.toml, unchanged from the Forge edition.
        container.registerConfig(ModConfig.Type.COMMON, PlantFiberConfig.SPEC);
    }
}
