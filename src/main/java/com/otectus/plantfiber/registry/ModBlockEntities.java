package com.otectus.plantfiber.registry;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.block.GrassBedBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, PlantFiberMod.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GrassBedBlockEntity>> GRASS_BED_ENTITY =
            BLOCK_ENTITIES.register("grass_bed",
                    () -> BlockEntityType.Builder.of(GrassBedBlockEntity::new, ModBlocks.GRASS_BED.get()).build(null));

    private ModBlockEntities() {
    }
}
