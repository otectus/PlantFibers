package com.otectus.plantfiber.registry;

import com.otectus.plantfiber.PlantFiberMod;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, PlantFiberMod.MODID);

    /**
     * {@code plantfiber:grass}: leather-level defense (7 points for the set), enchantability 15, no
     * toughness or knockback resistance, repaired with anything in {@code #plantfiber:fibers}. Its single
     * non-dyeable layer resolves {@code plantfiber:textures/models/armor/grass_layer_1.png} and
     * {@code grass_layer_2.png}. Durability is not part of a 1.21.1 material; each item carries it.
     */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> GRASS = ARMOR_MATERIALS.register("grass",
            () -> new ArmorMaterial(
                    defense(),
                    15,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    // Built per call, as vanilla does, so a datapack change to the tag is always seen.
                    () -> Ingredient.of(ModTags.FIBERS),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(PlantFiberMod.MODID, "grass"))),
                    0.0F,
                    0.0F));

    private ModArmorMaterials() {
    }

    private static EnumMap<ArmorItem.Type, Integer> defense() {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, 1);
        defense.put(ArmorItem.Type.LEGGINGS, 2);
        defense.put(ArmorItem.Type.CHESTPLATE, 3);
        defense.put(ArmorItem.Type.HELMET, 1);
        // Animal (body) armor is not part of this mod; listed so the map covers every type explicitly.
        defense.put(ArmorItem.Type.BODY, 0);
        return defense;
    }
}
