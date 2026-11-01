package com.otectus.plantfiber.gametest;

import static com.otectus.plantfiber.gametest.PlantFiberTests.TEMPLATE;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import com.otectus.plantfiber.crafting.ConfigCondition;
import java.util.Optional;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The {@code plantfiber:config} data condition: strict decoding and the frozen recipe-load view. */
@GameTestHolder(PlantFiberMod.MODID)
@PrefixGameTestTemplate(false)
public final class ConfigGameTests {
    private static final String BATCH = "pf_recipe_view";

    private ConfigGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void before(ServerLevel level) {
        PlantFiberTests.useDefaults();
        EffectivePlantFiberConfig.beginRecipeLoad();
    }

    @AfterBatch(batch = BATCH)
    public static void after(ServerLevel level) {
        PlantFiberTests.restoreConfig();
        EffectivePlantFiberConfig.beginRecipeLoad();
    }

    private static DataResult<ICondition> decode(String json) {
        JsonElement element = JsonParser.parseString(json);
        return ICondition.CODEC.parse(JsonOps.INSTANCE, element);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void conditionDecodesOnlyTheThreeKnownFlags(GameTestHelper helper) {
        for (ConfigCondition.Flag flag : ConfigCondition.Flag.values()) {
            Optional<ICondition> decoded = decode("{\"type\":\"plantfiber:config\",\"flag\":\"" + flag.flagName() + "\"}").result();
            helper.assertTrue(decoded.isPresent() && decoded.get().equals(new ConfigCondition(flag)), "decodes " + flag.flagName());
        }
        DataResult<ICondition> typo = decode("{\"type\":\"plantfiber:config\",\"flag\":\"enableRpoe\"}");
        helper.assertTrue(typo.error().isPresent(), "an unknown flag must fail to decode");
        String message = typo.error().get().message();
        helper.assertTrue(message.contains("enableRpoe") && message.contains("enableRope")
                        && message.contains("enableReinforcedFibers") && message.contains("enablePlantMeshPaperRecipe"),
                "the error names the bad flag and the accepted ones: " + message);
        helper.assertTrue(decode("{\"type\":\"plantfiber:config\"}").error().isPresent(), "a missing flag must fail to decode");
        helper.succeed();
    }

    /** Conditions read one frozen generation per resource reload, never a half-updated or remote view. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void conditionsReadTheFrozenRecipeLoadView(GameTestHelper helper) {
        ConfigCondition rope = new ConfigCondition(ConfigCondition.Flag.ENABLE_ROPE);
        ConfigCondition paper = new ConfigCondition(ConfigCondition.Flag.ENABLE_PLANT_MESH_PAPER_RECIPE);
        ConfigCondition reinforced = new ConfigCondition(ConfigCondition.Flag.ENABLE_REINFORCED_FIBERS);
        helper.assertTrue(rope.test(ICondition.IContext.EMPTY) && paper.test(ICondition.IContext.EMPTY)
                && reinforced.test(ICondition.IContext.EMPTY), "defaults enable every gated recipe");

        PlantFiberTests.useConfig(config -> config.enableRope = false);
        helper.assertTrue(rope.test(ICondition.IContext.EMPTY), "a config change mid-load must not reach the frozen view");
        EffectivePlantFiberConfig.beginRecipeLoad();
        helper.assertFalse(rope.test(ICondition.IContext.EMPTY), "the next reload sees the disabled flag");
        helper.assertTrue(paper.test(ICondition.IContext.EMPTY) && reinforced.test(ICondition.IContext.EMPTY),
                "each flag is independent");

        PlantFiberTests.useConfig(config -> {
            config.enablePlantMeshPaperRecipe = false;
            config.enableReinforcedFibers = false;
        });
        EffectivePlantFiberConfig.beginRecipeLoad();
        helper.assertTrue(rope.test(ICondition.IContext.EMPTY), "rope back on");
        helper.assertFalse(paper.test(ICondition.IContext.EMPTY) || reinforced.test(ICondition.IContext.EMPTY), "both off");
        helper.succeed();
    }
}
