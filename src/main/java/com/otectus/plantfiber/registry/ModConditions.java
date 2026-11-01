package com.otectus.plantfiber.registry;

import com.mojang.serialization.MapCodec;
import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.crafting.ConfigCondition;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModConditions {
    public static final DeferredRegister<MapCodec<? extends ICondition>> CONDITION_CODECS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, PlantFiberMod.MODID);

    /** {@code plantfiber:config}, the named-flag data-load condition. */
    public static final DeferredHolder<MapCodec<? extends ICondition>, MapCodec<ConfigCondition>> CONFIG =
            CONDITION_CODECS.register("config", () -> ConfigCondition.CODEC);

    private ModConditions() {
    }
}
