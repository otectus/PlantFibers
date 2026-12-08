package com.otectus.plantfiber.gametest;

import static com.otectus.plantfiber.gametest.PlantFiberTests.TEMPLATE;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import com.otectus.plantfiber.loot.PlantFiberLootModifier;
import com.otectus.plantfiber.registry.ModItems;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The additive vegetation loot modifier: boundaries, eligibility, preservation and the real loot path. */
@GameTestHolder(PlantFiberMod.MODID)
@PrefixGameTestTemplate(false)
public final class LootGameTests {
    private static final String ALWAYS = "pf_loot_always";
    private static final String DEFAULTS = "pf_loot_defaults";

    private LootGameTests() {
    }

    @BeforeBatch(batch = ALWAYS)
    public static void always(ServerLevel level) {
        PlantFiberTests.useConfig(config -> config.plantFiberDropChance = 1.0D);
    }

    @AfterBatch(batch = ALWAYS)
    public static void afterAlways(ServerLevel level) {
        PlantFiberTests.restoreConfig();
    }

    @BeforeBatch(batch = DEFAULTS)
    public static void defaults(ServerLevel level) {
        PlantFiberTests.useDefaults();
    }

    @AfterBatch(batch = DEFAULTS)
    public static void afterDefaults(ServerLevel level) {
        PlantFiberTests.restoreConfig();
    }

    /** Deterministic decision boundaries, with no random sampling. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void dropDecisionBoundaries(GameTestHelper helper) {
        BlockState grass = Blocks.SHORT_GRASS.defaultBlockState();
        GameplayConfigSnapshot never = PlantFiberTests.config(config -> config.plantFiberDropChance = 0.0D);
        GameplayConfigSnapshot always = PlantFiberTests.config(config -> config.plantFiberDropChance = 1.0D);
        GameplayConfigSnapshot off = PlantFiberTests.config(config -> {
            config.plantFiberDropChance = 1.0D;
            config.enablePlantFiberDrops = false;
        });
        GameplayConfigSnapshot quarter = GameplayConfigSnapshot.DEFAULTS;

        helper.assertFalse(PlantFiberLootModifier.shouldAddFiber(never, grass, 0.0D), "chance 0 never drops");
        helper.assertTrue(PlantFiberLootModifier.shouldAddFiber(always, grass, 0.0D), "chance 1 drops at roll 0");
        helper.assertTrue(PlantFiberLootModifier.shouldAddFiber(always, grass, Math.nextDown(1.0D)), "chance 1 drops at the top roll");
        helper.assertTrue(PlantFiberLootModifier.shouldAddFiber(quarter, grass, 0.2499D), "0.25 drops below the chance");
        helper.assertFalse(PlantFiberLootModifier.shouldAddFiber(quarter, grass, 0.25D), "0.25 does not drop at the chance");
        helper.assertFalse(PlantFiberLootModifier.shouldAddFiber(off, grass, 0.0D), "disabled drops never drop");
        helper.assertFalse(PlantFiberLootModifier.shouldAddFiber(always, Blocks.STONE.defaultBlockState(), 0.0D), "untagged blocks never drop");
        helper.assertFalse(PlantFiberLootModifier.shouldAddFiber(always, null, 0.0D), "a missing block state never drops");
        helper.succeed();
    }

    /** The modifier appends to whatever else dropped; it never replaces or removes loot. */
    @GameTest(template = TEMPLATE, batch = ALWAYS)
    public static void modifierAppendsAndPreservesOtherDrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PlantFiberLootModifier modifier = new PlantFiberLootModifier(new LootItemCondition[0]);

        ObjectArrayList<ItemStack> loot = new ObjectArrayList<>();
        loot.add(new ItemStack(Items.WHEAT_SEEDS));
        loot = modifier.apply(loot, blockContext(level, Blocks.SHORT_GRASS.defaultBlockState()));
        helper.assertValueEqual(loot.size(), 2, "drops after the modifier");
        helper.assertTrue(loot.get(0).is(Items.WHEAT_SEEDS) && loot.get(1).is(ModItems.PLANT_FIBER.get()), "other loot kept, one fiber appended");

        ObjectArrayList<ItemStack> stone = new ObjectArrayList<>();
        stone.add(new ItemStack(Items.COBBLESTONE));
        stone = modifier.apply(stone, blockContext(level, Blocks.STONE.defaultBlockState()));
        helper.assertValueEqual(stone.size(), 1, "untagged block drops");

        LootParams noState = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.COMMAND);
        ObjectArrayList<ItemStack> none = modifier.apply(new ObjectArrayList<>(), new LootContext.Builder(noState).create(Optional.empty()));
        helper.assertTrue(none.isEmpty(), "loot without a block state is untouched");
        helper.succeed();
    }

    /** Through the real block-break loot path: the registered global modifier adds exactly one fiber. */
    @GameTest(template = TEMPLATE, batch = ALWAYS)
    public static void breakingVegetationDropsFiberThroughTheGlobalModifier(GameTestHelper helper) {
        BlockPos grassPos = new BlockPos(4, 3, 4);
        BlockPos dirtPos = new BlockPos(2, 2, 2);
        helper.setBlock(grassPos.below(), Blocks.DIRT);
        helper.setBlock(grassPos, Blocks.SHORT_GRASS);
        helper.setBlock(dirtPos, Blocks.DIRT);
        helper.getLevel().destroyBlock(helper.absolutePos(grassPos), true);
        helper.getLevel().destroyBlock(helper.absolutePos(dirtPos), true);
        helper.succeedWhen(() -> {
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.PLANT_FIBER.get()), 1, "plant fibers dropped");
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, Items.DIRT), 1, "dirt still drops itself");
        });
    }

    @GameTest(template = TEMPLATE, batch = ALWAYS)
    public static void doublePlantDropsAtMostOneFiber(GameTestHelper helper) {
        GameplayConfigSnapshot always = PlantFiberTests.config(config -> config.plantFiberDropChance = 1.0D);
        BlockState upperTallGrass = Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER);
        helper.assertFalse(PlantFiberLootModifier.shouldAddFiber(always, upperTallGrass, 0.0D),
                "upper half of double plant never rolls fiber");

        BlockPos tallGrassPos = new BlockPos(4, 3, 4);
        helper.setBlock(tallGrassPos.below(), Blocks.DIRT);
        DoublePlantBlock.placeAt(helper.getLevel(), Blocks.TALL_GRASS.defaultBlockState(), helper.absolutePos(tallGrassPos), 3);
        helper.getLevel().destroyBlock(helper.absolutePos(tallGrassPos), true);
        helper.succeedWhen(() -> helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.PLANT_FIBER.get()), 1,
                "tall grass drops exactly one fiber"));
    }

    private static LootContext blockContext(ServerLevel level, BlockState state) {
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                .create(LootContextParamSets.BLOCK);
        return new LootContext.Builder(params).create(Optional.empty());
    }
}
