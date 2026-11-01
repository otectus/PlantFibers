package com.otectus.plantfiber.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import java.util.Arrays;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * Data-load condition that keeps a recipe (and its unlock advancement) only while a named Plant Fiber
 * config flag is enabled. Usage in a recipe JSON:
 * <pre>
 * "neoforge:conditions": [ { "type": "plantfiber:config", "flag": "enableRope" } ]
 * </pre>
 *
 * <p>Only the {@link Flag} names are accepted. Any other value fails decoding with the offending name and
 * the accepted list, so a typo reports an error instead of silently enabling or hiding content. The
 * condition reads {@link EffectivePlantFiberConfig#recipeLoad()}, which is frozen per resource reload:
 * changing the config file takes effect on the next {@code /reload} or server start.
 */
public record ConfigCondition(Flag flag) implements ICondition {
    public static final MapCodec<ConfigCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Flag.CODEC.fieldOf("flag").forGetter(ConfigCondition::flag)
    ).apply(instance, ConfigCondition::new));

    @Override
    public boolean test(IContext context) {
        return flag.isEnabled(EffectivePlantFiberConfig.recipeLoad());
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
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

        private static final String ACCEPTED = Arrays.stream(values()).map(Flag::flagName).collect(Collectors.joining(", "));

        public static final Codec<Flag> CODEC = Codec.STRING.comapFlatMap(Flag::byName, Flag::flagName);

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

        public static DataResult<Flag> byName(String name) {
            for (Flag flag : values()) {
                if (flag.flagName.equals(name)) {
                    return DataResult.success(flag);
                }
            }
            return DataResult.error(() -> "Unknown plantfiber:config flag '" + name + "'; accepted flags: " + ACCEPTED);
        }
    }
}
