package com.otectus.plantfiber.item;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

class GrassArmorDurabilityTest {
    private static final ArmorItem.Type[] PIECES = {
            ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};

    private static int[] maxima(double multiplier) {
        return Arrays.stream(PIECES)
                .mapToInt(type -> GrassArmorItem.scaledMaxDamage(type.getDurability(GrassArmorItem.LEATHER_DURABILITY_FACTOR), multiplier))
                .toArray();
    }

    @Test
    void baselinesAreLeather() {
        assertArrayEquals(new int[]{55, 80, 75, 65}, maxima(1.0d));
    }

    @Test
    void multiplierIsAppliedOnceAndRoundedDown() {
        assertArrayEquals(new int[]{27, 40, 37, 32}, maxima(0.5d));
        assertArrayEquals(new int[]{5, 8, 7, 6}, maxima(0.1d));
    }

    @Test
    void neverBelowOneAndNonDamageableStaysSo() {
        assertEquals(1, GrassArmorItem.scaledMaxDamage(3, 0.1d));
        assertEquals(0, GrassArmorItem.scaledMaxDamage(0, 0.5d));
    }
}
