package com.otectus.plantfiber.loot;

import com.mojang.serialization.MapCodec;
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
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Additive global loot modifier: an eligible block-loot invocation (the broken block's state is in
 * {@code #plantfiber:vegetation}) gains one Plant Fiber on a successful {@code plantFiberDropChance}
 * roll. Every other drop is returned untouched; no loot table is replaced. Loot is only rolled on the
 * logical server, so this reads the server's own (local) config view.
 */
public class PlantFiberLootModifier extends LootModifier {
    public static final MapCodec<PlantFiberLootModifier> CODEC = RecordCodecBuilder.mapCodec(instance ->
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
     * always drops for an eligible invocation.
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
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
