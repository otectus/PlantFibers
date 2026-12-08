package com.otectus.plantfiber.config;

import static com.otectus.plantfiber.config.GameplayConfigSnapshot.DEFAULTS;

import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The COMMON spec behind {@code config/plantfiber-common.toml}. Key paths, defaults and ranges are
 * unchanged from the Forge edition so an existing file keeps working.
 *
 * <p>Nothing outside this package reads these values directly: {@link #snapshot()} turns the loaded
 * spec into a {@link GameplayConfigSnapshot}, which {@link EffectivePlantFiberConfig} publishes.
 */
public final class PlantFiberConfig {
    public static final ModConfigSpec SPEC;
    public static final Common COMMON;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        COMMON = new Common(builder);
        SPEC = builder.build();
    }

    private PlantFiberConfig() {
    }

    /** Read the loaded spec into one immutable snapshot. Callers must check {@code SPEC.isLoaded()} first. */
    static GameplayConfigSnapshot snapshot() {
        Common c = COMMON;
        return new GameplayConfigSnapshot(
                c.enablePlantFiberDrops.get(),
                clamp(c.plantFiberDropChance.get(), GameplayConfigSnapshot.MIN_DROP_CHANCE,
                        GameplayConfigSnapshot.MAX_DROP_CHANCE, DEFAULTS.plantFiberDropChance()),
                c.enableBandage.get(),
                ticks(c.bandageRegenDurationTicks.get()),
                amplifier(c.bandageRegenAmplifier.get()),
                ticks(c.bandageCooldownTicks.get()),
                c.enablePlaster.get(),
                ticks(c.plasterRegenDurationTicks.get()),
                amplifier(c.plasterRegenAmplifier.get()),
                ticks(c.plasterCooldownTicks.get()),
                c.enableGrassBed.get(),
                c.enableGrassArmor.get(),
                clamp(c.grassArmorDurabilityMultiplier.get(), GameplayConfigSnapshot.MIN_ARMOR_DURABILITY_MULTIPLIER,
                        GameplayConfigSnapshot.MAX_ARMOR_DURABILITY_MULTIPLIER, DEFAULTS.grassArmorDurabilityMultiplier()),
                c.enablePlantMeshPaperRecipe.get(),
                c.enableReinforcedFibers.get(),
                c.enableRope.get(),
                c.enableFenceRopeAnchors.get(),
                c.ropeBreaksWhenUnsupported.get(),
                c.unsupportedRopeDropsItems.get(),
                c.ropeCanBeWaterlogged.get(),
                c.ropeCanReplacePlants.get());
    }

    // The spec already corrects out-of-range file values; these only keep a snapshot constructible if a
    // value is ever set programmatically past the declared range.
    private static double clamp(double value, double min, double max, double fallback) {
        return Double.isFinite(value) ? Mth.clamp(value, min, max) : fallback;
    }

    private static int ticks(int value) {
        return Mth.clamp(value, GameplayConfigSnapshot.MIN_TICKS, GameplayConfigSnapshot.MAX_TICKS);
    }

    private static int amplifier(int value) {
        return Mth.clamp(value, GameplayConfigSnapshot.MIN_AMPLIFIER, GameplayConfigSnapshot.MAX_AMPLIFIER);
    }

    public static final class Common {
        public final ModConfigSpec.BooleanValue enablePlantFiberDrops;
        public final ModConfigSpec.DoubleValue plantFiberDropChance;

        public final ModConfigSpec.BooleanValue enableBandage;
        public final ModConfigSpec.IntValue bandageRegenDurationTicks;
        public final ModConfigSpec.IntValue bandageRegenAmplifier;
        public final ModConfigSpec.IntValue bandageCooldownTicks;

        public final ModConfigSpec.BooleanValue enablePlaster;
        public final ModConfigSpec.IntValue plasterRegenDurationTicks;
        public final ModConfigSpec.IntValue plasterRegenAmplifier;
        public final ModConfigSpec.IntValue plasterCooldownTicks;

        public final ModConfigSpec.BooleanValue enableGrassBed;
        public final ModConfigSpec.BooleanValue enableGrassArmor;
        public final ModConfigSpec.DoubleValue grassArmorDurabilityMultiplier;

        public final ModConfigSpec.BooleanValue enablePlantMeshPaperRecipe;
        public final ModConfigSpec.BooleanValue enableReinforcedFibers;

        public final ModConfigSpec.BooleanValue enableRope;
        public final ModConfigSpec.BooleanValue enableFenceRopeAnchors;
        public final ModConfigSpec.BooleanValue ropeBreaksWhenUnsupported;
        public final ModConfigSpec.BooleanValue unsupportedRopeDropsItems;
        public final ModConfigSpec.BooleanValue ropeCanBeWaterlogged;
        public final ModConfigSpec.BooleanValue ropeCanReplacePlants;

        private Common(ModConfigSpec.Builder builder) {
            builder.push("drops");
            enablePlantFiberDrops = builder
                    .comment("Enable Plant Fiber drops from vegetation blocks")
                    .define("enablePlantFiberDrops", DEFAULTS.enablePlantFiberDrops());
            plantFiberDropChance = builder
                    .comment("Chance per vegetation block break to drop Plant Fiber")
                    .defineInRange("plantFiberDropChance", DEFAULTS.plantFiberDropChance(),
                            GameplayConfigSnapshot.MIN_DROP_CHANCE, GameplayConfigSnapshot.MAX_DROP_CHANCE);
            builder.pop();

            builder.push("bandage");
            enableBandage = builder
                    .comment("Enable Grass Bandage usage")
                    .define("enableBandage", DEFAULTS.enableBandage());
            bandageRegenDurationTicks = builder
                    .comment("Bandage regeneration duration in ticks (200 ticks at Regen I = 4 HP / 2 hearts)")
                    .defineInRange("bandageRegenDurationTicks", DEFAULTS.bandageRegenDurationTicks(),
                            GameplayConfigSnapshot.MIN_TICKS, GameplayConfigSnapshot.MAX_TICKS);
            bandageRegenAmplifier = builder
                    .comment("Bandage regeneration amplifier (0 = Regen I)")
                    .defineInRange("bandageRegenAmplifier", DEFAULTS.bandageRegenAmplifier(),
                            GameplayConfigSnapshot.MIN_AMPLIFIER, GameplayConfigSnapshot.MAX_AMPLIFIER);
            bandageCooldownTicks = builder
                    .comment("Bandage cooldown in ticks")
                    .defineInRange("bandageCooldownTicks", DEFAULTS.bandageCooldownTicks(),
                            GameplayConfigSnapshot.MIN_TICKS, GameplayConfigSnapshot.MAX_TICKS);
            builder.pop();

            builder.push("plaster");
            enablePlaster = builder
                    .comment("Enable Grass Plaster usage")
                    .define("enablePlaster", DEFAULTS.enablePlaster());
            plasterRegenDurationTicks = builder
                    .comment("Plaster regeneration duration in ticks")
                    .defineInRange("plasterRegenDurationTicks", DEFAULTS.plasterRegenDurationTicks(),
                            GameplayConfigSnapshot.MIN_TICKS, GameplayConfigSnapshot.MAX_TICKS);
            plasterRegenAmplifier = builder
                    .comment("Plaster regeneration amplifier (1 = Regen II)")
                    .defineInRange("plasterRegenAmplifier", DEFAULTS.plasterRegenAmplifier(),
                            GameplayConfigSnapshot.MIN_AMPLIFIER, GameplayConfigSnapshot.MAX_AMPLIFIER);
            plasterCooldownTicks = builder
                    .comment("Plaster cooldown in ticks")
                    .defineInRange("plasterCooldownTicks", DEFAULTS.plasterCooldownTicks(),
                            GameplayConfigSnapshot.MIN_TICKS, GameplayConfigSnapshot.MAX_TICKS);
            builder.pop();

            builder.push("grass");
            enableGrassBed = builder
                    .comment("Enable Grass Bed placement")
                    .define("enableGrassBed", DEFAULTS.enableGrassBed());
            enableGrassArmor = builder
                    .comment("Enable Grass Armor usage")
                    .define("enableGrassArmor", DEFAULTS.enableGrassArmor());
            grassArmorDurabilityMultiplier = builder
                    .comment("Durability multiplier relative to leather (0.5 = half leather)")
                    .defineInRange("grassArmorDurabilityMultiplier", DEFAULTS.grassArmorDurabilityMultiplier(),
                            GameplayConfigSnapshot.MIN_ARMOR_DURABILITY_MULTIPLIER,
                            GameplayConfigSnapshot.MAX_ARMOR_DURABILITY_MULTIPLIER);
            builder.pop();

            builder.push("crafting");
            enablePlantMeshPaperRecipe = builder
                    .comment("Enable cooking Plant Mesh into Paper (furnace and campfire)")
                    .define("enablePlantMeshPaperRecipe", DEFAULTS.enablePlantMeshPaperRecipe());
            enableReinforcedFibers = builder
                    .comment("Enable crafting Reinforced Fibers from Plant Fiber and String")
                    .define("enableReinforcedFibers", DEFAULTS.enableReinforcedFibers());
            builder.pop();

            builder.push("rope");
            enableRope = builder
                    .comment("Enable Rope crafting and placement")
                    .define("enableRope", DEFAULTS.enableRope());
            enableFenceRopeAnchors = builder
                    .comment("Allow Rope to be tied to fences (side-click a fence to start an outward hanging rope)")
                    .define("enableFenceRopeAnchors", DEFAULTS.enableFenceRopeAnchors());
            ropeBreaksWhenUnsupported = builder
                    .comment("Rope breaks when it loses its anchor or connected rope above")
                    .define("ropeBreaksWhenUnsupported", DEFAULTS.ropeBreaksWhenUnsupported());
            unsupportedRopeDropsItems = builder
                    .comment("Rope that breaks due to losing support drops itself")
                    .define("unsupportedRopeDropsItems", DEFAULTS.unsupportedRopeDropsItems());
            ropeCanBeWaterlogged = builder
                    .comment("Allow Rope to be waterlogged when placed in water")
                    .define("ropeCanBeWaterlogged", DEFAULTS.ropeCanBeWaterlogged());
            ropeCanReplacePlants = builder
                    .comment("Allow Rope extension to replace plant blocks (tagged vegetation)")
                    .define("ropeCanReplacePlants", DEFAULTS.ropeCanReplacePlants());
            builder.pop();
        }
    }
}
