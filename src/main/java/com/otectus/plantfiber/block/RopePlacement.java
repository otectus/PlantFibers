package com.otectus.plantfiber.block;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import com.otectus.plantfiber.entity.RopeKnotEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The single place that decides <em>what</em> a rope use would change, shared by the item route
 * ({@link com.otectus.plantfiber.item.RopeBlockItem}) and the knot route
 * ({@link RopeKnotEntity#interact}). Resolution reads loaded blocks only and never mutates the world, so
 * the same answer can be authorized, revalidated and then committed by {@link RopeBlock}.
 *
 * <p>It also carries the transient "this position was just placed by a rope use" marker that lets the
 * placement sound wait until NeoForge actually accepts the placement (see {@link RopeBlock#onPlace}).
 * A marker is bound to one dimension, position, state and game tick, holds no level reference, and is
 * dropped when its placement event is cancelled, when it is consumed, when a later use replaces it, or
 * when the server stops. A rejected placement can therefore never sound later, whether at the next use
 * or at a command placement on the same block.
 */
@EventBusSubscriber(modid = PlantFiberMod.MODID)
public final class RopePlacement {
    /** What a use would create: the knot entity on a fence post, or one rope block. */
    public enum Kind {
        KNOT,
        SEGMENT
    }

    /**
     * @param target        the block position that would change (the fence post for a knot)
     * @param authorizePos  the position handed to {@link Player#mayUseItemAt} so the adventure-mode
     *                      {@code can_place_on} check sees the actual supporting block
     * @param supportFace   the face of the supporting block the placement leans on
     * @param fenceAnchored the {@link RopeBlock#FENCE_ANCHORED} value the new segment inherits
     * @param facing        the {@link RopeBlock#HORIZONTAL_FACING} value the new segment inherits
     */
    public record Resolved(Kind kind, BlockPos target, BlockPos authorizePos, Direction supportFace,
                           boolean fenceAnchored, Direction facing) {
    }

    private record PendingSound(ResourceKey<Level> dimension, BlockPos pos, BlockState state, long gameTime) {
    }

    @Nullable
    private static PendingSound pendingSound;

    private RopePlacement() {
    }

    /**
     * Work out the intended placement for a use against {@code clickedPos}/{@code clickedFace}, or
     * {@code null} when this interaction is not a rope placement at all (the caller then returns
     * {@code PASS} so the off-hand item is still tried). Placement priority and the two-click fence
     * behaviour are unchanged: existing column &rarr; fence knot, then fence rope &rarr; underside anchor.
     */
    @Nullable
    public static Resolved resolve(RopeBlock rope, Level level, GameplayConfigSnapshot config,
                                   BlockPos clickedPos, Direction clickedFace) {
        if (!level.isLoaded(clickedPos)) {
            return null;
        }
        BlockState clickedState = level.getBlockState(clickedPos);

        if (clickedState.is(rope)) {
            return extendColumn(rope, level, config, clickedPos);
        }

        if (clickedFace.getAxis().isHorizontal()
                && config.enableFenceRopeAnchors()
                && rope.isValidFenceAnchor(clickedState)) {
            RopeKnotEntity knot = RopeBlock.findKnot(level, clickedPos);
            if (knot == null) {
                // First click: the wrap around the post. HORIZONTAL_FACING is unused for the knot itself.
                return new Resolved(Kind.KNOT, clickedPos, clickedPos.relative(clickedFace), clickedFace,
                        true, clickedFace.getOpposite());
            }
            Direction exit = knot.getExitDirection();
            BlockPos outward = clickedPos.relative(exit);
            if (!level.isLoaded(outward)) {
                return null;
            }
            if (level.getBlockState(outward).is(rope)) {
                return extendColumn(rope, level, config, outward);
            }
            // HORIZONTAL_FACING points back toward the supporting fence.
            return segment(rope, level, config, outward, exit, true, exit.getOpposite());
        }

        if (rope.isValidNormalAnchor(clickedState, level, clickedPos)) {
            return segment(rope, level, config, clickedPos.below(), Direction.DOWN, false, Direction.NORTH);
        }

        return null;
    }

    /** Walk down the connected column (bounded by the build height, never recursive) to the cell below its lowest rope. */
    @Nullable
    private static Resolved extendColumn(RopeBlock rope, Level level, GameplayConfigSnapshot config, BlockPos columnPos) {
        BlockState columnState = level.getBlockState(columnPos);
        boolean fenceAnchored = columnState.getValue(RopeBlock.FENCE_ANCHORED);
        Direction facing = fenceAnchored ? columnState.getValue(RopeBlock.HORIZONTAL_FACING) : Direction.NORTH;
        BlockPos.MutableBlockPos cursor = columnPos.mutable();
        int minY = level.getMinBuildHeight();
        while (cursor.getY() - 1 >= minY && level.getBlockState(cursor.below()).is(rope)) {
            cursor.move(Direction.DOWN);
        }
        return segment(rope, level, config, cursor.below(), Direction.DOWN, fenceAnchored, facing);
    }

    @Nullable
    private static Resolved segment(RopeBlock rope, Level level, GameplayConfigSnapshot config, BlockPos target,
                                    Direction supportFace, boolean fenceAnchored, Direction facing) {
        if (!rope.isWithinPlaceableBounds(level, target) || !rope.canReplaceWithRope(level, target, config)) {
            return null;
        }
        return new Resolved(Kind.SEGMENT, target, target, supportFace, fenceAnchored, facing);
    }

    /**
     * Whether this player may actually change the resolved target. Checked once after resolution and
     * again immediately before mutation, because the authorization answer can change in between.
     */
    public static boolean isAuthorized(Level level, Player player, ItemStack stack, Resolved resolved) {
        BlockPos target = resolved.target();
        if (player.isSpectator()) {
            return false;
        }
        if (!level.isInWorldBounds(target) || !level.isLoaded(target)
                || !level.getWorldBorder().isWithinBounds(target)) {
            return false;
        }
        if (level instanceof ServerLevel serverLevel && !serverLevel.mayInteract(player, target)) {
            return false;
        }
        // Build/adventure semantics against the real supporting face, not the clicked one.
        return player.mayUseItemAt(resolved.authorizePos(), resolved.supportFace(), stack);
    }

    /** Mark {@code state} at {@code pos} as awaiting its placement sound, replacing any earlier marker. */
    static void armPlacementSound(Level level, BlockPos pos, BlockState state) {
        pendingSound = new PendingSound(level.dimension(), pos.immutable(), state, level.getGameTime());
    }

    static void clearPlacementSound() {
        pendingSound = null;
    }

    /**
     * Consume the marker if it was armed for exactly this placement in this tick. A marker from an
     * earlier tick is discarded on sight: its transaction has long since ended.
     */
    static boolean consumePlacementSound(Level level, BlockPos pos, BlockState state) {
        PendingSound pending = pendingSound;
        if (pending == null) {
            return false;
        }
        if (pending.gameTime() != level.getGameTime()) {
            pendingSound = null;
            return false;
        }
        if (!pending.dimension().equals(level.dimension()) || !pending.pos().equals(pos) || !pending.state().equals(state)) {
            return false;
        }
        pendingSound = null;
        return true;
    }

    /** Visible for tests: whether a placement sound is still waiting for its commit. */
    public static boolean hasPendingPlacementSound() {
        return pendingSound != null;
    }

    /**
     * Runs after every other listener, including ones that cancel: a cancelled placement is restored by
     * NeoForge and never reaches {@code onPlace}, so its marker is dropped here.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onPlacementSettled(BlockEvent.EntityPlaceEvent event) {
        PendingSound pending = pendingSound;
        if (pending != null && event.isCanceled() && pending.pos().equals(event.getPos())
                && event.getLevel() instanceof Level level && pending.dimension().equals(level.dimension())) {
            pendingSound = null;
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        pendingSound = null;
    }
}
