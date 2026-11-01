package com.otectus.plantfiber.block;

import com.mojang.serialization.MapCodec;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import com.otectus.plantfiber.entity.RopeKnotEntity;
import com.otectus.plantfiber.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A climbable, self-supporting hanging rope. Unlike a ladder it does not need a solid block
 * behind every segment: a rope is valid as long as it hangs from a valid anchor above or from
 * another rope that ultimately connects to one. Climbing is provided by the
 * {@code #minecraft:climbable} block tag, not by code here.
 *
 * <p>Rope can be anchored two ways. Normally it hangs below a valid anchor block (clicking any
 * face of that block starts it in the cell directly below). It may also be tied to the side of a
 * fence, in which case it starts one block outward from the fence and {@link #FENCE_ANCHORED} is
 * set on that top segment, with {@link #HORIZONTAL_FACING} pointing back toward the fence.
 */
public class RopeBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<RopeBlock> CODEC = simpleCodec(RopeBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final BooleanProperty FENCE_ANCHORED = BooleanProperty.create("fence_anchored");
    public static final DirectionProperty HORIZONTAL_FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);
    // Fence-anchored ropes hug the fence's outer face: the 4×4 column is pushed flush against the
    // post side it is tied to (HORIZONTAL_FACING points at that fence), so the whole column runs
    // down the outside of the fence instead of floating one cell out.
    private static final VoxelShape SHAPE_HUG_NORTH = Block.box(6.0, 0.0, 0.0, 10.0, 16.0, 4.0);
    private static final VoxelShape SHAPE_HUG_SOUTH = Block.box(6.0, 0.0, 12.0, 10.0, 16.0, 16.0);
    private static final VoxelShape SHAPE_HUG_WEST = Block.box(0.0, 0.0, 6.0, 4.0, 16.0, 10.0);
    private static final VoxelShape SHAPE_HUG_EAST = Block.box(12.0, 0.0, 6.0, 16.0, 16.0, 10.0);

    private static VoxelShape hugShape(Direction facing) {
        return switch (facing) {
            case SOUTH -> SHAPE_HUG_SOUTH;
            case WEST -> SHAPE_HUG_WEST;
            case EAST -> SHAPE_HUG_EAST;
            default -> SHAPE_HUG_NORTH;
        };
    }

    public RopeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(WATERLOGGED, Boolean.FALSE)
                .setValue(FENCE_ANCHORED, Boolean.FALSE)
                .setValue(HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED, FENCE_ANCHORED, HORIZONTAL_FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FENCE_ANCHORED) ? hugShape(state.getValue(HORIZONTAL_FACING)) : SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
        return false;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    // --- Structure transforms ---

    /** Fence-hung segments keep pointing at their fence; centred rope has no meaningful facing to turn. */
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        if (!state.getValue(FENCE_ANCHORED)) {
            return state;
        }
        return state.setValue(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (!state.getValue(FENCE_ANCHORED)) {
            return state;
        }
        return state.setValue(HORIZONTAL_FACING, mirror.mirror(state.getValue(HORIZONTAL_FACING)));
    }

    // --- Support / anchoring ---

    /** A normal block can support a rope hanging below it if it is tagged or presents a sturdy down face. */
    boolean isValidNormalAnchor(BlockState state, LevelReader level, BlockPos pos) {
        return state.is(ModTags.ROPE_ANCHOR_BLOCKS) || state.isFaceSturdy(level, pos, Direction.DOWN);
    }

    /** A fence (by tag) can support an outward, side-tied rope. */
    public boolean isValidFenceAnchor(BlockState state) {
        return state.is(ModTags.ROPE_FENCE_ANCHORS);
    }

    private boolean isSupportedFrom(LevelReader level, BlockPos abovePos) {
        BlockState above = level.getBlockState(abovePos);
        return above.is(this) || isValidNormalAnchor(above, level, abovePos);
    }

    /**
     * The one support policy, shared by block updates and knot removal. Any rope can hang from the rope
     * or valid anchor directly above it; a fence-hung segment can also hang from the fence beside it
     * (its {@link #HORIZONTAL_FACING} side).
     *
     * @param excludedAnchor a fence position that must not count as support, used when the knot tied
     *                       there is being removed even though the fence block itself remains
     */
    public boolean isSupported(BlockState state, LevelReader level, BlockPos pos, @Nullable BlockPos excludedAnchor) {
        if (isSupportedFrom(level, pos.above())) {
            return true;
        }
        if (!state.getValue(FENCE_ANCHORED)) {
            return false;
        }
        BlockPos fencePos = pos.relative(state.getValue(HORIZONTAL_FACING));
        if (fencePos.equals(excludedAnchor)) {
            return false;
        }
        // An unloaded neighbour is not proof of missing support: defer, never force-load it.
        if (!level.hasChunkAt(fencePos)) {
            return true;
        }
        return isValidFenceAnchor(level.getBlockState(fencePos));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!EffectivePlantFiberConfig.forLevel(level).ropeBreaksWhenUnsupported()) {
            return true;
        }
        return isSupported(state, level, pos, null);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        // A rope draws support from the block above and, when fence-hung, from the fence beside it.
        // Schedule a check when one of those neighbours changes rather than destroying synchronously
        // inside a neighbour-update sweep; the check then removes at most this one segment.
        if (EffectivePlantFiberConfig.forLevel(level).ropeBreaksWhenUnsupported()) {
            boolean watch = direction == Direction.UP
                    || (state.getValue(FENCE_ANCHORED) && direction == state.getValue(HORIZONTAL_FACING));
            if (watch) {
                level.scheduleTick(pos, this, 1);
            }
        }
        return state;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) {
            // Removing this rope fires neighbour updates to the rope below, propagating the break
            // strictly downward one block per tick.
            level.destroyBlock(pos, EffectivePlantFiberConfig.local().unsupportedRopeDropsItems());
        }
    }

    // --- Replaceability and fluids ---

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Placement is fully driven through RopeBlockItem -> tryPlaceFromContext; this remains as a
        // sane fallback for any vanilla placement path and respects the enable flag.
        GameplayConfigSnapshot config = EffectivePlantFiberConfig.forLevel(context.getLevel());
        if (!config.enableRope()) {
            return null;
        }
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        boolean waterlogged = config.ropeCanBeWaterlogged() && fluid.getType() == Fluids.WATER;
        return this.defaultBlockState().setValue(WATERLOGGED, waterlogged);
    }

    /** Water can only be added to a rope while waterlogging is enabled; existing water is never drained by config. */
    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        GameplayConfigSnapshot config = level instanceof LevelReader reader
                ? EffectivePlantFiberConfig.forLevel(reader)
                : EffectivePlantFiberConfig.contextFree();
        return config.ropeCanBeWaterlogged() && SimpleWaterloggedBlock.super.canPlaceLiquid(player, level, pos, state, fluid);
    }

    boolean canReplaceWithRope(LevelReader level, BlockPos pos, GameplayConfigSnapshot config) {
        return isRopeReplaceable(level.getBlockState(pos), config);
    }

    /**
     * The replacement decision, in a fixed order so no setting can fall through to a later rule:
     * <ol>
     *   <li>existing rope is never replaced;</li>
     *   <li>fluid safety, ahead of every tag: lava and other fluids are refused, and water is only taken
     *       as a source the new rope can hold (waterlogging enabled) — dry rope never erases a water cell;</li>
     *   <li>an explicit {@code #plantfiber:rope_replaceable_blocks} entry is the pack override;</li>
     *   <li>tagged vegetation is decided by {@code ropeCanReplacePlants} alone;</li>
     *   <li>only everything else reaches ordinary replaceability.</li>
     * </ol>
     * Blocks with a block entity are only ever replaced through the explicit tag.
     */
    public boolean isRopeReplaceable(BlockState state, GameplayConfigSnapshot config) {
        if (state.is(this)) {
            return false;
        }
        FluidState fluid = state.getFluidState();
        if (!fluid.isEmpty() && !(fluid.getType() == Fluids.WATER && config.ropeCanBeWaterlogged())) {
            return false;
        }
        if (state.is(ModTags.ROPE_REPLACEABLE_BLOCKS)) {
            return true;
        }
        if (state.hasBlockEntity()) {
            return false;
        }
        if (state.is(ModTags.VEGETATION)) {
            return config.ropeCanReplacePlants();
        }
        return state.canBeReplaced();
    }

    // --- Placement orchestration ---

    /**
     * Entry point for placing/extending rope with the rope item, delegated from
     * {@code RopeBlockItem.useOn} and therefore already inside NeoForge's {@code ItemStack.useOn}
     * placement transaction. The knot route reaches the same code by invoking the held stack's
     * {@code useOn} with a fence hit, so both routes share one resolver, one authorization pass and
     * one NeoForge wrapper.
     */
    public InteractionResult tryPlaceFromContext(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        GameplayConfigSnapshot config = EffectivePlantFiberConfig.forLevel(level);
        RopePlacement.Resolved resolved =
                RopePlacement.resolve(this, level, config, context.getClickedPos(), context.getClickedFace());
        if (resolved == null) {
            // Not a rope placement here: PASS so an off-hand item still gets its turn.
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ItemStack held = context.getItemInHand();
        if (!RopePlacement.isAuthorized(level, player, held, resolved)) {
            return InteractionResult.FAIL;
        }
        return switch (resolved.kind()) {
            case KNOT -> placeKnot(level, player, held, resolved);
            case SEGMENT -> placeSegment(level, player, held, resolved, config);
        };
    }

    /**
     * Side-clicking a fence creates a {@link RopeKnotEntity} on the post, consuming one rope. A knot has
     * no block snapshot for NeoForge to roll back, so the anchor, the absence of a knot and the player's
     * authorization are rechecked immediately before insertion, and the insertion itself (cancellable
     * through {@code EntityJoinLevelEvent}) must succeed before anything is charged or sounded. A refused
     * insertion leaves the world untouched; in particular it never runs the knot's removal path.
     */
    private InteractionResult placeKnot(Level level, Player player, ItemStack held, RopePlacement.Resolved resolved) {
        BlockPos fencePos = resolved.target();
        if (!level.isLoaded(fencePos) || !isValidFenceAnchor(level.getBlockState(fencePos))
                || findKnot(level, fencePos) != null || !RopePlacement.isAuthorized(level, player, held, resolved)) {
            return InteractionResult.FAIL;
        }
        RopeKnotEntity created = new RopeKnotEntity(level, fencePos, resolved.supportFace());
        if (!level.addFreshEntity(created)) {
            return InteractionResult.FAIL;
        }
        created.playPlacementSound();
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Place one rope block. The target is revalidated immediately before mutation, failure of the
     * mutation itself is propagated, and the stack is only charged once the block actually changed —
     * NeoForge owns the rollback (block and stack) if a placement event later cancels this transaction.
     */
    private InteractionResult placeSegment(Level level, Player player, ItemStack held, RopePlacement.Resolved resolved,
                                           GameplayConfigSnapshot config) {
        BlockPos target = resolved.target();
        if (!isWithinPlaceableBounds(level, target) || !canReplaceWithRope(level, target, config)
                || !RopePlacement.isAuthorized(level, player, held, resolved)) {
            return InteractionResult.FAIL;
        }
        // The replacement policy only admits a fluid when it is a water source this rope will hold.
        boolean waterlogged = level.getFluidState(target).getType() == Fluids.WATER;
        BlockState newState = this.defaultBlockState()
                .setValue(WATERLOGGED, waterlogged)
                .setValue(FENCE_ANCHORED, resolved.fenceAnchored())
                .setValue(HORIZONTAL_FACING, resolved.facing());

        RopePlacement.armPlacementSound(level, target, newState);
        if (!level.setBlock(target, newState, Block.UPDATE_ALL)) {
            RopePlacement.clearPlacementSound();
            return InteractionResult.FAIL;
        }
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Extend the rope hanging from a knot: the outward top segment if it is missing, otherwise the
     * bottom of the existing column. Routed through the held stack's {@code useOn} so this shares the
     * item route's NeoForge transaction. Server-side.
     */
    public InteractionResult extendFromKnot(BlockPos fencePos, Direction exitDirection,
                                            Player player, InteractionHand hand) {
        Vec3 hitLocation = Vec3.atCenterOf(fencePos)
                .add(exitDirection.getStepX() * 0.5D, exitDirection.getStepY() * 0.5D, exitDirection.getStepZ() * 0.5D);
        BlockHitResult hit = new BlockHitResult(hitLocation, exitDirection, fencePos, false);
        return player.getItemInHand(hand).useOn(new UseOnContext(player, hand, hit));
    }

    /**
     * NeoForge defers this callback until a captured placement is accepted, so it is the first point at
     * which the placement is genuinely committed — and therefore where the placement sound belongs.
     */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && RopePlacement.consumePlacementSound(level, pos, state)) {
            SoundType sound = state.getSoundType(level, pos, null);
            level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS,
                    (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        }
    }

    @Nullable
    public static RopeKnotEntity findKnot(Level level, BlockPos fencePos) {
        for (RopeKnotEntity knot : level.getEntitiesOfClass(RopeKnotEntity.class, new AABB(fencePos))) {
            if (knot.getPos().equals(fencePos)) {
                return knot;
            }
        }
        return null;
    }

    boolean isWithinPlaceableBounds(Level level, BlockPos pos) {
        return level.getWorldBorder().isWithinBounds(pos)
                && pos.getY() >= level.getMinBuildHeight()
                && pos.getY() < level.getMaxBuildHeight();
    }

    // --- Fire ---

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 60;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 30;
    }
}
