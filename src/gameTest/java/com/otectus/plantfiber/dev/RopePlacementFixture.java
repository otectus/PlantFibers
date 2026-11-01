package com.otectus.plantfiber.dev;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.entity.RopeKnotEntity;
import com.otectus.plantfiber.registry.ModItems;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Development-only verification fixture for rope and bed placement. It lives in the {@code gameTest}
 * source set, which is on the development run classpaths only and never packaged; it additionally does
 * nothing in a production environment. No main-source class references it.
 *
 * <p>Manual runs are driven by system properties, as in the Forge edition:
 * <ul>
 *   <li>{@code -Dplantfiber.dev.cancelPlaceAt=x,y,z} — cancel the placement event at exactly that
 *       block, so a single target in a column can be denied while its neighbours succeed.</li>
 *   <li>{@code -Dplantfiber.dev.cancelKnots=true} — cancel rope-knot entity insertion, exercising
 *       mutation failure separately from block-placement cancellation.</li>
 * </ul>
 * GameTests drive the same denials programmatically ({@link #denyPlacementAt}, {@link #denyKnotAt}) and
 * read the accepted-outcome accounting: placement events and rope placement sounds per position.
 * Every placement event is logged with the replaced block and the player's rope count.
 */
@EventBusSubscriber(modid = PlantFiberMod.MODID)
public final class RopePlacementFixture {
    private static final String CANCEL_PLACE_AT = "plantfiber.dev.cancelPlaceAt";
    private static final String CANCEL_KNOTS = "plantfiber.dev.cancelKnots";

    private static final Set<BlockPos> DENIED_PLACEMENTS = new HashSet<>();
    private static final Set<BlockPos> DENIED_KNOTS = new HashSet<>();
    private static final Map<BlockPos, Integer> PLACEMENT_EVENTS = new HashMap<>();
    private static final Map<BlockPos, Integer> ROPE_PLACE_SOUNDS = new HashMap<>();
    private static final Map<Item, Integer> ITEM_SPAWNS = new HashMap<>();
    private static int placementEvents;

    private RopePlacementFixture() {
    }

    // --- Programmatic control for GameTests (server thread only) ---

    public static void denyPlacementAt(BlockPos pos) {
        DENIED_PLACEMENTS.add(pos.immutable());
    }

    public static void denyKnotAt(BlockPos fencePos) {
        DENIED_KNOTS.add(fencePos.immutable());
    }

    /** Forget every denial and counter recorded for these positions. */
    public static void reset(BlockPos... positions) {
        for (BlockPos pos : positions) {
            DENIED_PLACEMENTS.remove(pos);
            DENIED_KNOTS.remove(pos);
            PLACEMENT_EVENTS.remove(pos);
            ROPE_PLACE_SOUNDS.remove(pos);
        }
    }

    public static int placementEventsAt(BlockPos pos) {
        return PLACEMENT_EVENTS.getOrDefault(pos, 0);
    }

    public static int ropePlaceSoundsAt(BlockPos pos) {
        return ROPE_PLACE_SOUNDS.getOrDefault(pos, 0);
    }

    /** Item entities of {@code item} that entered any level since the last {@link #resetItemSpawns}. */
    public static int itemSpawns(Item item) {
        return ITEM_SPAWNS.getOrDefault(item, 0);
    }

    public static void resetItemSpawns(Item item) {
        ITEM_SPAWNS.remove(item);
    }

    // --- Event hooks ---

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (FMLEnvironment.production) {
            return;
        }
        placementEvents++;
        boolean deny = false;
        for (BlockSnapshot snapshot : snapshotsOf(event)) {
            BlockPos pos = snapshot.getPos();
            PLACEMENT_EVENTS.merge(pos, 1, Integer::sum);
            PlantFiberMod.LOGGER.info("[dev fixture] placement #{} at {}: {} -> {} (rope in inventory: {})",
                    placementEvents, pos, snapshot.getState(), snapshot.getCurrentState(),
                    ropeCount(event.getEntity() instanceof Player player ? player : null));
            deny |= DENIED_PLACEMENTS.contains(pos) || pos.equals(cancelTarget());
        }
        if (deny) {
            PlantFiberMod.LOGGER.info("[dev fixture] cancelling placement at {}", event.getPos());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (FMLEnvironment.production || event.loadedFromDisk()) {
            return;
        }
        if (event.getEntity() instanceof ItemEntity drop && !event.getLevel().isClientSide()) {
            ITEM_SPAWNS.merge(drop.getItem().getItem(), drop.getItem().getCount(), Integer::sum);
        }
        if (!(event.getEntity() instanceof RopeKnotEntity knot)) {
            return;
        }
        if (Boolean.getBoolean(CANCEL_KNOTS) || DENIED_KNOTS.contains(knot.getPos())) {
            PlantFiberMod.LOGGER.info("[dev fixture] cancelling rope knot insertion at {}", knot.getPos());
            event.setCanceled(true);
        }
    }

    /** Counts the rope placement sound RopeBlock#onPlace plays once a placement is committed. */
    @SubscribeEvent
    public static void onSound(PlayLevelSoundEvent.AtPosition event) {
        if (FMLEnvironment.production || event.getLevel().isClientSide() || event.getSound() == null) {
            return;
        }
        if (event.getSound().value() == SoundType.VINE.getPlaceSound()) {
            ROPE_PLACE_SOUNDS.merge(BlockPos.containing(event.getPosition()), 1, Integer::sum);
        }
    }

    private static Iterable<BlockSnapshot> snapshotsOf(BlockEvent.EntityPlaceEvent event) {
        if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
            return multi.getReplacedBlockSnapshots();
        }
        return java.util.List.of(event.getBlockSnapshot());
    }

    private static int ropeCount(@Nullable Player player) {
        return player == null ? -1 : player.getInventory().countItem(ModItems.ROPE_ITEM.get());
    }

    @Nullable
    private static BlockPos cancelTarget() {
        String value = System.getProperty(CANCEL_PLACE_AT);
        if (value == null) {
            return null;
        }
        String[] parts = value.split(",");
        if (parts.length != 3) {
            return null;
        }
        try {
            return new BlockPos(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()),
                    Integer.parseInt(parts[2].trim()));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
