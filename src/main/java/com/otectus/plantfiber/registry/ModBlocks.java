package com.otectus.plantfiber.registry;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.block.GrassBedBlock;
import com.otectus.plantfiber.block.GrassFiberBlock;
import com.otectus.plantfiber.block.RopeBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PlantFiberMod.MODID);

    public static final DeferredBlock<GrassFiberBlock> GRASS_FIBER_BLOCK = BLOCKS.register("grass_fiber_block",
            () -> new GrassFiberBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT).strength(0.6f).sound(SoundType.GRASS).ignitedByLava()));

    public static final DeferredBlock<GrassBedBlock> GRASS_BED = BLOCKS.register("grass_bed",
            () -> new GrassBedBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT).strength(0.2f).sound(SoundType.GRASS).noOcclusion()));

    public static final DeferredBlock<RopeBlock> ROPE = BLOCKS.register("rope",
            () -> new RopeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .strength(0.4f)
                    .sound(SoundType.VINE)
                    .noCollission()
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)
                    .ignitedByLava()));

    private ModBlocks() {
    }
}
