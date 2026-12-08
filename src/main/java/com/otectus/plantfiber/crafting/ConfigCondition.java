package com.otectus.plantfiber.crafting;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import java.util.Arrays;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

/**
 * Recipe/advancement condition that keeps data entries only while a named Plant Fiber config flag
 * is enabled. Usage in a recipe or advancement JSON:
 * <pre>
 * "conditions": [ { "type": "plantfiber:config", "flag": "enableRope" } ]
 * </pre>
 *
 * <p>Only the {@link Flag} names are accepted. Any other value fails decoding with the offending name
 * and the accepted list. Evaluates against {@link EffectivePlantFiberConfig#recipeLoad()}, which is
 * frozen per server resource reload.
 */
public class ConfigCondition implements ICondition {
    public static final ResourceLocation ID = new ResourceLocation(PlantFiberMod.MODID, "config");

    private final Flag flag;

    public ConfigCondition(Flag flag) {
        this.flag = flag;
    }

    @Override
    public ResourceLocation getID() {
        return ID;
    }

    @Override
    public boolean test(IContext context) {
        return flag.isEnabled(EffectivePlantFiberConfig.recipeLoad());
    }

    @Override
    public String toString() {
        return "plantfiber:config(" + flag.flagName() + ")";
    }

    /** The config flags a data file may name. */
    public enum Flag {
        ENABLE_ROPE("enableRope", GameplayConfigSnapshot::enableRope),
        ENABLE_REINFORCED_FIBERS("enableReinforcedFibers", GameplayConfigSnapshot::enableReinforcedFibers),
        ENABLE_PLANT_MESH_PAPER_RECIPE("enablePlantMeshPaperRecipe", GameplayConfigSnapshot::enablePlantMeshPaperRecipe);

        public static final String ACCEPTED = Arrays.stream(values())
                .map(Flag::flagName)
                .collect(Collectors.joining(", "));

        private final String flagName;
        private final Predicate<GameplayConfigSnapshot> reader;

        Flag(String flagName, Predicate<GameplayConfigSnapshot> reader) {
            this.flagName = flagName;
            this.reader = reader;
        }

        public String flagName() {
            return flagName;
        }

        public boolean isEnabled(GameplayConfigSnapshot snapshot) {
            return reader.test(snapshot);
        }

        public static Flag byNameOrThrow(String name) {
            for (Flag flag : values()) {
                if (flag.flagName.equals(name)) {
                    return flag;
                }
            }
            throw new JsonSyntaxException(
                    "Unknown plantfiber:config flag '" + name + "'; accepted flags: " + ACCEPTED);
        }
    }

    public static class Serializer implements IConditionSerializer<ConfigCondition> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public void write(JsonObject json, ConfigCondition value) {
            json.addProperty("flag", value.flag.flagName());
        }

        @Override
        public ConfigCondition read(JsonObject json) {
            return new ConfigCondition(Flag.byNameOrThrow(GsonHelper.getAsString(json, "flag")));
        }

        @Override
        public ResourceLocation getID() {
            return ConfigCondition.ID;
        }
    }
}
