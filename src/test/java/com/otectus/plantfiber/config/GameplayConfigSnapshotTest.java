package com.otectus.plantfiber.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.VarInt;
import org.junit.jupiter.api.Test;

class GameplayConfigSnapshotTest {
    private static GameplayConfigSnapshot roundTrip(GameplayConfigSnapshot snapshot) {
        ByteBuf buffer = Unpooled.buffer();
        GameplayConfigSnapshot.STREAM_CODEC.encode(buffer, snapshot);
        GameplayConfigSnapshot decoded = GameplayConfigSnapshot.STREAM_CODEC.decode(buffer);
        assertEquals(0, buffer.readableBytes(), "the payload is consumed exactly");
        return decoded;
    }

    private static GameplayConfigSnapshot everyFlagFlipped() {
        GameplayConfigSnapshot d = GameplayConfigSnapshot.DEFAULTS;
        return new GameplayConfigSnapshot(!d.enablePlantFiberDrops(), 1.0d,
                !d.enableBandage(), 0, 4, 1200,
                !d.enablePlaster(), 1200, 0, 0,
                !d.enableGrassBed(), !d.enableGrassArmor(), 0.1d,
                !d.enablePlantMeshPaperRecipe(), !d.enableReinforcedFibers(),
                !d.enableRope(), !d.enableFenceRopeAnchors(), !d.ropeBreaksWhenUnsupported(),
                !d.unsupportedRopeDropsItems(), !d.ropeCanBeWaterlogged(), !d.ropeCanReplacePlants());
    }

    @Test
    void defaultsMatchTheForgeEdition() {
        GameplayConfigSnapshot d = GameplayConfigSnapshot.DEFAULTS;
        assertTrue(d.enablePlantFiberDrops());
        assertEquals(0.25d, d.plantFiberDropChance());
        assertEquals(120, d.bandageRegenDurationTicks());
        assertEquals(0, d.bandageRegenAmplifier());
        assertEquals(120, d.bandageCooldownTicks());
        assertEquals(160, d.plasterRegenDurationTicks());
        assertEquals(1, d.plasterRegenAmplifier());
        assertEquals(200, d.plasterCooldownTicks());
        assertEquals(0.5d, d.grassArmorDurabilityMultiplier());
        assertTrue(d.enableRope() && d.enableFenceRopeAnchors() && d.ropeBreaksWhenUnsupported()
                && d.unsupportedRopeDropsItems() && d.ropeCanReplacePlants());
        assertTrue(!d.ropeCanBeWaterlogged());
    }

    @Test
    void wireFormatRoundTripsEveryField() {
        assertEquals(GameplayConfigSnapshot.DEFAULTS, roundTrip(GameplayConfigSnapshot.DEFAULTS));
        GameplayConfigSnapshot flipped = everyFlagFlipped();
        assertEquals(flipped, roundTrip(flipped));
    }

    @Test
    void constructionEnforcesTheSpecBounds() {
        GameplayConfigSnapshot d = GameplayConfigSnapshot.DEFAULTS;
        assertThrows(IllegalArgumentException.class, () -> new GameplayConfigSnapshot(true, Double.NaN,
                true, 120, 0, 120, true, 160, 1, 200, true, true, 0.5d, true, true, true, true, true, true, false, true));
        assertThrows(IllegalArgumentException.class, () -> new GameplayConfigSnapshot(true, 1.5d,
                true, 120, 0, 120, true, 160, 1, 200, true, true, 0.5d, true, true, true, true, true, true, false, true));
        assertThrows(IllegalArgumentException.class, () -> new GameplayConfigSnapshot(true, 0.25d,
                true, 1201, 0, 120, true, 160, 1, 200, true, true, 0.5d, true, true, true, true, true, true, false, true));
        assertThrows(IllegalArgumentException.class, () -> new GameplayConfigSnapshot(true, 0.25d,
                true, 120, 5, 120, true, 160, 1, 200, true, true, 0.5d, true, true, true, true, true, true, false, true));
        assertThrows(IllegalArgumentException.class, () -> new GameplayConfigSnapshot(true, 0.25d,
                true, 120, 0, 120, true, 160, 1, 200, true, true, 0.09d, true, true, true, true, true, true, false, true));
        assertThrows(IllegalArgumentException.class, () -> new GameplayConfigSnapshot(true, 0.25d,
                true, 120, 0, 120, true, 160, 1, 200, true, true, Double.POSITIVE_INFINITY, true, true, true, true, true, true, false, true));
        assertEquals(d, new GameplayConfigSnapshot(d.enablePlantFiberDrops(), d.plantFiberDropChance(), d.enableBandage(),
                d.bandageRegenDurationTicks(), d.bandageRegenAmplifier(), d.bandageCooldownTicks(), d.enablePlaster(),
                d.plasterRegenDurationTicks(), d.plasterRegenAmplifier(), d.plasterCooldownTicks(), d.enableGrassBed(),
                d.enableGrassArmor(), d.grassArmorDurabilityMultiplier(), d.enablePlantMeshPaperRecipe(),
                d.enableReinforcedFibers(), d.enableRope(), d.enableFenceRopeAnchors(), d.ropeBreaksWhenUnsupported(),
                d.unsupportedRopeDropsItems(), d.ropeCanBeWaterlogged(), d.ropeCanReplacePlants()));
    }

    /** Hand-built payloads: flags word, chance, six var-ints, multiplier. */
    private static ByteBuf payload(int flags, double chance, int[] ints, double multiplier) {
        ByteBuf buffer = Unpooled.buffer();
        buffer.writeShort(flags);
        buffer.writeDouble(chance);
        for (int value : ints) {
            VarInt.write(buffer, value);
        }
        buffer.writeDouble(multiplier);
        return buffer;
    }

    @Test
    void decodingRejectsInvalidPayloads() {
        int[] ints = {120, 0, 120, 160, 1, 200};
        assertEquals(GameplayConfigSnapshot.DEFAULTS.plantFiberDropChance(),
                GameplayConfigSnapshot.STREAM_CODEC.decode(payload(0x1FFF & ~(1 << 11), 0.25d, ints, 0.5d)).plantFiberDropChance());
        assertThrows(DecoderException.class, () -> GameplayConfigSnapshot.STREAM_CODEC.decode(payload(1 << 13, 0.25d, ints, 0.5d)),
                "unknown flag bits");
        assertThrows(DecoderException.class, () -> GameplayConfigSnapshot.STREAM_CODEC.decode(payload(0, Double.NaN, ints, 0.5d)),
                "non-finite chance");
        assertThrows(DecoderException.class, () -> GameplayConfigSnapshot.STREAM_CODEC.decode(payload(0, 0.25d, ints, 2.0d)),
                "multiplier out of range");
        assertThrows(DecoderException.class, () -> GameplayConfigSnapshot.STREAM_CODEC.decode(payload(0, 0.25d,
                new int[]{-1, 0, 120, 160, 1, 200}, 0.5d)), "negative duration");
        assertThrows(DecoderException.class, () -> GameplayConfigSnapshot.STREAM_CODEC.decode(payload(0, 0.25d,
                new int[]{120, 0, 120, 160, 9, 200}, 0.5d)), "amplifier out of range");
    }
}
