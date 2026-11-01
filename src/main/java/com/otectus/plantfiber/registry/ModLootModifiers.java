package com.otectus.plantfiber.registry;

import com.mojang.serialization.MapCodec;
import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.loot.PlantFiberLootModifier;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModLootModifiers {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, PlantFiberMod.MODID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<PlantFiberLootModifier>> PLANT_FIBER_FROM_VEGETATION =
            LOOT_MODIFIERS.register("plant_fiber_from_vegetation", () -> PlantFiberLootModifier.CODEC);

    private ModLootModifiers() {
    }
}
