package com.otectus.plantfiber.item;

import com.otectus.plantfiber.block.RopeBlock;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

public class RopeBlockItem extends BlockItem {
    public RopeBlockItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    /**
     * Reached through {@code ItemStack#useOn}, i.e. inside NeoForge's placement transaction (block
     * snapshots, placement event, rollback). This method never calls {@code ItemStack#useOn} itself; the
     * knot entity is the only other entry point and goes through the held stack's {@code useOn}.
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!EffectivePlantFiberConfig.forLevel(context.getLevel()).enableRope()) {
            return InteractionResult.PASS;
        }
        // All rope placement (extend column / fence anchor / underside) is handled by the block so it can
        // share the anchor-validation logic with its support checks.
        if (getBlock() instanceof RopeBlock ropeBlock) {
            return ropeBlock.tryPlaceFromContext(context);
        }
        return super.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!EffectivePlantFiberConfig.contextFree().enableRope()) {
            tooltip.add(Component.translatable("tooltip.plantfiber.disabled").withStyle(ChatFormatting.RED));
        }
    }
}
