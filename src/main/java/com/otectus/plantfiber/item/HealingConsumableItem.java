package com.otectus.plantfiber.item;

import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * A bandage-style consumable: hold use for {@code useDuration} ticks to apply a configurable effect and
 * start a per-item cooldown. Every value is read from a {@link GameplayConfigSnapshot}: the server's own
 * view decides the outcome, the client view only drives prediction and tooltips.
 */
public class HealingConsumableItem extends Item {
    private final Holder<MobEffect> effect;
    private final Predicate<GameplayConfigSnapshot> enabled;
    private final ToIntFunction<GameplayConfigSnapshot> durationTicks;
    private final ToIntFunction<GameplayConfigSnapshot> amplifier;
    private final ToIntFunction<GameplayConfigSnapshot> cooldownTicks;
    private final int useDuration;
    private final UseAnim useAnim;

    public HealingConsumableItem(Item.Properties properties,
                                 Holder<MobEffect> effect,
                                 Predicate<GameplayConfigSnapshot> enabled,
                                 ToIntFunction<GameplayConfigSnapshot> durationTicks,
                                 ToIntFunction<GameplayConfigSnapshot> amplifier,
                                 ToIntFunction<GameplayConfigSnapshot> cooldownTicks,
                                 int useDuration,
                                 UseAnim useAnim) {
        super(properties);
        this.effect = effect;
        this.enabled = enabled;
        this.durationTicks = durationTicks;
        this.amplifier = amplifier;
        this.cooldownTicks = cooldownTicks;
        this.useDuration = useDuration;
        this.useAnim = useAnim;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!enabled.test(EffectivePlantFiberConfig.forLevel(level))) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            GameplayConfigSnapshot config = EffectivePlantFiberConfig.forLevel(level);
            // Re-checked at completion: disabling the item mid-application must not apply or consume it.
            if (!enabled.test(config)) {
                return stack;
            }
            if (!level.isClientSide) {
                int duration = durationTicks.applyAsInt(config);
                if (duration > 0) {
                    player.addEffect(new MobEffectInstance(effect, duration, amplifier.applyAsInt(config)));
                }
                int cooldown = cooldownTicks.applyAsInt(config);
                if (cooldown > 0) {
                    player.getCooldowns().addCooldown(this, cooldown);
                }
                player.awardStat(Stats.ITEM_USED.get(this));
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        GameplayConfigSnapshot config = EffectivePlantFiberConfig.contextFree();
        if (!enabled.test(config)) {
            tooltip.add(Component.translatable("tooltip.plantfiber.disabled").withStyle(ChatFormatting.RED));
            return;
        }
        int duration = durationTicks.applyAsInt(config);
        int cooldown = cooldownTicks.applyAsInt(config);
        if (duration > 0) {
            tooltip.add(Component.translatable("tooltip.plantfiber.regen",
                            amplifier.applyAsInt(config) + 1, seconds(duration))
                    .withStyle(ChatFormatting.BLUE));
        }
        if (cooldown > 0) {
            tooltip.add(Component.translatable("tooltip.plantfiber.cooldown", seconds(cooldown))
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    private static String seconds(int ticks) {
        return String.format(Locale.ROOT, "%.1f", ticks / 20.0);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return useDuration;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return useAnim;
    }
}
