package com.otectus.plantfiber.item;

import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Grass armor with a server-configurable durability.
 *
 * <p>Durability policy: the {@code minecraft:max_damage} component is the <em>unscaled</em> baseline
 * (leather's 55/80/75/65 by default, or whatever a datapack or command sets). The effective maximum,
 * {@code max(1, floor(baseline * grassArmorDurabilityMultiplier))}, is computed here on every query and
 * never written back, so changing the multiplier preserves each stack's components. Integrations
 * should read the effective value through {@link ItemStack#getMaxDamage()}.
 *
 * <p>Stored damage is likewise never rewritten by a maximum change. NeoForge's default accessors clamp
 * damage to the current maximum, which would let one repair after lowering the multiplier silently
 * erase the excess; the overrides below read and write the raw value instead, so a repair removes
 * exactly what it repairs and an over-damaged piece still breaks on its next hit.
 */
public class GrassArmorItem extends ArmorItem {
    /** Leather's durability factor: the constant per-slot baselines are 55, 80, 75 and 65. */
    public static final int LEATHER_DURABILITY_FACTOR = 5;

    public GrassArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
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

    /**
     * Gates new equip actions (shift-click, dispensers, armor stands, mob pickup). Armor that is already
     * worn is never confiscated when the feature is disabled.
     */
    @Override
    public boolean canEquip(ItemStack stack, EquipmentSlot armorType, LivingEntity entity) {
        if (!EffectivePlantFiberConfig.forLevel(entity.level()).enableGrassArmor()) {
            return false;
        }
        return super.canEquip(stack, armorType, entity);
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        // Read the component directly: stack.getMaxDamage() would recurse into this method.
        return scaledMaxDamage(stack.getOrDefault(DataComponents.MAX_DAMAGE, 0),
                EffectivePlantFiberConfig.contextFree().grassArmorDurabilityMultiplier());
    }

    @Override
    public int getDamage(ItemStack stack) {
        return Math.max(0, stack.getOrDefault(DataComponents.DAMAGE, 0));
    }

    @Override
    public void setDamage(ItemStack stack, int damage) {
        stack.set(DataComponents.DAMAGE, Math.max(0, damage));
    }

    // Presentation only: the bar is clamped so an over-damaged piece shows empty, not a negative width.

    @Override
    public int getBarWidth(ItemStack stack) {
        int max = this.getMaxDamage(stack);
        if (max <= 0) {
            return 0;
        }
        int damage = Mth.clamp(this.getDamage(stack), 0, max);
        return Math.round(13.0F - damage * 13.0F / max);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        int max = this.getMaxDamage(stack);
        float remaining = max <= 0 ? 0.0F : Math.max(0.0F, (float) (max - Mth.clamp(this.getDamage(stack), 0, max)) / max);
        return Mth.hsvToRgb(remaining / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!EffectivePlantFiberConfig.contextFree().enableGrassArmor()) {
            tooltip.add(Component.translatable("tooltip.plantfiber.disabled").withStyle(ChatFormatting.RED));
        }
    }
}
