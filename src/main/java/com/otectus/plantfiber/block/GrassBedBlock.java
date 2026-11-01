package com.otectus.plantfiber.block;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.MapCodec;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The two-block Grass Bed, rendered from JSON models (not vanilla's bed renderer). It uses the vanilla
 * {@code facing}, {@code part} and {@code occupied} properties and NeoForge's custom-bed hooks for
 * sleeping, occupancy and respawning.
 */
public class GrassBedBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<GrassBedBlock> CODEC = simpleCodec(GrassBedBlock::new);
    public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;
    public static final BooleanProperty OCCUPIED = BlockStateProperties.OCCUPIED;

    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 6.0, 16.0);

    public GrassBedBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, BedPart.FOOT)
                .setValue(OCCUPIED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, OCCUPIED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    // --- Bed interaction ---

    /**
     * Ordinary bed use. Held items reach this through the default {@code useItemOn} pass-through, as for
     * vanilla beds. Sleeping goes through {@link Player#startSleepInBed}, so vanilla and NeoForge enforce
     * every sleeping rule, event and refusal message.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.CONSUME;
        }

        if (!EffectivePlantFiberConfig.local().enableGrassBed()) {
            return InteractionResult.FAIL;
        }

        BedPair pair = resolvePair(level, state, pos);

        // Beds explode wherever they do not work (the Nether, the End, any dimension without bed_works).
        // As with vanilla beds the head goes first: the foot then falls through its neighbour update and,
        // owning no loot, drops nothing, so the exploding bed is never handed back as an item.
        if (!level.dimensionType().bedWorks()) {
            if (pair != null) {
                level.removeBlock(pair.headPos(), false);
                level.removeBlock(pair.footPos(), false);
            } else {
                level.removeBlock(pos, false);
            }
            Vec3 center = pos.getCenter();
            level.explode(null, level.damageSources().badRespawnPointExplosion(center), null,
                    center, 5.0f, true, Level.ExplosionInteraction.BLOCK);
            return InteractionResult.SUCCESS;
        }

        if (pair == null) {
            return InteractionResult.CONSUME;
        }

        // Repair stale occupancy before reading it. A flag with nobody actually asleep in either half was
        // abandoned (a crash, a removed sleeper) and is cleared; a real sleeper keeps both halves occupied,
        // so a disagreeing half can never hand their bed to someone else.
        boolean sleeperPresent = hasSleeper(level, pair);
        setPairOccupied(level, pair, sleeperPresent);

        if (sleeperPresent) {
            player.displayClientMessage(Component.translatable("block.minecraft.bed.occupied"), true);
            return InteractionResult.SUCCESS;
        }

        Either<Player.BedSleepingProblem, Unit> result = player.startSleepInBed(pair.headPos());
        result.ifLeft(problem -> {
            Component message = problem.getMessage();
            if (message != null) {
                player.displayClientMessage(message, true);
            }
        });

        result.ifRight(unit -> {
            // Re-resolve: starting sleep can have changed the world underneath us.
            BedPair current = resolvePair(level, level.getBlockState(pair.headPos()), pair.headPos());
            if (current != null) {
                setPairOccupied(level, current, true);
            }
        });

        return InteractionResult.SUCCESS;
    }

    // --- Two-part placement ---

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        BlockPos headPos = context.getClickedPos().relative(facing);
        if (!canPlaceHeadAt(context, headPos)) {
            return null;
        }
        return this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(PART, BedPart.FOOT);
    }

    /**
     * Whether the head half may go at {@code headPos} for this placement: a replaceable, loaded cell inside
     * the build height and world border that the placing player may modify (spawn protection included).
     */
    public boolean canPlaceHeadAt(BlockPlaceContext context, BlockPos headPos) {
        Level level = context.getLevel();
        if (!level.isInWorldBounds(headPos) || !level.isLoaded(headPos)
                || !level.getWorldBorder().isWithinBounds(headPos)) {
            return false;
        }
        Player player = context.getPlayer();
        if (player != null && !level.mayInteract(player, headPos)) {
            return false;
        }
        return level.getBlockState(headPos).canBeReplaced(context);
    }

    /**
     * Completes the pair for placers other than {@code ConfigurableBedItem} (which already placed both
     * halves inside its transaction), then announces both halves to their neighbours.
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || state.getValue(PART) != BedPart.FOOT) {
            return;
        }
        BlockPos headPos = getOtherPartPos(state, pos);
        BlockState headState = state.setValue(PART, BedPart.HEAD);
        if (resolvePair(level, state, pos) == null) {
            level.setBlock(headPos, headState, Block.UPDATE_ALL);
        }
        level.blockUpdated(pos, Blocks.AIR);
        state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
        level.blockUpdated(headPos, Blocks.AIR);
        headState.updateNeighbourShapes(level, headPos, Block.UPDATE_ALL);
    }

    // --- Breaking logic ---

    /**
     * Vanilla destruction ordering: only a creative player breaking the <em>foot</em> silently removes
     * the head, because the head is this bed's single loot owner and creative must not drop anything.
     * Every survival case is left to {@link #updateShape}, so the counterpart is destroyed through the
     * normal neighbour update and resolves its loot table exactly once.
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(PART) == BedPart.FOOT) {
            BedPair pair = resolvePair(level, state, pos);
            if (pair != null) {
                level.setBlock(pair.headPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, pair.headPos(), Block.getId(pair.headState()));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** A half whose partner cell no longer holds its exact counterpart (same facing, other part) is removed. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        Direction facing = state.getValue(FACING);
        Direction toOther = state.getValue(PART) == BedPart.FOOT ? facing : facing.getOpposite();

        if (direction == toOther && !isCounterpart(state, neighborState)) {
            return Blocks.AIR.defaultBlockState();
        }

        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    // --- Block entity ---

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GrassBedBlockEntity(pos, state);
    }

    // --- NeoForge custom-bed hooks ---

    @Override
    public boolean isBed(BlockState state, BlockGetter level, BlockPos pos, LivingEntity sleeper) {
        return true;
    }

    @Override
    public Direction getBedDirection(BlockState state, LevelReader level, BlockPos pos) {
        return state.getValue(FACING);
    }

    @Override
    public void setBedOccupied(BlockState state, Level level, BlockPos pos, LivingEntity sleeper, boolean occupied) {
        BedPair pair = resolvePair(level, state, pos);
        if (pair == null) {
            // Half a bed: still keep this block's own state honest.
            setOccupiedIfChanged(level, pos, state, occupied);
            return;
        }
        setPairOccupied(level, pair, occupied);
    }

    /**
     * Delegated to {@link GrassBedRespawn}, which uses vanilla's stand-up candidate ordering with an
     * added hazard veto. Deliberately not gated on {@code enableGrassBed}: disabling placement/use must
     * not strand a player who already set their spawn at a valid bed.
     */
    @Override
    public Optional<ServerPlayer.RespawnPosAngle> getRespawnPosition(BlockState state, EntityType<?> type,
                                                                     LevelReader levelReader, BlockPos pos, float orientation) {
        return GrassBedRespawn.findRespawnPosition(this, state, type, levelReader, pos, orientation);
    }

    // --- Pathfinding ---

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
        return false;
    }

    // --- Seed for model randomization ---

    @Override
    protected long getSeed(BlockState state, BlockPos pos) {
        BlockPos footPos = state.getValue(PART) == BedPart.FOOT ? pos : pos.relative(state.getValue(FACING).getOpposite());
        return Mth.getSeed(footPos.getX(), pos.getY(), footPos.getZ());
    }

    // --- Helpers ---

    /** A validated head/foot pair: same block, opposite parts, matching facing, reciprocal positions. */
    public record BedPair(BlockPos headPos, BlockState headState, BlockPos footPos, BlockState footState,
                          Direction facing) {
    }

    /**
     * Resolve the bed {@code state}/{@code pos} belongs to, or {@code null} when the two halves do not
     * form a valid pair. Bounded to the two cells involved: it never scans, recurses, or adopts an
     * unrelated bed block that merely happens to be adjacent.
     */
    @Nullable
    public BedPair resolvePair(BlockGetter level, BlockState state, BlockPos pos) {
        if (!state.is(this)) {
            return null;
        }
        BlockPos otherPos = getOtherPartPos(state, pos);
        BlockState otherState = level.getBlockState(otherPos);
        if (!isCounterpart(state, otherState) || !getOtherPartPos(otherState, otherPos).equals(pos)) {
            return null;
        }
        Direction facing = state.getValue(FACING);
        return state.getValue(PART) == BedPart.HEAD
                ? new BedPair(pos, state, otherPos, otherState, facing)
                : new BedPair(otherPos, otherState, pos, state, facing);
    }

    /** True when {@code other} is this bed's other half: the same block, the other part, the same facing. */
    private boolean isCounterpart(BlockState state, BlockState other) {
        return other.is(this)
                && other.getValue(PART) != state.getValue(PART)
                && other.getValue(FACING) == state.getValue(FACING);
    }

    /** Write {@code occupied} to both halves, skipping any half that already matches. */
    private void setPairOccupied(Level level, BedPair pair, boolean occupied) {
        setOccupiedIfChanged(level, pair.headPos(), pair.headState(), occupied);
        setOccupiedIfChanged(level, pair.footPos(), pair.footState(), occupied);
    }

    /** Whether a living entity is actually asleep in either half of this pair. */
    private static boolean hasSleeper(Level level, BedPair pair) {
        AABB area = new AABB(pair.headPos()).minmax(new AABB(pair.footPos())).inflate(1.0D);
        return !level.getEntitiesOfClass(LivingEntity.class, area, sleeper -> sleeper.isSleeping()
                && sleeper.getSleepingPos()
                .map(at -> at.equals(pair.headPos()) || at.equals(pair.footPos()))
                .orElse(false)).isEmpty();
    }

    private static void setOccupiedIfChanged(Level level, BlockPos pos, BlockState state, boolean occupied) {
        if (state.getValue(OCCUPIED) != occupied) {
            level.setBlock(pos, state.setValue(OCCUPIED, occupied), Block.UPDATE_ALL);
        }
    }

    public static BlockPos getOtherPartPos(BlockState state, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return state.getValue(PART) == BedPart.FOOT ? pos.relative(facing) : pos.relative(facing.getOpposite());
    }
}
