package com.otectus.plantfiber.registry;

import com.otectus.plantfiber.PlantFiberMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PlantFiberMod.MODID);

    /**
     * Lists every item, whatever the config says: the tab is presentation, not enforcement, and keeps
     * admin access to disabled content. Items whose use is disabled explain so in their tooltip.
     */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PLANTFIBER_TAB = TABS.register("plantfiber", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.plantfiber"))
                    .icon(() -> new ItemStack(ModItems.PLANT_FIBER.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.PLANT_FIBER.get());
                        output.accept(ModItems.PLANT_MESH.get());
                        output.accept(ModItems.REINFORCED_FIBERS.get());
                        output.accept(ModItems.ROPE_ITEM.get());
                        output.accept(ModItems.GRASS_BANDAGE.get());
                        output.accept(ModItems.GRASS_PLASTER.get());
                        output.accept(ModItems.GRASS_FIBER_BLOCK_ITEM.get());
                        output.accept(ModItems.GRASS_BED_ITEM.get());
                        output.accept(ModItems.GRASS_HELMET.get());
                        output.accept(ModItems.GRASS_CHESTPLATE.get());
                        output.accept(ModItems.GRASS_LEGGINGS.get());
                        output.accept(ModItems.GRASS_BOOTS.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
