package com.otectus.plantfiber.gametest;

import static com.otectus.plantfiber.gametest.PlantFiberTests.TEMPLATE;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.block.GrassBedBlock;
import com.otectus.plantfiber.dev.RopePlacementFixture;
import com.otectus.plantfiber.registry.ModBlocks;
import com.otectus.plantfiber.registry.ModItems;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The custom two-part bed: transactional placement, single loot owner, occupancy and respawning. */
@GameTestHolder(PlantFiberMod.MODID)
@PrefixGameTestTemplate(false)
public final class BedGameTests {
    private static final String DEFAULTS = "pf_bed_defaults";
    private static final String DISABLED = "pf_bed_disabled";
    private static final String NETHER = "pf_bed_nether";

    private BedGameTests() {
    }

    @BeforeBatch(batch = DEFAULTS)
    public static void defaults(ServerLevel level) {
        PlantFiberTests.useDefaults();
    }

    @AfterBatch(batch = DEFAULTS)
    public static void afterDefaults(ServerLevel level) {
        PlantFiberTests.restoreConfig();
    }

    @BeforeBatch(batch = NETHER)
    public static void nether(ServerLevel level) {
        PlantFiberTests.useDefaults();
    }

    @AfterBatch(batch = NETHER)
    public static void afterNether(ServerLevel level) {
        PlantFiberTests.restoreConfig();
    }

    @BeforeBatch(batch = DISABLED)
    public static void disabled(ServerLevel level) {
        PlantFiberTests.useConfig(config -> config.enableGrassBed = false);
    }

    @AfterBatch(batch = DISABLED)
    public static void afterDisabled(ServerLevel level) {
        PlantFiberTests.restoreConfig();
    }

    private static GrassBedBlock bed() {
        return ModBlocks.GRASS_BED.get();
    }

    /** Place a pair directly, without neighbour updates, for tests that are not about placement. */
    private static BlockPos placePair(GameTestHelper helper, BlockPos foot, Direction facing) {
        BlockState footState = bed().defaultBlockState().setValue(GrassBedBlock.FACING, facing);
        BlockPos head = foot.relative(facing);
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        helper.getLevel().setBlock(helper.absolutePos(foot), footState, flags);
        helper.getLevel().setBlock(helper.absolutePos(head), footState.setValue(GrassBedBlock.PART, BedPart.HEAD), flags);
        return head;
    }

    private static InteractionResult placeWithItem(GameTestHelper helper, FakePlayer player, ItemStack stack, BlockPos foot, Direction facing) {
        player.setYRot(facing.toYRot());
        return PlantFiberTests.useOn(helper, player, stack, foot.below(), Direction.UP);
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void itemPlacesBothHalvesForEveryFacing(GameTestHelper helper) {
        FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        ItemStack beds = new ItemStack(ModItems.GRASS_BED_ITEM.get(), 5);
        record Case(BlockPos foot, Direction facing) {
        }
        Case[] cases = {
                new Case(new BlockPos(1, 2, 6), Direction.NORTH),
                new Case(new BlockPos(3, 2, 2), Direction.SOUTH),
                new Case(new BlockPos(5, 2, 2), Direction.EAST),
                new Case(new BlockPos(6, 2, 6), Direction.WEST)};
        int expected = 5;
        for (Case c : cases) {
            InteractionResult result = placeWithItem(helper, player, beds, c.foot(), c.facing());
            helper.assertTrue(result.consumesAction(), "placing a " + c.facing() + " bed: " + result);
            expected--;
            helper.assertValueEqual(beds.getCount(), expected, "beds left after placing " + c.facing());
            BlockState foot = helper.getBlockState(c.foot());
            BlockState head = helper.getBlockState(c.foot().relative(c.facing()));
            helper.assertTrue(foot.is(bed()) && foot.getValue(GrassBedBlock.PART) == BedPart.FOOT
                    && foot.getValue(GrassBedBlock.FACING) == c.facing(), "foot of the " + c.facing() + " bed: " + foot);
            helper.assertTrue(head.is(bed()) && head.getValue(GrassBedBlock.PART) == BedPart.HEAD
                    && head.getValue(GrassBedBlock.FACING) == c.facing(), "head of the " + c.facing() + " bed: " + head);
            helper.assertTrue(bed().resolvePair(helper.getLevel(), foot, helper.absolutePos(c.foot())) != null, "valid pair");
        }
        helper.succeed();
    }

    /** A cancelled two-block placement restores both cells and the stack, and drops nothing. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void cancelledPlacementOfEitherHalfChangesNothing(GameTestHelper helper) {
        FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        BlockPos footDenied = new BlockPos(2, 2, 6);
        BlockPos headDenied = new BlockPos(5, 2, 5);
        BlockPos footDeniedAbs = helper.absolutePos(footDenied);
        BlockPos headDeniedAbs = helper.absolutePos(headDenied.relative(Direction.NORTH));
        RopePlacementFixture.denyPlacementAt(footDeniedAbs);
        RopePlacementFixture.denyPlacementAt(headDeniedAbs);
        try {
            ItemStack lastBed = new ItemStack(ModItems.GRASS_BED_ITEM.get(), 1);
            InteractionResult first = placeWithItem(helper, player, lastBed, footDenied, Direction.NORTH);
            InteractionResult second = placeWithItem(helper, player, lastBed, headDenied, Direction.NORTH);
            helper.assertFalse(first.consumesAction() || second.consumesAction(), "cancelled placements fail: " + first + ", " + second);
            helper.assertValueEqual(lastBed.getCount(), 1, "the last bed is still in the stack");
            for (BlockPos cell : new BlockPos[]{footDenied, footDenied.north(), headDenied, headDenied.north()}) {
                helper.assertTrue(helper.getBlockState(cell).isAir(), "cell restored to air: " + cell);
            }
        } finally {
            RopePlacementFixture.reset(footDeniedAbs, headDeniedAbs);
        }
        helper.runAfterDelay(2, () -> {
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.GRASS_BED_ITEM.get()), 0, "beds dropped");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void obstructedHeadRefusesThePlacement(GameTestHelper helper) {
        FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        BlockPos foot = new BlockPos(4, 2, 5);
        helper.setBlock(foot.north(), Blocks.STONE);
        ItemStack beds = new ItemStack(ModItems.GRASS_BED_ITEM.get(), 2);
        InteractionResult result = placeWithItem(helper, player, beds, foot, Direction.NORTH);
        helper.assertFalse(result.consumesAction(), "obstructed head: " + result);
        helper.assertTrue(helper.getBlockState(foot).isAir(), "no foot left behind");
        helper.assertValueEqual(beds.getCount(), 2, "nothing consumed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = DISABLED)
    public static void disabledBedRefusesPlacement(GameTestHelper helper) {
        FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        ItemStack beds = new ItemStack(ModItems.GRASS_BED_ITEM.get(), 1);
        InteractionResult result = placeWithItem(helper, player, beds, new BlockPos(4, 2, 5), Direction.NORTH);
        helper.assertValueEqual(result, InteractionResult.FAIL, "disabled placement");
        helper.assertTrue(helper.getBlockState(new BlockPos(4, 2, 5)).isAir(), "nothing placed");
        helper.assertValueEqual(beds.getCount(), 1, "nothing consumed");
        helper.succeed();
    }

    /** The head is the single loot owner: one bed in survival from either half, none in creative. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void breakingEitherHalfDropsExactlyOneBedInSurvival(GameTestHelper helper) {
        FakePlayer survival = PlantFiberTests.player(helper, GameType.SURVIVAL);
        BlockPos footFirst = new BlockPos(2, 2, 3);
        BlockPos headFirst = placePair(helper, new BlockPos(6, 2, 3), Direction.NORTH);
        placePair(helper, footFirst, Direction.NORTH);
        survival.gameMode.destroyBlock(helper.absolutePos(footFirst));
        survival.gameMode.destroyBlock(helper.absolutePos(headFirst));
        helper.runAfterDelay(2, () -> {
            for (BlockPos cell : new BlockPos[]{footFirst, footFirst.north(), headFirst, headFirst.south()}) {
                helper.assertTrue(helper.getBlockState(cell).isAir(), "bed half removed: " + cell);
            }
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.GRASS_BED_ITEM.get()), 2, "beds dropped by two survival breaks");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void breakingEitherHalfInCreativeDropsNothing(GameTestHelper helper) {
        FakePlayer creative = PlantFiberTests.player(helper, GameType.CREATIVE);
        BlockPos footFirst = new BlockPos(2, 2, 3);
        BlockPos headFirst = placePair(helper, new BlockPos(6, 2, 3), Direction.NORTH);
        placePair(helper, footFirst, Direction.NORTH);
        creative.gameMode.destroyBlock(helper.absolutePos(footFirst));
        creative.gameMode.destroyBlock(helper.absolutePos(headFirst));
        helper.runAfterDelay(2, () -> {
            for (BlockPos cell : new BlockPos[]{footFirst, footFirst.north(), headFirst, headFirst.south()}) {
                helper.assertTrue(helper.getBlockState(cell).isAir(), "bed half removed: " + cell);
            }
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.GRASS_BED_ITEM.get()), 0, "beds dropped in creative");
            helper.succeed();
        });
    }

    /** An adjacent bed half with a different facing is never adopted as this bed's partner. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void mismatchedNeighbourIsNotAPartner(GameTestHelper helper) {
        BlockPos foot = new BlockPos(4, 2, 5);
        BlockState footState = bed().defaultBlockState().setValue(GrassBedBlock.FACING, Direction.NORTH);
        BlockState wrongHead = bed().defaultBlockState().setValue(GrassBedBlock.FACING, Direction.EAST).setValue(GrassBedBlock.PART, BedPart.HEAD);
        int quiet = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        helper.getLevel().setBlock(helper.absolutePos(foot), footState, quiet);
        helper.getLevel().setBlock(helper.absolutePos(foot.north()), wrongHead, quiet);
        helper.assertTrue(bed().resolvePair(helper.getLevel(), footState, helper.absolutePos(foot)) == null, "mismatched facing is not a pair");
        // A real neighbour update now removes the orphaned foot.
        helper.getLevel().setBlock(helper.absolutePos(foot.north()), wrongHead, Block.UPDATE_ALL);
        helper.getLevel().blockUpdated(helper.absolutePos(foot.north()), Blocks.AIR);
        helper.getLevel().getBlockState(helper.absolutePos(foot.north())).updateNeighbourShapes(helper.getLevel(), helper.absolutePos(foot.north()), Block.UPDATE_ALL);
        helper.assertTrue(helper.getBlockState(foot).isAir(), "orphaned foot removed");
        helper.succeed();
    }

    /** Occupancy follows real sleepers: a real one keeps the bed, an abandoned flag is cleared on use. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void occupancyFollowsRealSleepers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos foot = new BlockPos(4, 2, 5);
        BlockPos head = placePair(helper, foot, Direction.NORTH);
        BlockPos headAbs = helper.absolutePos(head);
        FakePlayer player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(headAbs), Direction.UP, headAbs, false);

        // Abandoned: only the head says occupied and nobody sleeps here.
        level.setBlock(headAbs, helper.getBlockState(head).setValue(GrassBedBlock.OCCUPIED, true), Block.UPDATE_CLIENTS);
        helper.getBlockState(head).useWithoutItem(level, player, hit);
        helper.assertFalse(helper.getBlockState(head).getValue(GrassBedBlock.OCCUPIED)
                || helper.getBlockState(foot).getValue(GrassBedBlock.OCCUPIED), "abandoned occupancy cleared");

        // A real sleeper: NeoForge's sleep hook writes both halves, and another user cannot take the bed.
        Villager sleeper = helper.spawn(EntityType.VILLAGER, foot.east());
        sleeper.startSleeping(headAbs);
        helper.assertTrue(helper.getBlockState(head).getValue(GrassBedBlock.OCCUPIED)
                && helper.getBlockState(foot).getValue(GrassBedBlock.OCCUPIED), "both halves occupied by the sleeper");
        level.setBlock(helper.absolutePos(foot), helper.getBlockState(foot).setValue(GrassBedBlock.OCCUPIED, false), Block.UPDATE_CLIENTS);
        helper.getBlockState(head).useWithoutItem(level, player, hit);
        helper.assertTrue(helper.getBlockState(head).getValue(GrassBedBlock.OCCUPIED)
                && helper.getBlockState(foot).getValue(GrassBedBlock.OCCUPIED), "a disagreeing half never frees a real sleeper's bed");
        helper.assertTrue(sleeper.isSleeping(), "the sleeper was not ejected");

        sleeper.stopSleeping();
        helper.assertFalse(helper.getBlockState(head).getValue(GrassBedBlock.OCCUPIED)
                || helper.getBlockState(foot).getValue(GrassBedBlock.OCCUPIED), "waking clears both halves");
        sleeper.discard();
        helper.succeed();
    }

    private static Optional<ServerPlayer.RespawnPosAngle> respawnAt(GameTestHelper helper, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        return helper.getLevel().getBlockState(pos).getRespawnPosition(EntityType.PLAYER, helper.getLevel(), pos, 0.0F);
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void respawnUsesTheValidatedHeadAndAvoidsHazards(GameTestHelper helper) {
        BlockPos foot = new BlockPos(4, 2, 5);
        BlockPos head = placePair(helper, foot, Direction.NORTH);

        Optional<ServerPlayer.RespawnPosAngle> open = respawnAt(helper, head);
        Optional<ServerPlayer.RespawnPosAngle> fromFoot = respawnAt(helper, foot);
        helper.assertTrue(open.isPresent(), "an open bed gives a respawn position");
        helper.assertTrue(fromFoot.isPresent() && fromFoot.get().position().equals(open.get().position()),
                "either stored half resolves to its own head");

        // Fire on every floor cell around the bed except one: the search must skip to that cell.
        BlockPos safe = foot.west();
        for (int x = 3; x <= 5; x++) {
            for (int z = 3; z <= 6; z++) {
                BlockPos cell = new BlockPos(x, 2, z);
                if (!cell.equals(foot) && !cell.equals(head) && !cell.equals(safe)) {
                    helper.setBlock(cell, Blocks.FIRE);
                }
            }
        }
        // Block standing on the bed itself, so the remaining candidates are the hazards and the safe cell.
        helper.setBlock(foot.above(), Blocks.STONE);
        helper.setBlock(head.above(), Blocks.STONE);
        Optional<ServerPlayer.RespawnPosAngle> skipped = respawnAt(helper, head);
        helper.assertTrue(skipped.isPresent(), "a later safe candidate is still found");
        helper.assertValueEqual(BlockPos.containing(skipped.get().position()), helper.absolutePos(safe), "respawn cell");

        // With the last safe cell obstructed nothing is valid, and vanilla's fallback takes over.
        helper.setBlock(safe, Blocks.STONE);
        helper.setBlock(safe.above(), Blocks.STONE);
        helper.assertTrue(respawnAt(helper, head).isEmpty(), "no valid position gives no respawn");

        // Half a bed is not a respawn point.
        helper.setBlock(foot, Blocks.AIR);
        helper.assertTrue(respawnAt(helper, head).isEmpty(), "a lone head is not a respawn point");
        helper.succeed();
    }

    /**
     * Where beds do not work (here the Nether) using one explodes it like a vanilla bed: both halves go,
     * nothing drops even when the foot is the half used, and no sleep or respawn point is started.
     * Alone in its batch because it counts every bed item spawned anywhere.
     */
    @GameTest(template = TEMPLATE, batch = NETHER, timeoutTicks = 200)
    public static void usingABedWhereBedsFailExplodesWithoutDrops(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        helper.assertTrue(nether != null && !nether.dimensionType().bedWorks(), "the Nether does not support beds");
        BlockPos foot = new BlockPos(2056, 70, 2056);
        ChunkPos chunk = new ChunkPos(foot);
        nether.setChunkForced(chunk.x, chunk.z, true);
        try {
            for (BlockPos cell : BlockPos.betweenClosed(foot.offset(-3, 0, -4), foot.offset(3, 3, 3))) {
                nether.setBlock(cell, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            for (BlockPos cell : BlockPos.betweenClosed(foot.offset(-3, -1, -4), foot.offset(3, -1, 3))) {
                nether.setBlock(cell, Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            BlockState footState = bed().defaultBlockState().setValue(GrassBedBlock.FACING, Direction.NORTH);
            int quiet = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            nether.setBlock(foot, footState, quiet);
            nether.setBlock(foot.north(), footState.setValue(GrassBedBlock.PART, BedPart.HEAD), quiet);

            FakePlayer player = new FakePlayer(nether, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "plantfiber_test"));
            RopePlacementFixture.resetItemSpawns(ModItems.GRASS_BED_ITEM.get());
            InteractionResult result = nether.getBlockState(foot)
                    .useWithoutItem(nether, player, new BlockHitResult(Vec3.atCenterOf(foot), Direction.UP, foot, false));
            helper.assertValueEqual(result, InteractionResult.SUCCESS, "using the bed");
            helper.assertFalse(nether.getBlockState(foot).is(bed()) || nether.getBlockState(foot.north()).is(bed()), "both halves gone");
            helper.assertValueEqual(RopePlacementFixture.itemSpawns(ModItems.GRASS_BED_ITEM.get()), 0, "bed items spawned");
            helper.assertTrue(player.getRespawnPosition() == null && !player.isSleeping(), "no spawn point and no sleep");
        } finally {
            nether.setChunkForced(chunk.x, chunk.z, false);
        }
        helper.succeed();
    }

    /** Disabling new use must not strand a player whose spawn is already a valid Grass Bed. */
    @GameTest(template = TEMPLATE, batch = DISABLED)
    public static void disabledBedStillServesAsRespawnPoint(GameTestHelper helper) {
        BlockPos head = placePair(helper, new BlockPos(4, 2, 5), Direction.NORTH);
        helper.assertTrue(respawnAt(helper, head).isPresent(), "respawn is not gated on enableGrassBed");
        helper.succeed();
    }

    /** Rotations and mirrors keep each head exactly where its transformed foot and facing put it. */
    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void structureTransformsKeepThePairTogether(GameTestHelper helper) {
        BlockPos pivot = BlockPos.ZERO;
        BlockPos foot = new BlockPos(1, 0, 2);
        BlockState footState = bed().defaultBlockState().setValue(GrassBedBlock.FACING, Direction.NORTH);
        BlockPos head = foot.relative(Direction.NORTH);
        for (Mirror mirror : Mirror.values()) {
            for (Rotation rotation : Rotation.values()) {
                BlockState transformed = footState.mirror(mirror).rotate(rotation);
                BlockPos newFoot = StructureTemplate.transform(foot, mirror, rotation, pivot);
                BlockPos newHead = StructureTemplate.transform(head, mirror, rotation, pivot);
                helper.assertValueEqual(newFoot.relative(transformed.getValue(GrassBedBlock.FACING)), newHead,
                        "head position under " + mirror + "/" + rotation);
            }
        }
        helper.succeed();
    }
}
