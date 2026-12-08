package com.otectus.plantfiber.gametest;

import static com.otectus.plantfiber.gametest.PlantFiberTests.TEMPLATE;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.block.RopeBlock;
import com.otectus.plantfiber.dev.RopePlacementFixture;
import com.otectus.plantfiber.entity.RopeKnotEntity;
import com.otectus.plantfiber.registry.ModBlocks;
import com.otectus.plantfiber.registry.ModEntities;
import com.otectus.plantfiber.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Fence knots: the two-step tie, entity-transaction accounting, removal policy, persistence and transforms. */
@GameTestHolder(PlantFiberMod.MODID)
@PrefixGameTestTemplate(false)
public final class KnotGameTests {
    private static final String DEFAULTS = "pf_knot_defaults";
    private static final String KEEP = "pf_knot_keep";
    private static final String NO_DROPS = "pf_knot_nodrops";

    /** A fence on a three-block stone pillar, so the outward rope has room to hang. */
    private static final BlockPos FENCE = new BlockPos(4, 5, 4);

    private KnotGameTests() {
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

    private static void buildFence(GameTestHelper helper) {
        for (int y = 2; y < FENCE.getY(); y++) {
            helper.setBlock(new BlockPos(FENCE.getX(), y, FENCE.getZ()), Blocks.STONE);
        }
        helper.setBlock(FENCE, Blocks.OAK_FENCE);
    }

    private static List<RopeKnotEntity> knots(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(RopeKnotEntity.class, new AABB(helper.absolutePos(FENCE)));
    }

    /** A knot exiting east and {@code length} fence-hung segments under the outward cell, without using items. */
    private static RopeKnotEntity tieColumn(GameTestHelper helper, int length) {
        buildFence(helper);
        RopeKnotEntity knot = new RopeKnotEntity(helper.getLevel(), helper.absolutePos(FENCE), Direction.EAST);
        helper.getLevel().addFreshEntity(knot);
        BlockState hung = ModBlocks.ROPE.get().defaultBlockState()
                .setValue(RopeBlock.FENCE_ANCHORED, true).setValue(RopeBlock.HORIZONTAL_FACING, Direction.WEST);
        for (int i = 0; i < length; i++) {
            helper.setBlock(FENCE.east().below(i), hung);
        }
        return knot;
    }

    private static boolean isRope(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).is(ModBlocks.ROPE.get());
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void fenceTieCostsOneRopePerStep(GameTestHelper helper) {
        buildFence(helper);
        FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        ItemStack ropes = new ItemStack(ModItems.ROPE_ITEM.get(), 5);

        helper.assertTrue(PlantFiberTests.useOn(helper, player, ropes, FENCE, Direction.EAST).consumesAction(), "first click ties a knot");
        helper.assertValueEqual(knots(helper).size(), 1, "knots after the first click");
        RopeKnotEntity knot = knots(helper).get(0);
        helper.assertValueEqual(knot.getExitDirection(), Direction.EAST, "knot exit");
        helper.assertValueEqual(ropes.getCount(), 4, "the knot costs one rope");
        helper.assertTrue(helper.getBlockState(FENCE).is(Blocks.OAK_FENCE), "the fence block is untouched");
        helper.assertValueEqual(RopePlacementFixture.ropePlaceSoundsAt(helper.absolutePos(FENCE)), 1, "knot placement sound");

        // Second click, on any side face: the outward segment, never a second knot.
        helper.assertTrue(PlantFiberTests.useOn(helper, player, ropes, FENCE, Direction.NORTH).consumesAction(), "second click");
        BlockState outward = helper.getBlockState(FENCE.east());
        helper.assertTrue(outward.is(ModBlocks.ROPE.get()) && outward.getValue(RopeBlock.FENCE_ANCHORED)
                && outward.getValue(RopeBlock.HORIZONTAL_FACING) == Direction.WEST, "outward segment faces its fence: " + outward);
        helper.assertValueEqual(ropes.getCount(), 3, "the outward segment costs one more");
        helper.assertValueEqual(knots(helper).size(), 1, "still one knot");

        // Using rope on the knot entity extends the same column through the same transaction.
        player.setItemInHand(InteractionHand.MAIN_HAND, ropes);
        helper.assertTrue(knot.interact(player, InteractionHand.MAIN_HAND).consumesAction(), "knot extends its column");
        BlockState below = helper.getBlockState(FENCE.east().below());
        helper.assertTrue(below.is(ModBlocks.ROPE.get()) && below.getValue(RopeBlock.FENCE_ANCHORED)
                && below.getValue(RopeBlock.HORIZONTAL_FACING) == Direction.WEST, "the column keeps the fence-hung state: " + below);
        helper.assertValueEqual(ropes.getCount(), 2, "one rope per extension");
        RopePlacementFixture.reset(helper.absolutePos(FENCE));
        helper.succeed();
    }

    /** A cancelled knot insertion charges nothing, sounds nothing and never runs the removal path. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void cancelledKnotInsertionChargesNothing(GameTestHelper helper) {
        buildFence(helper);
        BlockPos fenceAbs = helper.absolutePos(FENCE);
        helper.setBlock(FENCE.east(), ModBlocks.ROPE.get().defaultBlockState()
                .setValue(RopeBlock.FENCE_ANCHORED, true).setValue(RopeBlock.HORIZONTAL_FACING, Direction.WEST));
        RopePlacementFixture.denyKnotAt(fenceAbs);
        try {
            FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
            ItemStack lastRope = new ItemStack(ModItems.ROPE_ITEM.get(), 1);
            helper.assertFalse(PlantFiberTests.useOn(helper, player, lastRope, FENCE, Direction.EAST).consumesAction(), "denied knot");
            helper.assertValueEqual(lastRope.getCount(), 1, "nothing charged");
            helper.assertTrue(knots(helper).isEmpty(), "no knot entered the world");
            helper.assertValueEqual(RopePlacementFixture.ropePlaceSoundsAt(fenceAbs), 0, "no knot sound");
            helper.assertTrue(isRope(helper, FENCE.east()), "no cleanup ran for a knot that never existed");
        } finally {
            RopePlacementFixture.reset(fenceAbs);
        }
        FakePlayer creative = PlantFiberTests.player(helper, GameType.CREATIVE);
        ItemStack creativeRope = new ItemStack(ModItems.ROPE_ITEM.get(), 1);
        helper.assertTrue(PlantFiberTests.useOn(helper, creative, creativeRope, FENCE, Direction.EAST).consumesAction(), "creative knot");
        helper.assertValueEqual(creativeRope.getCount(), 1, "creative knots are free");
        RopePlacementFixture.reset(fenceAbs);
        helper.succeed();
    }

    /** Breaking the knot drops one rope; the column it held falls segment by segment with its own drops. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void breakingTheKnotReleasesTheUnsupportedColumn(GameTestHelper helper) {
        RopeKnotEntity knot = tieColumn(helper, 3);
        FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        knot.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F);
        helper.succeedWhen(() -> {
            helper.assertTrue(knot.isRemoved() && knots(helper).isEmpty(), "knot removed");
            for (int i = 0; i < 3; i++) {
                helper.assertFalse(isRope(helper, FENCE.east().below(i)), "segment " + i + " still hangs");
            }
            helper.assertTrue(helper.getBlockState(FENCE).is(Blocks.OAK_FENCE), "fence kept");
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.ROPE_ITEM.get()), 4, "one knot refund plus three segments");
        });
    }

    /** A removed knot is not support, but independent support above the outward segment still is. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void independentlySupportedColumnSurvivesKnotRemoval(GameTestHelper helper) {
        RopeKnotEntity knot = tieColumn(helper, 3);
        helper.setBlock(FENCE.east().above(), Blocks.STONE);
        FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        knot.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F);
        helper.runAfterDelay(10, () -> {
            for (int i = 0; i < 3; i++) {
                helper.assertTrue(isRope(helper, FENCE.east().below(i)), "segment " + i + " kept");
            }
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.ROPE_ITEM.get()), 1, "only the knot refund");
            helper.succeed();
        });
    }

    /** Fence loss: the knot goes, refunds once, and the column follows. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void losingTheFenceRemovesKnotAndColumn(GameTestHelper helper) {
        tieColumn(helper, 2);
        helper.setBlock(FENCE, Blocks.AIR);
        helper.succeedWhen(() -> {
            helper.assertTrue(knots(helper).isEmpty(), "knot removed with its fence");
            helper.assertFalse(isRope(helper, FENCE.east()) || isRope(helper, FENCE.east().below()), "column released");
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.ROPE_ITEM.get()), 3, "knot refund plus two segments");
        });
    }

    @GameTest(template = TEMPLATE, batch = KEEP)
    public static void knotRemovalKeepsRopeWhenBreakingIsDisabled(GameTestHelper helper) {
        RopeKnotEntity knot = tieColumn(helper, 2);
        FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        knot.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(isRope(helper, FENCE.east()) && isRope(helper, FENCE.east().below()), "column kept");
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.ROPE_ITEM.get()), 1, "only the knot refund");
            helper.succeed();
        });
    }

    /** Support-loss drops are off, but a player breaking the knot still gets that knot's rope back. */
    @GameTest(template = TEMPLATE, batch = NO_DROPS)
    public static void supportLossDropsFollowTheirOwnSetting(GameTestHelper helper) {
        RopeKnotEntity knot = tieColumn(helper, 2);
        FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        knot.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F);
        helper.succeedWhen(() -> {
            helper.assertFalse(isRope(helper, FENCE.east()) || isRope(helper, FENCE.east().below()), "column released");
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.ROPE_ITEM.get()), 1, "player break refunds the knot only");
        });
    }

    /** Unloading and dimension moves are not destruction: the rope it holds stays. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void unloadingAKnotIsNotDestruction(GameTestHelper helper) {
        RopeKnotEntity knot = tieColumn(helper, 2);
        knot.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(isRope(helper, FENCE.east()) && isRope(helper, FENCE.east().below()), "column kept");
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.ROPE_ITEM.get()), 0, "nothing dropped");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void exitDirectionIsValidatedOnLoad(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos fenceAbs = helper.absolutePos(FENCE);
        RopeKnotEntity knot = new RopeKnotEntity(level, fenceAbs, Direction.EAST);
        CompoundTag saved = knot.saveWithoutId(new CompoundTag());
        helper.assertValueEqual((int) saved.getByte(RopeKnotEntity.EXIT_DIRECTION_TAG), Direction.EAST.get3DDataValue(), "saved ExitDir");
        helper.assertValueEqual(reload(level, saved).getExitDirection(), Direction.EAST, "round trip");
        helper.assertValueEqual(reload(level, saved).getPos(), fenceAbs, "anchor round trip");

        CompoundTag vertical = saved.copy();
        vertical.putByte(RopeKnotEntity.EXIT_DIRECTION_TAG, (byte) Direction.DOWN.get3DDataValue());
        RopeKnotEntity fixed = reload(level, vertical);
        helper.assertValueEqual(fixed.getExitDirection(), RopeKnotEntity.FALLBACK_EXIT_DIRECTION, "vertical value replaced");
        helper.assertValueEqual((int) fixed.saveWithoutId(new CompoundTag()).getByte(RopeKnotEntity.EXIT_DIRECTION_TAG),
                RopeKnotEntity.FALLBACK_EXIT_DIRECTION.get3DDataValue(), "canonical value written back");

        CompoundTag outOfRange = saved.copy();
        outOfRange.putByte(RopeKnotEntity.EXIT_DIRECTION_TAG, (byte) 9);
        helper.assertValueEqual(reload(level, outOfRange).getExitDirection(), RopeKnotEntity.FALLBACK_EXIT_DIRECTION, "out of range");
        CompoundTag missing = saved.copy();
        missing.remove(RopeKnotEntity.EXIT_DIRECTION_TAG);
        helper.assertValueEqual(reload(level, missing).getExitDirection(), RopeKnotEntity.FALLBACK_EXIT_DIRECTION, "missing");
        CompoundTag wrongType = saved.copy();
        wrongType.putString(RopeKnotEntity.EXIT_DIRECTION_TAG, "east");
        helper.assertValueEqual(reload(level, wrongType).getExitDirection(), RopeKnotEntity.FALLBACK_EXIT_DIRECTION, "wrong type");
        CompoundTag intTag = saved.copy();
        intTag.putInt(RopeKnotEntity.EXIT_DIRECTION_TAG, Direction.WEST.get3DDataValue());
        helper.assertValueEqual(reload(level, intTag).getExitDirection(), Direction.WEST, "any numeric type accepted");

        knot.setExitDirection(Direction.UP);
        helper.assertValueEqual(knot.getExitDirection(), RopeKnotEntity.FALLBACK_EXIT_DIRECTION, "setter refuses vertical values");
        helper.succeed();
    }

    private static RopeKnotEntity reload(ServerLevel level, CompoundTag tag) {
        RopeKnotEntity fresh = ModEntities.ROPE_KNOT.get().create(level);
        fresh.load(tag);
        return fresh;
    }

    /** The spawn packet carries the anchor block; the exit direction follows as synched data. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void clientRebuildsTheAnchorFromTheSpawnPacket(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos fenceAbs = helper.absolutePos(FENCE);
        RopeKnotEntity knot = new RopeKnotEntity(level, fenceAbs, Direction.SOUTH);
        ClientboundAddEntityPacket packet = (ClientboundAddEntityPacket) knot.getAddEntityPacket(new ServerEntity(level, knot, 0, false, sent -> {
        }));
        RopeKnotEntity rebuilt = ModEntities.ROPE_KNOT.get().create(level);
        rebuilt.recreateFromPacket(packet);
        helper.assertValueEqual(rebuilt.getPos(), fenceAbs, "anchor rebuilt from the packet");
        helper.assertTrue(rebuilt.getBoundingBox().contains(fenceAbs.getCenter()), "bounding box centred on the post");
        helper.assertTrue(rebuilt.getBoundingBox().contains(fenceAbs.getX() + 0.5D, fenceAbs.getY() + 0.875D, fenceAbs.getZ() + 0.5D),
                "bounding box covers the rendered top-of-post collar");
        boolean exitSynced = knot.getEntityData().getNonDefaultValues() != null && knot.getEntityData().getNonDefaultValues().stream()
                .anyMatch(value -> Direction.SOUTH.equals(value.value()));
        helper.assertTrue(exitSynced, "a non-default exit direction is part of the pairing data");
        helper.succeed();
    }

    /**
     * Structure transforms turn the exit with the rope it feeds, for every rotation and mirror. The calls
     * follow StructureTemplate's own order: blocks mirror then rotate, entities rotate then mirror, and
     * positions transform mirror-first like blocks.
     */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void knotAndRopeTransformTogether(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockState hung = ModBlocks.ROPE.get().defaultBlockState()
                .setValue(RopeBlock.FENCE_ANCHORED, true).setValue(RopeBlock.HORIZONTAL_FACING, Direction.WEST);
        BlockPos fence = new BlockPos(1, 0, 2);
        BlockPos outward = fence.relative(Direction.EAST);
        for (Mirror mirror : Mirror.values()) {
            for (Rotation rotation : Rotation.values()) {
                RopeKnotEntity knot = new RopeKnotEntity(level, helper.absolutePos(FENCE), Direction.EAST);
                knot.rotate(rotation);
                knot.mirror(mirror);
                Direction ropeFacing = hung.mirror(mirror).rotate(rotation).getValue(RopeBlock.HORIZONTAL_FACING);
                String label = " under " + mirror + "/" + rotation;
                helper.assertValueEqual(knot.getExitDirection().getOpposite(), ropeFacing, "rope faces its knot" + label);
                BlockPos newFence = StructureTemplate.transform(fence, mirror, rotation, BlockPos.ZERO);
                BlockPos newOutward = StructureTemplate.transform(outward, mirror, rotation, BlockPos.ZERO);
                helper.assertValueEqual(newFence.relative(knot.getExitDirection()), newOutward, "knot exit reaches its rope" + label);
            }
        }
        helper.succeed();
    }
}
