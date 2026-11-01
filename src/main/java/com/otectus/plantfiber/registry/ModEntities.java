package com.otectus.plantfiber.registry;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.entity.RopeKnotEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, PlantFiberMod.MODID);

    /**
     * The rope knot tied around a fence post. Modelled on the vanilla leash knot
     * ({@code LeashFenceKnotEntity} / {@code BlockAttachedEntity}): a small decorative attachment that
     * lives at the fence's block position, never replacing the fence block itself.
     */
    public static final DeferredHolder<EntityType<?>, EntityType<RopeKnotEntity>> ROPE_KNOT =
            ENTITY_TYPES.register("rope_knot",
                    () -> EntityType.Builder.<RopeKnotEntity>of(RopeKnotEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(10)
                            .build("rope_knot"));

    private ModEntities() {
    }
}
