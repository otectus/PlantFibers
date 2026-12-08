package com.otectus.plantfiber.entity;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.block.RopeBlock;
import com.otectus.plantfiber.block.RopePlacement;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import com.otectus.plantfiber.registry.ModBlocks;
import com.otectus.plantfiber.registry.ModEntities;
import com.otectus.plantfiber.registry.ModItems;
import com.otectus.plantfiber.registry.ModTags;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A small rope knot tied around a fence post. It is anchored at the fence's block position (the
 * fence block stays untouched, so any modded fence works) and renders the rope band around the
 * central post plus a side-exit strand toward {@link #getExitDirection()} — the direction in which
 * the hanging rope column begins. Modelled on the vanilla 1.21.1 leash knot ({@link BlockAttachedEntity}).
 *
 * <p>The hanging rope itself is still a normal {@link RopeBlock} column starting one cell outward;
 * this entity is the visual and the anchor's lifecycle owner. It survives only while a valid fence is
 * present. When it is genuinely destroyed (not unloaded, not moved between dimensions) the outward
 * segment it held is re-evaluated under the shared rope support policy.
 *
 * <p>Saved data is unchanged from the Forge edition: the inherited {@code TileX/TileY/TileZ} anchor and
 * the {@code ExitDir} byte (a 3D direction index, always horizontal).
 */
public class RopeKnotEntity extends BlockAttachedEntity {
    public static final String EXIT_DIRECTION_TAG = "ExitDir";
    /** Used whenever a missing or invalid exit direction has to be replaced. */
    public static final Direction FALLBACK_EXIT_DIRECTION = Direction.NORTH;

    private static final EntityDataAccessor<Direction> EXIT_DIRECTION =
            SynchedEntityData.defineId(RopeKnotEntity.class, EntityDataSerializers.DIRECTION);

    /** At most one rope refund per knot, whichever removal path runs first. */
    private boolean refunded;

    public RopeKnotEntity(EntityType<? extends RopeKnotEntity> type, Level level) {
        super(type, level);
    }

    public RopeKnotEntity(Level level, BlockPos pos, Direction exitDirection) {
        super(ModEntities.ROPE_KNOT.get(), level, pos);
        this.setExitDirection(exitDirection);
        this.recalculateBoundingBox();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(EXIT_DIRECTION, FALLBACK_EXIT_DIRECTION);
    }

    public Direction getExitDirection() {
        return this.entityData.get(EXIT_DIRECTION);
    }

    /** Only horizontal directions are meaningful (they become a horizontal block property); others fall back. */
    public void setExitDirection(@Nullable Direction direction) {
        this.entityData.set(EXIT_DIRECTION, sanitizeExitDirection(direction));
    }

    public static Direction sanitizeExitDirection(@Nullable Direction direction) {
        return direction != null && direction.getAxis().isHorizontal() ? direction : FALLBACK_EXIT_DIRECTION;
    }

    /** Centre the knot on the fence post. */
    @Override
    protected void recalculateBoundingBox() {
        if (this.pos == null) {
            return;
        }
        double x = this.pos.getX() + 0.5D;
        double y = this.pos.getY() + 0.5D;
        double z = this.pos.getZ() + 0.5D;
        this.setPosRaw(x, y, z);
        double w = 0.25D;
        this.setBoundingBox(new AABB(x - w, this.pos.getY() + 0.4375D, z - w, x + w, this.pos.getY() + 1.0D, z + w));
    }

    @Override
    public boolean survives() {
        return this.level().getBlockState(this.pos).is(ModTags.ROPE_FENCE_ANCHORS);
    }

    /**
     * Check support every tick (one block lookup) so removing the fence clears the knot promptly,
     * rather than at the vanilla 100-tick cadence. Static decoration: no physics tick needed.
     */
    @Override
    public void tick() {
        if (this.level().isClientSide) {
            return;
        }
        if (!this.survives()) {
            if (EffectivePlantFiberConfig.local().unsupportedRopeDropsItems()) {
                this.dropItem((Entity) null);
            }
            this.discard();
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        GameplayConfigSnapshot config = EffectivePlantFiberConfig.forLevel(this.level());
        if (held.is(ModItems.ROPE_ITEM.get())
                && config.enableRope()
                && config.enableFenceRopeAnchors()
                && ModBlocks.ROPE.get() instanceof RopeBlock rope) {
            if (this.level().isClientSide) {
                return RopePlacement.resolve(rope, this.level(), config, this.pos, this.getExitDirection()) != null
                        ? InteractionResult.SUCCESS
                        : InteractionResult.PASS;
            }
            // Route through the held stack's useOn so this shares the item route's NeoForge placement
            // transaction (snapshot capture, placement event, rollback) instead of mutating directly.
            return rope.extendFromKnot(this.pos, this.getExitDirection(), player, hand);
        }
        return InteractionResult.PASS;
    }

    /** Genuine destruction (broken, fence gone, killed) releases the rope; unloading and dimension changes do not. */
    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide && reason.shouldDestroy()) {
            releaseDependentRope();
        }
        super.remove(reason);
    }

    /**
     * Re-evaluate the outward top segment this knot held, under the same support policy block updates
     * use, with this knot's fence excluded: the fence block may still stand, but it no longer holds the
     * rope. Only the matching segment (rope, fence-hung, facing back at this fence) is touched, and only
     * when {@code ropeBreaksWhenUnsupported} is on. An independently supported segment stays; an
     * unsupported one breaks once (dropping per {@code unsupportedRopeDropsItems}) and the column below
     * then follows through its own scheduled checks. An unloaded segment is left for later, never loaded.
     */
    private void releaseDependentRope() {
        GameplayConfigSnapshot config = EffectivePlantFiberConfig.local();
        if (this.pos == null || !config.ropeBreaksWhenUnsupported()) {
            return;
        }
        Level level = this.level();
        Direction exit = this.getExitDirection();
        BlockPos ropePos = this.pos.relative(exit);
        if (!level.isLoaded(ropePos)) {
            return;
        }
        BlockState state = level.getBlockState(ropePos);
        if (state.getBlock() instanceof RopeBlock rope
                && state.getValue(RopeBlock.FENCE_ANCHORED)
                && state.getValue(RopeBlock.HORIZONTAL_FACING) == exit.getOpposite()
                && !rope.isSupported(state, level, ropePos, this.pos)) {
            level.destroyBlock(ropePos, config.unsupportedRopeDropsItems());
        }
    }

    @Override
    public void move(MoverType type, Vec3 pos) {
        if (!this.level().isClientSide && !this.isRemoved() && pos.lengthSqr() > 0.0D) {
            this.kill();
            if (EffectivePlantFiberConfig.local().unsupportedRopeDropsItems()) {
                this.dropItem((Entity) null);
            }
        }
    }

    @Override
    public void push(double x, double y, double z) {
        if (!this.level().isClientSide && !this.isRemoved() && x * x + y * y + z * z > 0.0D) {
            this.kill();
            if (EffectivePlantFiberConfig.local().unsupportedRopeDropsItems()) {
                this.dropItem((Entity) null);
            }
        }
    }

    @Override
    public void dropItem(@Nullable Entity breaker) {
        if (this.refunded) {
            return;
        }
        this.refunded = true;
        SoundType sound = SoundType.VINE;
        this.playSound(sound.getBreakSound(), (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        if (!this.level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
            return;
        }
        if (breaker instanceof Player player && player.getAbilities().instabuild) {
            return;
        }
        this.spawnAtLocation(new ItemStack(ModItems.ROPE_ITEM.get()), 0.0F);
    }

    public void playPlacementSound() {
        SoundType sound = SoundType.VINE;
        this.playSound(sound.getPlaceSound(), (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
    }

    // --- Structure transforms: the exit direction turns with the structure, like the rope it feeds. ---

    /**
     * Rotation applied by {@link #rotate} and not yet followed by {@link #mirror}. Structure placement
     * transforms blocks mirror-first but calls entities rotate-first, so {@link #mirror} uses this to
     * apply the mirror underneath the rotation and end on the same direction as the rope blocks.
     */
    private Rotation pendingRotation = Rotation.NONE;

    @Override
    public float rotate(Rotation rotation) {
        this.setExitDirection(rotation.rotate(this.getExitDirection()));
        this.pendingRotation = this.pendingRotation.getRotated(rotation);
        return super.rotate(rotation);
    }

    @Override
    public float mirror(Mirror mirror) {
        Rotation rotation = this.pendingRotation;
        Direction unrotated = inverse(rotation).rotate(this.getExitDirection());
        this.setExitDirection(rotation.rotate(mirror.mirror(unrotated)));
        this.pendingRotation = Rotation.NONE;
        return super.mirror(mirror);
    }

    private static Rotation inverse(Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> rotation;
        };
    }

    // --- Persistence ---

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte(EXIT_DIRECTION_TAG, (byte) this.getExitDirection().get3DDataValue());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setExitDirection(readExitDirection(tag, this.pos));
        this.recalculateBoundingBox();
    }

    /**
     * Decode {@code ExitDir}, accepting any numeric tag type. A missing, out-of-range or vertical value
     * is replaced by {@link #FALLBACK_EXIT_DIRECTION} (logged), and the next save writes that canonical
     * horizontal value back.
     */
    public static Direction readExitDirection(CompoundTag tag, @Nullable BlockPos at) {
        if (!tag.contains(EXIT_DIRECTION_TAG, Tag.TAG_ANY_NUMERIC)) {
            PlantFiberMod.LOGGER.warn("Rope knot at {} has no numeric {}; using {}", at, EXIT_DIRECTION_TAG, FALLBACK_EXIT_DIRECTION);
            return FALLBACK_EXIT_DIRECTION;
        }
        int raw = tag.getInt(EXIT_DIRECTION_TAG);
        if (raw < 0 || raw >= Direction.values().length || !Direction.from3DDataValue(raw).getAxis().isHorizontal()) {
            PlantFiberMod.LOGGER.warn("Rope knot at {} has invalid {} {}; using {}", at, EXIT_DIRECTION_TAG, raw, FALLBACK_EXIT_DIRECTION);
            return FALLBACK_EXIT_DIRECTION;
        }
        return Direction.from3DDataValue(raw);
    }

    /** The client rebuilds the anchor from this block position; the exit direction follows as synched data. */
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity entity) {
        return new ClientboundAddEntityPacket(this, 0, this.getPos());
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModItems.ROPE_ITEM.get());
    }
}
