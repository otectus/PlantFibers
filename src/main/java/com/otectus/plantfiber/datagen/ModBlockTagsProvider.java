package com.otectus.plantfiber.datagen;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.registry.ModBlocks;
import com.otectus.plantfiber.registry.ModTags;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

/** Block tags. Every vanilla entry is a compile-time {@link Blocks} reference, so a renamed ID cannot slip in. */
public class ModBlockTagsProvider extends BlockTagsProvider {
    public ModBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                                @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, PlantFiberMod.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // The 43 fiber sources. 1.20.3 renamed minecraft:grass to minecraft:short_grass.
        tag(ModTags.VEGETATION).add(
                Blocks.SHORT_GRASS,
                Blocks.TALL_GRASS,
                Blocks.FERN,
                Blocks.LARGE_FERN,
                Blocks.DANDELION,
                Blocks.POPPY,
                Blocks.BLUE_ORCHID,
                Blocks.ALLIUM,
                Blocks.AZURE_BLUET,
                Blocks.RED_TULIP,
                Blocks.ORANGE_TULIP,
                Blocks.WHITE_TULIP,
                Blocks.PINK_TULIP,
                Blocks.OXEYE_DAISY,
                Blocks.CORNFLOWER,
                Blocks.LILY_OF_THE_VALLEY,
                Blocks.WITHER_ROSE,
                Blocks.SUNFLOWER,
                Blocks.LILAC,
                Blocks.ROSE_BUSH,
                Blocks.PEONY,
                Blocks.VINE,
                Blocks.GLOW_LICHEN,
                Blocks.SWEET_BERRY_BUSH,
                Blocks.CACTUS,
                Blocks.SUGAR_CANE,
                Blocks.SEAGRASS,
                Blocks.TALL_SEAGRASS,
                Blocks.KELP,
                Blocks.KELP_PLANT,
                Blocks.CAVE_VINES,
                Blocks.CAVE_VINES_PLANT,
                Blocks.DEAD_BUSH,
                Blocks.LILY_PAD,
                Blocks.SPORE_BLOSSOM,
                Blocks.HANGING_ROOTS,
                Blocks.MOSS_CARPET,
                Blocks.SMALL_DRIPLEAF,
                Blocks.BIG_DRIPLEAF,
                Blocks.BIG_DRIPLEAF_STEM,
                Blocks.PITCHER_PLANT,
                Blocks.TORCHFLOWER,
                Blocks.PINK_PETALS);

        // Empty by default: packs add blocks rope may hang from besides sturdy undersides.
        tag(ModTags.ROPE_ANCHOR_BLOCKS);
        tag(ModTags.ROPE_FENCE_ANCHORS).addTag(BlockTags.FENCES);
        tag(ModTags.ROPE_REPLACEABLE_BLOCKS).add(Blocks.CAVE_AIR);

        tag(BlockTags.CLIMBABLE).add(ModBlocks.ROPE.get());
        tag(BlockTags.MINEABLE_WITH_HOE).add(ModBlocks.GRASS_FIBER_BLOCK.get());
    }
}
