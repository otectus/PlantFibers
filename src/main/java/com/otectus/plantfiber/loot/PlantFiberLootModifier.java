package com.otectus.plantfiber.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import com.otectus.plantfiber.registry.ModItems;
import com.otectus.plantfiber.registry.ModTags;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import javax.annotation.Nullable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

public class PlantFiberLootModifier extends LootModifier {
    public static final Codec<PlantFiberLootModifier> CODEC = RecordCodecBuilder.create(instance ->
            codecStart(instance).apply(instance, PlantFiberLootModifier::new));

    public PlantFiberLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (shouldAddFiber(EffectivePlantFiberConfig.local(), state, context.getRandom().nextDouble())) {
            generatedLoot.add(new ItemStack(ModItems.PLANT_FIBER.get()));
        }
        return generatedLoot;
    }

    /**
     * The drop decision for one roll in {@code [0, 1)}: a chance of 0 never drops and a chance of 1
     * always drops for an eligible invocation. Upper halves of double plants are skipped so two-block
     * plants roll once per plant.
     */
    public static boolean shouldAddFiber(GameplayConfigSnapshot config, @Nullable BlockState state, double roll) {
        if (!config.enablePlantFiberDrops() || state == null || !state.is(ModTags.VEGETATION)) {
            return false;
        }
        if (state.hasProperty(DoublePlantBlock.HALF) && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
            return false;
        }
        double chance = config.plantFiberDropChance();
        return chance > 0.0d && roll < chance;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
