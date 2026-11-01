package com.otectus.plantfiber.gametest;

import static com.otectus.plantfiber.gametest.PlantFiberTests.TEMPLATE;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.block.RopeBlock;
import com.otectus.plantfiber.block.RopePlacement;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import com.otectus.plantfiber.dev.RopePlacementFixture;
import com.otectus.plantfiber.registry.ModBlocks;
import com.otectus.plantfiber.registry.ModItems;
import java.util.List;
import net.minecraft.advancements.critereon.BlockPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.AdventureModePredicate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SeagrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Rope blocks: placement routes and their transaction accounting, the replacement policy and support loss. */
@GameTestHolder(PlantFiberMod.MODID)
@PrefixGameTestTemplate(false)
public final class RopeGameTests {
    private static final String DEFAULTS = "pf_rope_defaults";
    private static final String KEEP = "pf_rope_keep";
    private static final String NO_DROPS = "pf_rope_nodrops";

    private RopeGameTests() {
    }

    @BeforeBatch(batch = DEFAULTS)
    public static void defaults(ServerLevel level) {
        PlantFiberTests.useDefaults();
    }

    @AfterBatch(batch = DEFAULTS)
    public static void afterDefaults(ServerLevel level) {
        PlantFiberTests.restoreConfig();
    }

    @BeforeBatch(batch = KEEP)
    public static void keep(ServerLevel level) {
        PlantFiberTests.useConfig(config -> config.ropeBreaksWhenUnsupported = false);
    }

    @AfterBatch(batch = KEEP)
    public static void afterKeep(ServerLevel level) {
        PlantFiberTests.restoreConfig();
    }

    @BeforeBatch(batch = NO_DROPS)
    public static void noDrops(ServerLevel level) {
        PlantFiberTests.useConfig(config -> config.unsupportedRopeDropsItems = false);
    }

    @AfterBatch(batch = NO_DROPS)
    public static void afterNoDrops(ServerLevel level) {
        PlantFiberTests.restoreConfig();
    }

    static RopeBlock rope() {
        return ModBlocks.ROPE.get();
    }

    static boolean isRope(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).is(rope());
    }

    /** An anchor at {@code anchor} and {@code length} plain rope segments hanging under it. */
    static void hangColumn(GameTestHelper helper, BlockPos anchor, int length) {
        helper.setBlock(anchor, Blocks.STONE);
        for (int i = 1; i <= length; i++) {
            helper.setBlock(anchor.below(i), rope().defaultBlockState());
        }
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void ropeHangsUnderAnAnchorAndExtendsItsColumn(GameTestHelper helper) {
        FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        BlockPos anchor = new BlockPos(4, 7, 4);
        helper.setBlock(anchor, Blocks.STONE);
        ItemStack ropes = new ItemStack(ModItems.ROPE_ITEM.get(), 4);

        helper.assertTrue(PlantFiberTests.useOn(helper, player, ropes, anchor, Direction.DOWN).consumesAction(), "hang under anchor");
        helper.assertTrue(isRope(helper, anchor.below()), "first segment under the anchor");
        helper.assertTrue(PlantFiberTests.useOn(helper, player, ropes, anchor.below(), Direction.NORTH).consumesAction(), "extend from rope");
        helper.assertTrue(PlantFiberTests.useOn(helper, player, ropes, anchor.below(), Direction.UP).consumesAction(), "extend again");
        for (int i = 1; i <= 3; i++) {
            BlockState state = helper.getBlockState(anchor.below(i));
            helper.assertTrue(state.is(rope()) && !state.getValue(RopeBlock.FENCE_ANCHORED) && !state.getValue(RopeBlock.WATERLOGGED),
                    "plain dry segment " + i + ": " + state);
            BlockPos abs = helper.absolutePos(anchor.below(i));
            helper.assertValueEqual(RopePlacementFixture.placementEventsAt(abs), 1, "placement events at segment " + i);
            helper.assertValueEqual(RopePlacementFixture.ropePlaceSoundsAt(abs), 1, "placement sounds at segment " + i);
        }
        helper.assertValueEqual(ropes.getCount(), 1, "one rope charged per segment");
        helper.assertFalse(RopePlacement.hasPendingPlacementSound(), "no marker outlives an accepted placement");
        // Using rope on a surface it cannot hang from passes so the other hand can act: a fence's top
        // is neither a side tie nor a sturdy underside.
        BlockPos post = new BlockPos(1, 2, 1);
        helper.setBlock(post, Blocks.OAK_FENCE);
        helper.assertValueEqual(PlantFiberTests.useOn(helper, player, ropes, post, Direction.UP),
                InteractionResult.PASS, "rope on a fence top");
        helper.assertValueEqual(ropes.getCount(), 1, "a passed use charges nothing");
        helper.succeed();
    }

    /**
     * Denying the actual resolved target (not the clicked block) restores the world and the stack,
     * components included, even for the last item; nothing sounds, then or later.
     */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void cancelledSegmentRestoresWorldStackAndComponents(GameTestHelper helper) {
        FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        BlockPos anchor = new BlockPos(2, 7, 2);
        hangColumn(helper, anchor, 2);
        BlockPos target = anchor.below(3);
        BlockPos targetAbs = helper.absolutePos(target);
        RopePlacementFixture.denyPlacementAt(targetAbs);
        ItemStack lastRope = new ItemStack(ModItems.ROPE_ITEM.get(), 1);
        lastRope.set(DataComponents.CUSTOM_NAME, Component.literal("Lucky Rope"));
        try {
            // Click the top segment: the resolved target is two cells further down.
            InteractionResult denied = PlantFiberTests.useOn(helper, player, lastRope, anchor.below(), Direction.EAST);
            helper.assertValueEqual(denied, InteractionResult.FAIL, "denied placement result");
            helper.assertTrue(helper.getBlockState(target).isAir(), "denied target restored");
            helper.assertValueEqual(lastRope.getCount(), 1, "the last rope is restored");
            helper.assertValueEqual(lastRope.get(DataComponents.CUSTOM_NAME), Component.literal("Lucky Rope"), "components restored");
            helper.assertValueEqual(RopePlacementFixture.placementEventsAt(targetAbs), 1, "the event saw the resolved target");
            helper.assertValueEqual(RopePlacementFixture.ropePlaceSoundsAt(targetAbs), 0, "no sound for a denied placement");
            helper.assertFalse(RopePlacement.hasPendingPlacementSound(), "the denied marker was dropped");
        } finally {
            RopePlacementFixture.reset(targetAbs);
        }
        // A later accepted placement elsewhere sounds once, and a command placement at the denied cell never does.
        BlockPos other = new BlockPos(6, 7, 6);
        helper.setBlock(other, Blocks.STONE);
        helper.assertTrue(PlantFiberTests.useOn(helper, player, lastRope, other, Direction.DOWN).consumesAction(), "accepted placement");
        helper.assertValueEqual(RopePlacementFixture.ropePlaceSoundsAt(helper.absolutePos(other.below())), 1, "accepted placement sound");
        helper.getLevel().setBlock(targetAbs, rope().defaultBlockState(), 3);
        helper.assertValueEqual(RopePlacementFixture.ropePlaceSoundsAt(targetAbs), 0, "no stale sound on a later command placement");
        RopePlacementFixture.reset(helper.absolutePos(other.below()));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void creativeSpectatorAndAdventureRules(GameTestHelper helper) {
        BlockPos anchor = new BlockPos(2, 7, 6);
        helper.setBlock(anchor, Blocks.STONE);

        FakePlayer creative = PlantFiberTests.player(helper, GameType.CREATIVE);
        ItemStack creativeRope = new ItemStack(ModItems.ROPE_ITEM.get(), 1);
        helper.assertTrue(PlantFiberTests.useOn(helper, creative, creativeRope, anchor, Direction.DOWN).consumesAction(), "creative placement");
        helper.assertValueEqual(creativeRope.getCount(), 1, "creative placement is free");

        FakePlayer spectator = PlantFiberTests.player(helper, GameType.SPECTATOR);
        ItemStack spectatorRope = new ItemStack(ModItems.ROPE_ITEM.get(), 1);
        helper.assertFalse(PlantFiberTests.useOn(helper, spectator, spectatorRope, anchor.below(), Direction.DOWN).consumesAction(),
                "spectators cannot place rope");
        helper.assertTrue(helper.getBlockState(anchor.below(2)).isAir(), "nothing placed by a spectator");

        // Adventure mode: only with can_place_on naming the real supporting block.
        FakePlayer adventure = PlantFiberTests.player(helper, GameType.ADVENTURE);
        BlockPos otherAnchor = new BlockPos(6, 7, 2);
        helper.setBlock(otherAnchor, Blocks.STONE);
        ItemStack plain = new ItemStack(ModItems.ROPE_ITEM.get(), 2);
        helper.assertFalse(PlantFiberTests.useOn(helper, adventure, plain, otherAnchor, Direction.DOWN).consumesAction(),
                "adventure placement without can_place_on");
        ItemStack allowed = new ItemStack(ModItems.ROPE_ITEM.get(), 2);
        allowed.set(DataComponents.CAN_PLACE_ON, new AdventureModePredicate(
                List.of(BlockPredicate.Builder.block().of(Blocks.STONE).build()), true));
        helper.assertTrue(PlantFiberTests.useOn(helper, adventure, allowed, otherAnchor, Direction.DOWN).consumesAction(),
                "adventure placement allowed on stone");
        helper.assertValueEqual(allowed.getCount(), 1, "adventure placement charged once");
        helper.succeed();
    }

    /** The replacement order: rope, fluids, explicit tag, the plant toggle (no fallthrough), then the rest. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void replacementPolicyHasNoFallthrough(GameTestHelper helper) {
        GameplayConfigSnapshot plantsOff = PlantFiberTests.config(config -> config.ropeCanReplacePlants = false);
        GameplayConfigSnapshot plantsOn = GameplayConfigSnapshot.DEFAULTS;
        GameplayConfigSnapshot wet = PlantFiberTests.config(config -> config.ropeCanBeWaterlogged = true);
        GameplayConfigSnapshot wetNoPlants = PlantFiberTests.config(config -> {
            config.ropeCanBeWaterlogged = true;
            config.ropeCanReplacePlants = false;
        });
        RopeBlock rope = rope();
        BlockState grass = Blocks.SHORT_GRASS.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState flowing = Fluids.FLOWING_WATER.getFlowing(4, false).createLegacyBlock();
        BlockState lava = Blocks.LAVA.defaultBlockState();
        BlockState seagrass = Blocks.SEAGRASS.defaultBlockState();
        helper.assertTrue(seagrass.getBlock() instanceof SeagrassBlock && !seagrass.getFluidState().isEmpty(), "seagrass is waterlogged vegetation");

        helper.assertFalse(rope.isRopeReplaceable(rope.defaultBlockState(), plantsOn), "rope never replaces rope");
        helper.assertTrue(rope.isRopeReplaceable(grass, plantsOn), "plants replaced when allowed");
        helper.assertFalse(rope.isRopeReplaceable(grass, plantsOff), "a tagged plant cannot fall through to generic replaceability");
        helper.assertTrue(rope.isRopeReplaceable(Blocks.AIR.defaultBlockState(), plantsOff), "air");
        helper.assertTrue(rope.isRopeReplaceable(Blocks.CAVE_AIR.defaultBlockState(), plantsOff), "cave air (explicit tag)");
        helper.assertFalse(rope.isRopeReplaceable(Blocks.STONE.defaultBlockState(), plantsOn), "solid blocks");
        helper.assertFalse(rope.isRopeReplaceable(water, plantsOn), "dry rope never consumes a water source");
        helper.assertTrue(rope.isRopeReplaceable(water, wet), "a source the rope can hold");
        helper.assertFalse(rope.isRopeReplaceable(flowing, wet), "flowing water is never taken");
        helper.assertFalse(rope.isRopeReplaceable(lava, wet), "lava is refused");
        helper.assertFalse(rope.isRopeReplaceable(seagrass, plantsOn), "waterlogged plant needs waterlogging");
        helper.assertTrue(rope.isRopeReplaceable(seagrass, wet), "waterlogged plant with waterlogging and plants allowed");
        helper.assertFalse(rope.isRopeReplaceable(seagrass, wetNoPlants), "waterlogged plant with plants disallowed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void placementKeepsWaterAndRefusesLava(GameTestHelper helper) {
        FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        ItemStack ropes = new ItemStack(ModItems.ROPE_ITEM.get(), 4);
        BlockPos waterAnchor = new BlockPos(2, 5, 2);
        helper.setBlock(waterAnchor, Blocks.STONE);
        helper.setBlock(waterAnchor.below(), Blocks.WATER);
        BlockPos lavaAnchor = new BlockPos(6, 5, 6);
        helper.setBlock(lavaAnchor, Blocks.STONE);
        helper.setBlock(lavaAnchor.below(), Blocks.LAVA);
        BlockPos plantAnchor = new BlockPos(6, 5, 2);
        helper.setBlock(plantAnchor, Blocks.STONE);
        helper.setBlock(plantAnchor.below(2), Blocks.GRASS_BLOCK);
        helper.setBlock(plantAnchor.below(), Blocks.SHORT_GRASS);

        helper.assertValueEqual(PlantFiberTests.useOn(helper, player, ropes, waterAnchor, Direction.DOWN), InteractionResult.PASS, "water below");
        helper.assertTrue(helper.getBlockState(waterAnchor.below()).is(Blocks.WATER), "water left alone");
        helper.assertValueEqual(PlantFiberTests.useOn(helper, player, ropes, lavaAnchor, Direction.DOWN), InteractionResult.PASS, "lava below");
        helper.assertTrue(helper.getBlockState(lavaAnchor.below()).is(Blocks.LAVA), "lava left alone");
        helper.assertTrue(PlantFiberTests.useOn(helper, player, ropes, plantAnchor, Direction.DOWN).consumesAction(), "plant replaced");
        helper.assertTrue(isRope(helper, plantAnchor.below()), "rope replaced the plant");
        helper.assertValueEqual(ropes.getCount(), 3, "only the plant placement charged");
        helper.runAfterDelay(2, () -> {
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.PLANT_FIBER.get()), 0,
                    "replacing a plant harvests nothing");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void unsupportedColumnCollapsesWithDrops(GameTestHelper helper) {
        BlockPos anchor = new BlockPos(4, 7, 4);
        hangColumn(helper, anchor, 3);
        helper.setBlock(anchor, Blocks.AIR);
        helper.succeedWhen(() -> {
            for (int i = 1; i <= 3; i++) {
                helper.assertFalse(isRope(helper, anchor.below(i)), "segment " + i + " still hangs");
            }
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.ROPE_ITEM.get()), 3, "ropes dropped");
        });
    }

    /** Support survives through any rope above, so a column cut in the middle keeps its upper part. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void cutColumnKeepsItsSupportedPart(GameTestHelper helper) {
        BlockPos anchor = new BlockPos(4, 7, 4);
        hangColumn(helper, anchor, 4);
        helper.setBlock(anchor.below(2), Blocks.AIR);
        helper.succeedWhen(() -> {
            helper.assertTrue(isRope(helper, anchor.below(1)), "segment under the anchor stays");
            helper.assertFalse(isRope(helper, anchor.below(3)) || isRope(helper, anchor.below(4)), "segments under the cut fall");
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.ROPE_ITEM.get()), 2, "ropes dropped below the cut");
        });
    }

    @GameTest(template = TEMPLATE, batch = KEEP)
    public static void columnStaysWhenBreakingIsDisabled(GameTestHelper helper) {
        BlockPos anchor = new BlockPos(4, 7, 4);
        hangColumn(helper, anchor, 3);
        helper.setBlock(anchor, Blocks.AIR);
        helper.runAfterDelay(10, () -> {
            for (int i = 1; i <= 3; i++) {
                helper.assertTrue(isRope(helper, anchor.below(i)), "segment " + i + " kept");
            }
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = NO_DROPS)
    public static void collapsedColumnDropsNothingWhenDropsAreDisabled(GameTestHelper helper) {
        BlockPos anchor = new BlockPos(4, 7, 4);
        hangColumn(helper, anchor, 3);
        helper.setBlock(anchor, Blocks.AIR);
        helper.succeedWhen(() -> {
            for (int i = 1; i <= 3; i++) {
                helper.assertFalse(isRope(helper, anchor.below(i)), "segment " + i + " still hangs");
            }
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.ROPE_ITEM.get()), 0, "ropes dropped");
        });
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void fenceRopeTurnsWithStructures(GameTestHelper helper) {
        BlockState hung = rope().defaultBlockState().setValue(RopeBlock.FENCE_ANCHORED, true)
                .setValue(RopeBlock.HORIZONTAL_FACING, Direction.NORTH);
        helper.assertValueEqual(hung.rotate(Rotation.CLOCKWISE_90).getValue(RopeBlock.HORIZONTAL_FACING), Direction.EAST, "rotated facing");
        helper.assertValueEqual(hung.rotate(Rotation.CLOCKWISE_180).getValue(RopeBlock.HORIZONTAL_FACING), Direction.SOUTH, "rotated facing");
        helper.assertValueEqual(hung.mirror(Mirror.LEFT_RIGHT).getValue(RopeBlock.HORIZONTAL_FACING), Direction.SOUTH, "mirrored facing");
        helper.assertValueEqual(hung.mirror(Mirror.FRONT_BACK).getValue(RopeBlock.HORIZONTAL_FACING), Direction.NORTH, "mirror along the other axis");
        BlockState plain = rope().defaultBlockState();
        helper.assertValueEqual(plain.rotate(Rotation.CLOCKWISE_90), plain, "centred rope has nothing to turn");
        helper.succeed();
    }
}
