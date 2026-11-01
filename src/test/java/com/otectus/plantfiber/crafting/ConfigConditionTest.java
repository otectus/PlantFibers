package com.otectus.plantfiber.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import org.junit.jupiter.api.Test;

class ConfigConditionTest {
    private static DataResult<ConfigCondition> decode(String json) {
        JsonElement element = JsonParser.parseString(json);
        return ConfigCondition.CODEC.codec().parse(JsonOps.INSTANCE, element);
    }

    @Test
    void acceptsExactlyTheThreeRecipeFlags() {
        assertEquals(3, ConfigCondition.Flag.values().length);
        for (ConfigCondition.Flag flag : ConfigCondition.Flag.values()) {
            assertEquals(new ConfigCondition(flag), decode("{\"flag\":\"" + flag.flagName() + "\"}").getOrThrow());
            JsonElement encoded = ConfigCondition.CODEC.codec().encodeStart(JsonOps.INSTANCE, new ConfigCondition(flag)).getOrThrow();
            assertEquals(flag.flagName(), encoded.getAsJsonObject().get("flag").getAsString(), "the flag field keeps its name");
        }
    }

    @Test
    void unknownFlagsFailWithTheOffendingAndAcceptedNames() {
        DataResult<ConfigCondition> typo = decode("{\"flag\":\"enableRpoe\"}");
        assertTrue(typo.error().isPresent(), "a typo must not decode");
        String message = typo.error().get().message();
        assertTrue(message.contains("'enableRpoe'"), message);
        assertTrue(message.contains("enableRope, enableReinforcedFibers, enablePlantMeshPaperRecipe"), message);
        assertTrue(decode("{\"flag\":\"enableBandage\"}").error().isPresent(), "non-recipe flags are not accepted");
        assertTrue(decode("{}").error().isPresent(), "the flag is required");
    }

    @Test
    void eachFlagReadsItsOwnSetting() {
        GameplayConfigSnapshot d = GameplayConfigSnapshot.DEFAULTS;
        GameplayConfigSnapshot ropeOff = new GameplayConfigSnapshot(d.enablePlantFiberDrops(), d.plantFiberDropChance(),
                d.enableBandage(), d.bandageRegenDurationTicks(), d.bandageRegenAmplifier(), d.bandageCooldownTicks(),
                d.enablePlaster(), d.plasterRegenDurationTicks(), d.plasterRegenAmplifier(), d.plasterCooldownTicks(),
                d.enableGrassBed(), d.enableGrassArmor(), d.grassArmorDurabilityMultiplier(),
                true, false, false, d.enableFenceRopeAnchors(), d.ropeBreaksWhenUnsupported(),
                d.unsupportedRopeDropsItems(), d.ropeCanBeWaterlogged(), d.ropeCanReplacePlants());
        assertTrue(ConfigCondition.Flag.ENABLE_PLANT_MESH_PAPER_RECIPE.isEnabled(ropeOff));
        assertTrue(!ConfigCondition.Flag.ENABLE_REINFORCED_FIBERS.isEnabled(ropeOff));
        assertTrue(!ConfigCondition.Flag.ENABLE_ROPE.isEnabled(ropeOff));
    }
}
