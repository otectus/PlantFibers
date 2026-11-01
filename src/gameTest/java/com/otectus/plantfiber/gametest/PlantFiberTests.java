package com.otectus.plantfiber.gametest;

import com.mojang.authlib.GameProfile;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Shared GameTest plumbing: the template name, config overrides scoped to a batch, real item-use calls
 * (through {@link ItemStack#useOn}, i.e. NeoForge's placement transaction) and drop counting.
 *
 * <p>Config overrides replace the whole local snapshot. Tests in one batch run concurrently, so every
 * batch that needs non-default settings installs them in its {@code @BeforeBatch} and restores them in
 * its {@code @AfterBatch}; batches themselves run one after another.
 */
public final class PlantFiberTests {
    /** 9x9x9: a stone floor at template y=0, which is relative y=1 in a test. Build from y=2 upward. */
    public static final String TEMPLATE = "platform";
    public static final int FLOOR_Y = 1;

    private PlantFiberTests() {
    }

    // --- Config ---

    public static void useConfig(Consumer<MutableConfig> changes) {
        MutableConfig config = new MutableConfig(GameplayConfigSnapshot.DEFAULTS);
        changes.accept(config);
        EffectivePlantFiberConfig.publishLocal(config.toSnapshot());
    }

    public static void useDefaults() {
        EffectivePlantFiberConfig.publishLocal(GameplayConfigSnapshot.DEFAULTS);
    }

    /** Back to this installation's file (the GameTest server's defaults) after a batch. */
    public static void restoreConfig() {
        if (!EffectivePlantFiberConfig.refreshLocalFromSpec()) {
            useDefaults();
        }
    }

    public static GameplayConfigSnapshot config(Consumer<MutableConfig> changes) {
        MutableConfig config = new MutableConfig(GameplayConfigSnapshot.DEFAULTS);
        changes.accept(config);
        return config.toSnapshot();
    }

    // --- Players and item use ---

    public static FakePlayer player(GameTestHelper helper, GameType mode) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "plantfiber_test"));
        player.setGameMode(mode);
        return player;
    }

    /**
     * Use the stack in the player's main hand on the face of a block, exactly as a client click arrives:
     * through {@link ItemStack#useOn}, so NeoForge captures snapshots and fires placement events.
     */
    public static InteractionResult useOn(GameTestHelper helper, Player player, ItemStack stack,
                                          BlockPos relativeClicked, Direction face) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos clicked = helper.absolutePos(relativeClicked);
        Vec3 hit = Vec3.atCenterOf(clicked).add(face.getStepX() * 0.5D, face.getStepY() * 0.5D, face.getStepZ() * 0.5D);
        UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, clicked, false));
        return player.getItemInHand(InteractionHand.MAIN_HAND).useOn(context);
    }

    // --- Drops ---

    public static int droppedCount(GameTestHelper helper, Item item) {
        AABB area = helper.getBounds().inflate(2.0D);
        int total = 0;
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, entity -> entity.getItem().is(item));
        for (ItemEntity drop : drops) {
            total += drop.getItem().getCount();
        }
        return total;
    }

    public static void discardDrops(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2.0D)).forEach(ItemEntity::discard);
    }

    /** A mutable mirror of {@link GameplayConfigSnapshot} for building test configurations. */
    public static final class MutableConfig {
        public boolean enablePlantFiberDrops;
        public double plantFiberDropChance;
        public boolean enableBandage;
        public int bandageRegenDurationTicks;
        public int bandageRegenAmplifier;
        public int bandageCooldownTicks;
        public boolean enablePlaster;
        public int plasterRegenDurationTicks;
        public int plasterRegenAmplifier;
        public int plasterCooldownTicks;
        public boolean enableGrassBed;
        public boolean enableGrassArmor;
        public double grassArmorDurabilityMultiplier;
        public boolean enablePlantMeshPaperRecipe;
        public boolean enableReinforcedFibers;
        public boolean enableRope;
        public boolean enableFenceRopeAnchors;
        public boolean ropeBreaksWhenUnsupported;
        public boolean unsupportedRopeDropsItems;
        public boolean ropeCanBeWaterlogged;
        public boolean ropeCanReplacePlants;

        MutableConfig(GameplayConfigSnapshot from) {
            enablePlantFiberDrops = from.enablePlantFiberDrops();
            plantFiberDropChance = from.plantFiberDropChance();
            enableBandage = from.enableBandage();
            bandageRegenDurationTicks = from.bandageRegenDurationTicks();
            bandageRegenAmplifier = from.bandageRegenAmplifier();
            bandageCooldownTicks = from.bandageCooldownTicks();
            enablePlaster = from.enablePlaster();
            plasterRegenDurationTicks = from.plasterRegenDurationTicks();
            plasterRegenAmplifier = from.plasterRegenAmplifier();
            plasterCooldownTicks = from.plasterCooldownTicks();
            enableGrassBed = from.enableGrassBed();
            enableGrassArmor = from.enableGrassArmor();
            grassArmorDurabilityMultiplier = from.grassArmorDurabilityMultiplier();
            enablePlantMeshPaperRecipe = from.enablePlantMeshPaperRecipe();
            enableReinforcedFibers = from.enableReinforcedFibers();
            enableRope = from.enableRope();
            enableFenceRopeAnchors = from.enableFenceRopeAnchors();
            ropeBreaksWhenUnsupported = from.ropeBreaksWhenUnsupported();
            unsupportedRopeDropsItems = from.unsupportedRopeDropsItems();
            ropeCanBeWaterlogged = from.ropeCanBeWaterlogged();
            ropeCanReplacePlants = from.ropeCanReplacePlants();
        }

        GameplayConfigSnapshot toSnapshot() {
            return new GameplayConfigSnapshot(enablePlantFiberDrops, plantFiberDropChance,
                    enableBandage, bandageRegenDurationTicks, bandageRegenAmplifier, bandageCooldownTicks,
                    enablePlaster, plasterRegenDurationTicks, plasterRegenAmplifier, plasterCooldownTicks,
                    enableGrassBed, enableGrassArmor, grassArmorDurabilityMultiplier,
                    enablePlantMeshPaperRecipe, enableReinforcedFibers,
                    enableRope, enableFenceRopeAnchors, ropeBreaksWhenUnsupported, unsupportedRopeDropsItems,
                    ropeCanBeWaterlogged, ropeCanReplacePlants);
        }
    }
}
