package com.otectus.plantfiber.config;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.StreamCodec;

/**
 * An immutable, validated copy of every gameplay setting in {@code plantfiber-common.toml}.
 *
 * <p>Gameplay code never reads {@link PlantFiberConfig} directly: it reads one of these, obtained from
 * {@link EffectivePlantFiberConfig}, so a single operation always sees one complete generation of the
 * settings. The compact constructor enforces the same bounds the config spec declares, so an instance
 * that exists is always in range, whether it came from the file, the defaults or the network.
 */
public record GameplayConfigSnapshot(
        boolean enablePlantFiberDrops,
        double plantFiberDropChance,
        boolean enableBandage,
        int bandageRegenDurationTicks,
        int bandageRegenAmplifier,
        int bandageCooldownTicks,
        boolean enablePlaster,
        int plasterRegenDurationTicks,
        int plasterRegenAmplifier,
        int plasterCooldownTicks,
        boolean enableGrassBed,
        boolean enableGrassArmor,
        double grassArmorDurabilityMultiplier,
        boolean enablePlantMeshPaperRecipe,
        boolean enableReinforcedFibers,
        boolean enableRope,
        boolean enableFenceRopeAnchors,
        boolean ropeBreaksWhenUnsupported,
        boolean unsupportedRopeDropsItems,
        boolean ropeCanBeWaterlogged,
        boolean ropeCanReplacePlants) {

    public static final double MIN_DROP_CHANCE = 0.0d;
    public static final double MAX_DROP_CHANCE = 1.0d;
    public static final int MIN_TICKS = 0;
    public static final int MAX_TICKS = 20 * 60;
    public static final int MIN_AMPLIFIER = 0;
    public static final int MAX_AMPLIFIER = 4;
    public static final double MIN_ARMOR_DURABILITY_MULTIPLIER = 0.1d;
    public static final double MAX_ARMOR_DURABILITY_MULTIPLIER = 1.0d;

    /** The declared default of every setting; also what applies before the config file has loaded. */
    public static final GameplayConfigSnapshot DEFAULTS = new GameplayConfigSnapshot(
            true, 0.25d,
            true, 120, 0, 120,
            true, 160, 1, 200,
            true, true, 0.5d,
            true, true,
            true, true, true, true, false, true);

    // Bit positions of the boolean settings in the wire format. Append only; never reorder.
    private static final int FLAG_PLANT_FIBER_DROPS = 0;
    private static final int FLAG_BANDAGE = 1;
    private static final int FLAG_PLASTER = 2;
    private static final int FLAG_GRASS_BED = 3;
    private static final int FLAG_GRASS_ARMOR = 4;
    private static final int FLAG_PLANT_MESH_PAPER_RECIPE = 5;
    private static final int FLAG_REINFORCED_FIBERS = 6;
    private static final int FLAG_ROPE = 7;
    private static final int FLAG_FENCE_ROPE_ANCHORS = 8;
    private static final int FLAG_ROPE_BREAKS_WHEN_UNSUPPORTED = 9;
    private static final int FLAG_UNSUPPORTED_ROPE_DROPS_ITEMS = 10;
    private static final int FLAG_ROPE_CAN_BE_WATERLOGGED = 11;
    private static final int FLAG_ROPE_CAN_REPLACE_PLANTS = 12;
    private static final int KNOWN_FLAGS = (1 << 13) - 1;

    /**
     * Fixed-size wire format: one flag word for the 13 booleans, six bounded var-ints and two doubles.
     * Decoding validates every field and rejects the payload rather than repairing it.
     */
    public static final StreamCodec<ByteBuf, GameplayConfigSnapshot> STREAM_CODEC =
            StreamCodec.of(GameplayConfigSnapshot::write, GameplayConfigSnapshot::read);

    public GameplayConfigSnapshot {
        requireInRange("plantFiberDropChance", plantFiberDropChance, MIN_DROP_CHANCE, MAX_DROP_CHANCE);
        requireInRange("bandageRegenDurationTicks", bandageRegenDurationTicks, MIN_TICKS, MAX_TICKS);
        requireInRange("bandageRegenAmplifier", bandageRegenAmplifier, MIN_AMPLIFIER, MAX_AMPLIFIER);
        requireInRange("bandageCooldownTicks", bandageCooldownTicks, MIN_TICKS, MAX_TICKS);
        requireInRange("plasterRegenDurationTicks", plasterRegenDurationTicks, MIN_TICKS, MAX_TICKS);
        requireInRange("plasterRegenAmplifier", plasterRegenAmplifier, MIN_AMPLIFIER, MAX_AMPLIFIER);
        requireInRange("plasterCooldownTicks", plasterCooldownTicks, MIN_TICKS, MAX_TICKS);
        requireInRange("grassArmorDurabilityMultiplier", grassArmorDurabilityMultiplier,
                MIN_ARMOR_DURABILITY_MULTIPLIER, MAX_ARMOR_DURABILITY_MULTIPLIER);
    }

    private static void requireInRange(String name, double value, double min, double max) {
        if (!Double.isFinite(value) || value < min || value > max) {
            throw new IllegalArgumentException(name + " must be a finite value in [" + min + ", " + max + "], got " + value);
        }
    }

    private static void requireInRange(String name, int value, int min, int max) {
        if (value < min || value > max) {
            throw new IllegalArgumentException(name + " must be in [" + min + ", " + max + "], got " + value);
        }
    }

    private static void write(ByteBuf buffer, GameplayConfigSnapshot snapshot) {
        int flags = 0;
        flags |= bit(snapshot.enablePlantFiberDrops, FLAG_PLANT_FIBER_DROPS);
        flags |= bit(snapshot.enableBandage, FLAG_BANDAGE);
        flags |= bit(snapshot.enablePlaster, FLAG_PLASTER);
        flags |= bit(snapshot.enableGrassBed, FLAG_GRASS_BED);
        flags |= bit(snapshot.enableGrassArmor, FLAG_GRASS_ARMOR);
        flags |= bit(snapshot.enablePlantMeshPaperRecipe, FLAG_PLANT_MESH_PAPER_RECIPE);
        flags |= bit(snapshot.enableReinforcedFibers, FLAG_REINFORCED_FIBERS);
        flags |= bit(snapshot.enableRope, FLAG_ROPE);
        flags |= bit(snapshot.enableFenceRopeAnchors, FLAG_FENCE_ROPE_ANCHORS);
        flags |= bit(snapshot.ropeBreaksWhenUnsupported, FLAG_ROPE_BREAKS_WHEN_UNSUPPORTED);
        flags |= bit(snapshot.unsupportedRopeDropsItems, FLAG_UNSUPPORTED_ROPE_DROPS_ITEMS);
        flags |= bit(snapshot.ropeCanBeWaterlogged, FLAG_ROPE_CAN_BE_WATERLOGGED);
        flags |= bit(snapshot.ropeCanReplacePlants, FLAG_ROPE_CAN_REPLACE_PLANTS);
        buffer.writeShort(flags);
        buffer.writeDouble(snapshot.plantFiberDropChance);
        VarInt.write(buffer, snapshot.bandageRegenDurationTicks);
        VarInt.write(buffer, snapshot.bandageRegenAmplifier);
        VarInt.write(buffer, snapshot.bandageCooldownTicks);
        VarInt.write(buffer, snapshot.plasterRegenDurationTicks);
        VarInt.write(buffer, snapshot.plasterRegenAmplifier);
        VarInt.write(buffer, snapshot.plasterCooldownTicks);
        buffer.writeDouble(snapshot.grassArmorDurabilityMultiplier);
    }

    private static GameplayConfigSnapshot read(ByteBuf buffer) {
        int flags = buffer.readUnsignedShort();
        if ((flags & ~KNOWN_FLAGS) != 0) {
            throw new DecoderException("Plant Fiber gameplay config carries unknown flag bits: 0x" + Integer.toHexString(flags));
        }
        double dropChance = buffer.readDouble();
        int bandageDuration = VarInt.read(buffer);
        int bandageAmplifier = VarInt.read(buffer);
        int bandageCooldown = VarInt.read(buffer);
        int plasterDuration = VarInt.read(buffer);
        int plasterAmplifier = VarInt.read(buffer);
        int plasterCooldown = VarInt.read(buffer);
        double armorMultiplier = buffer.readDouble();
        try {
            return new GameplayConfigSnapshot(
                    has(flags, FLAG_PLANT_FIBER_DROPS), dropChance,
                    has(flags, FLAG_BANDAGE), bandageDuration, bandageAmplifier, bandageCooldown,
                    has(flags, FLAG_PLASTER), plasterDuration, plasterAmplifier, plasterCooldown,
                    has(flags, FLAG_GRASS_BED), has(flags, FLAG_GRASS_ARMOR), armorMultiplier,
                    has(flags, FLAG_PLANT_MESH_PAPER_RECIPE), has(flags, FLAG_REINFORCED_FIBERS),
                    has(flags, FLAG_ROPE), has(flags, FLAG_FENCE_ROPE_ANCHORS),
                    has(flags, FLAG_ROPE_BREAKS_WHEN_UNSUPPORTED), has(flags, FLAG_UNSUPPORTED_ROPE_DROPS_ITEMS),
                    has(flags, FLAG_ROPE_CAN_BE_WATERLOGGED), has(flags, FLAG_ROPE_CAN_REPLACE_PLANTS));
        } catch (IllegalArgumentException e) {
            throw new DecoderException("Invalid Plant Fiber gameplay config: " + e.getMessage(), e);
        }
    }

    private static int bit(boolean value, int position) {
        return value ? 1 << position : 0;
    }

    private static boolean has(int flags, int position) {
        return (flags & (1 << position)) != 0;
    }
}
