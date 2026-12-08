package com.otectus.plantfiber.event;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import com.otectus.plantfiber.crafting.ConfigCondition;
import com.otectus.plantfiber.registry.ModItems;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod.EventBusSubscriber(modid = PlantFiberMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModSetup {
    private ModSetup() {
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            CraftingHelper.register(ConfigCondition.Serializer.INSTANCE);

            // Forge 1.20.1 ArmorItem.dispenseArmor checks LivingEntity.canTakeItem without calling
            // ItemStack#canEquip, so wrap dispenser behavior to match NeoForge 1.21.1's equip gate.
            DispenseItemBehavior grassArmorDispense = new DefaultDispenseItemBehavior() {
                @Override
                protected ItemStack execute(BlockSource source, ItemStack stack) {
                    return EffectivePlantFiberConfig.local().enableGrassArmor()
                            && ArmorItem.dispenseArmor(source, stack)
                            ? stack
                            : super.execute(source, stack);
                }
            };
            DispenserBlock.registerBehavior(ModItems.GRASS_HELMET.get(), grassArmorDispense);
            DispenserBlock.registerBehavior(ModItems.GRASS_CHESTPLATE.get(), grassArmorDispense);
            DispenserBlock.registerBehavior(ModItems.GRASS_LEGGINGS.get(), grassArmorDispense);
            DispenserBlock.registerBehavior(ModItems.GRASS_BOOTS.get(), grassArmorDispense);
        });
    }
}
