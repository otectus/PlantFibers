package com.otectus.plantfiber.item;

import com.otectus.plantfiber.block.GrassBedBlock;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

public class ConfigurableBedItem extends BlockItem {
    // Both halves skip neighbour shape updates while they are placed: a half must never see the other
    // half missing, neither during placement nor while NeoForge restores a cancelled placement in
    // reverse order. GrassBedBlock#setPlacedBy announces the finished pair to its neighbours.
    private static final int FOOT_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE | Block.UPDATE_KNOWN_SHAPE;
    private static final int HEAD_FLAGS = Block.UPDATE_NEIGHBORS | Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public ConfigurableBedItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!EffectivePlantFiberConfig.forLevel(context.getLevel()).enableGrassBed()) {
            return InteractionResult.FAIL;
        }
        return super.useOn(context);
    }

    /**
     * Places both halves as one operation inside the item-use transaction. The head is revalidated
     * first; if its placement still fails, the foot is undone and {@code false} makes the placement fail
     * as a whole, so nothing is consumed and no half bed is left behind. On the client only the foot is
     * predicted, as with vanilla beds; the server sends the head.
     */
    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        Level level = context.getLevel();
        BlockPos footPos = context.getClickedPos();
        if (level.isClientSide) {
            return level.setBlock(footPos, state, FOOT_FLAGS);
        }
        if (!(state.getBlock() instanceof GrassBedBlock bed) || state.getValue(GrassBedBlock.PART) != BedPart.FOOT) {
            return super.placeBlock(context, state);
        }
        BlockPos headPos = GrassBedBlock.getOtherPartPos(state, footPos);
        if (!bed.canPlaceHeadAt(context, headPos)) {
            return false;
        }
        BlockState previousFoot = level.getBlockState(footPos);
        if (!level.setBlock(footPos, state, FOOT_FLAGS)) {
            return false;
        }
        if (!level.setBlock(headPos, state.setValue(GrassBedBlock.PART, BedPart.HEAD), HEAD_FLAGS)) {
            level.setBlock(footPos, previousFoot, FOOT_FLAGS);
            return false;
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!EffectivePlantFiberConfig.contextFree().enableGrassBed()) {
            tooltip.add(Component.translatable("tooltip.plantfiber.disabled").withStyle(ChatFormatting.RED));
        }
    }
}
