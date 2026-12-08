package com.otectus.plantfiber.item;

import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class GrassArmorItem extends ArmorItem {
    public GrassArmorItem(ArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties);
    }

    /** The effective maximum for a baseline under a multiplier; non-positive baselines stay non-damageable. */
    public static int scaledMaxDamage(int baseline, double multiplier) {
        if (baseline <= 0) {
            return baseline;
        }
        return Math.max(1, (int) Math.floor(baseline * multiplier));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!EffectivePlantFiberConfig.forLevel(level).enableGrassArmor()) {
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        return super.use(level, player, hand);
    }

    @Override
    public boolean canEquip(ItemStack stack, EquipmentSlot armorType, Entity entity) {
        if (!EffectivePlantFiberConfig.forLevel(entity.level()).enableGrassArmor()) {
            return false;
        }
        return super.canEquip(stack, armorType, entity);
    }

    /**
     * The registered maximum is the constant material baseline; the configured multiplier is applied
     * here so the value follows the effective (server) config without ever being baked into the item.
     */
    @Override
    public int getMaxDamage(ItemStack stack) {
        return scaledMaxDamage(this.getMaterial().getDurabilityForType(this.getType()),
                EffectivePlantFiberConfig.contextFree().grassArmorDurabilityMultiplier());
    }

    // Lowering the multiplier can leave stored Damage above the new maximum. Presentation is clamped;
    // the stored damage is deliberately left alone so old armor is neither repaired nor deleted.

    @Override
    public int getBarWidth(ItemStack stack) {
        int max = this.getMaxDamage(stack);
        if (max <= 0) {
            return 0;
        }
        int damage = Mth.clamp(stack.getDamageValue(), 0, max);
        return Math.round(13.0F - damage * 13.0F / max);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        int max = this.getMaxDamage(stack);
        float remaining = max <= 0 ? 0.0F : Math.max(0.0F, (float) (max - Mth.clamp(stack.getDamageValue(), 0, max)) / max);
        return Mth.hsvToRgb(remaining / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (!EffectivePlantFiberConfig.contextFree().enableGrassArmor()) {
            tooltip.add(Component.translatable("tooltip.plantfiber.disabled").withStyle(ChatFormatting.RED));
        }
    }
}
