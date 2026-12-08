package com.otectus.plantfiber.gametest;

import static com.otectus.plantfiber.gametest.PlantFiberTests.TEMPLATE;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.registry.ModItems;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Grass armor durability and equip gates, and the healing consumables. */
@GameTestHolder(PlantFiberMod.MODID)
@PrefixGameTestTemplate(false)
public final class ItemGameTests {
    private static final String DEFAULTS = "pf_items_defaults";
    private static final String DISABLED = "pf_items_disabled";
    private static final String MULTIPLIER = "pf_items_multiplier";

    private ItemGameTests() {
    }

    @BeforeBatch(batch = DEFAULTS)
    public static void defaults(ServerLevel level) {
        PlantFiberTests.useDefaults();
    }

    @AfterBatch(batch = DEFAULTS)
    public static void afterDefaults(ServerLevel level) {
        PlantFiberTests.restoreConfig();
    }

    @BeforeBatch(batch = DISABLED)
    public static void disabled(ServerLevel level) {
        PlantFiberTests.useConfig(config -> {
            config.enableBandage = false;
            config.enablePlaster = false;
            config.enableGrassArmor = false;
        });
    }

    @AfterBatch(batch = DISABLED)
    public static void afterDisabled(ServerLevel level) {
        PlantFiberTests.restoreConfig();
    }

    @BeforeBatch(batch = MULTIPLIER)
    public static void multiplier(ServerLevel level) {
        PlantFiberTests.useDefaults();
    }

    @AfterBatch(batch = MULTIPLIER)
    public static void afterMultiplier(ServerLevel level) {
        PlantFiberTests.restoreConfig();
    }

    private static List<Item> armor() {
        return List.of(ModItems.GRASS_HELMET.get(), ModItems.GRASS_CHESTPLATE.get(), ModItems.GRASS_LEGGINGS.get(), ModItems.GRASS_BOOTS.get());
    }

    private static void assertMaxima(GameTestHelper helper, String label, int... expected) {
        List<Item> pieces = armor();
        for (int i = 0; i < pieces.size(); i++) {
            ItemStack stack = new ItemStack(pieces.get(i));
            helper.assertValueEqual(stack.getMaxDamage(), expected[i], label + " max durability of " + pieces.get(i));
        }
    }

    /** Alone in its batch: it changes the multiplier while it runs. */
    @GameTest(template = TEMPLATE, batch = MULTIPLIER)
    public static void armorDurabilityFollowsTheServerMultiplier(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Constant registered baselines (leather), never touched by config.
        List<Item> pieces = armor();
        int[] baselines = {55, 80, 75, 65};
        for (int i = 0; i < pieces.size(); i++) {
            helper.assertValueEqual(new ItemStack(pieces.get(i)).get(DataComponents.MAX_DAMAGE), baselines[i], "baseline component");
        }
        assertMaxima(helper, "0.5", 27, 40, 37, 32);

        ItemStack worn = new ItemStack(ModItems.GRASS_HELMET.get());
        worn.setDamageValue(20);
        worn.set(DataComponents.REPAIR_COST, 3);
        PlantFiberTests.useConfig(config -> config.grassArmorDurabilityMultiplier = 1.0D);
        assertMaxima(helper, "1.0", 55, 80, 75, 65);
        helper.assertValueEqual(worn.getDamageValue(), 20, "damage kept across a multiplier change");
        helper.assertValueEqual(worn.get(DataComponents.REPAIR_COST), 3, "other components kept");

        PlantFiberTests.useConfig(config -> config.grassArmorDurabilityMultiplier = 0.1D);
        assertMaxima(helper, "0.1", 5, 8, 7, 6);
        // Over-damaged after the maximum dropped: the item stays, shows an empty bar, keeps its raw damage.
        helper.assertValueEqual(worn.getDamageValue(), 20, "raw damage above the lowered maximum");
        helper.assertTrue(worn.isDamaged(), "over-damaged armor reads as damaged");
        helper.assertValueEqual(worn.getBarWidth(), 0, "bar width is clamped, never negative");
        // A repair removes exactly what it repairs.
        worn.setDamageValue(worn.getDamageValue() - 3);
        helper.assertValueEqual(worn.getDamageValue(), 17, "repair reduces the raw damage by its amount");
        // The next hit breaks it: an over-damaged piece is never immortal.
        AtomicBoolean broke = new AtomicBoolean();
        worn.hurtAndBreak(1, level, (LivingEntity) null, item -> broke.set(true));
        helper.assertTrue(broke.get() && worn.isEmpty(), "over-damaged armor breaks on its next hit");

        // An explicit max_damage is the unscaled baseline; the multiplier applies once.
        PlantFiberTests.useConfig(config -> config.grassArmorDurabilityMultiplier = 0.5D);
        ItemStack custom = new ItemStack(ModItems.GRASS_CHESTPLATE.get());
        custom.set(DataComponents.MAX_DAMAGE, 100);
        helper.assertValueEqual(custom.getMaxDamage(), 50, "component override scaled once");

        ItemStack unbreakable = new ItemStack(ModItems.GRASS_BOOTS.get());
        unbreakable.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        unbreakable.hurtAndBreak(500, level, (LivingEntity) null, item -> broke.set(false));
        helper.assertTrue(!unbreakable.isEmpty() && unbreakable.getDamageValue() == 0, "unbreakable armor takes no damage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void armorEquipsWhenEnabled(GameTestHelper helper) {
        Player player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        ItemStack helmet = new ItemStack(ModItems.GRASS_HELMET.get());
        helper.assertTrue(helmet.canEquip(EquipmentSlot.HEAD, player), "inventory/dispenser equip allowed");
        player.setItemInHand(InteractionHand.MAIN_HAND, helmet);
        helmet.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.GRASS_HELMET.get()), "right-click equips the helmet");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = DISABLED)
    public static void disabledArmorRefusesNewEquipsButKeepsWornArmor(GameTestHelper helper) {
        Player player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        ItemStack chestplate = new ItemStack(ModItems.GRASS_CHESTPLATE.get());
        helper.assertFalse(chestplate.canEquip(EquipmentSlot.CHEST, player), "inventory/dispenser equip refused");
        player.setItemInHand(InteractionHand.MAIN_HAND, chestplate);
        InteractionResult result = chestplate.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult();
        helper.assertValueEqual(result, InteractionResult.FAIL, "right-click equip result");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "nothing equipped");

        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.GRASS_HELMET.get()));
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.GRASS_HELMET.get()), "worn armor is not confiscated");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = DISABLED)
    public static void disabledArmorRefusesDispenserEquip(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos dispenserPos = new BlockPos(4, 2, 4);
        helper.setBlock(dispenserPos, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
        ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, dispenserPos.east());
        DispenserBlockEntity dispenser = (DispenserBlockEntity) level.getBlockEntity(helper.absolutePos(dispenserPos));
        helper.assertTrue(dispenser != null, "dispenser block entity");
        BlockState state = helper.getBlockState(dispenserPos);
        BlockSource source = new BlockSource(level, helper.absolutePos(dispenserPos), state, dispenser);
        ItemStack helmet = new ItemStack(ModItems.GRASS_HELMET.get());
        helper.assertFalse(ArmorItem.dispenseArmor(source, helmet), "dispenser equip refused when disabled");
        helper.assertTrue(stand.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "armor stand stays empty");
        helper.assertValueEqual(helmet.getCount(), 1, "helmet not consumed");
        stand.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void bandageHealsTwoHearts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        player.setHealth(10.0F);
        ItemStack bandage = new ItemStack(ModItems.GRASS_BANDAGE.get());
        bandage.finishUsingItem(level, player);
        MobEffectInstance regen = player.getEffect(MobEffects.REGENERATION);
        helper.assertTrue(regen != null, "bandage applies regeneration");
        for (int i = 0; i < 200; i++) {
            regen.tick(player, () -> {
            });
        }
        helper.assertValueEqual(player.getHealth(), 14.0F, "bandage heals 4 HP (2 hearts) over 200 ticks");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void bandageAndPlasterApplyTheirConfiguredEffects(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = PlantFiberTests.player(helper, GameType.SURVIVAL);

        ItemStack bandages = new ItemStack(ModItems.GRASS_BANDAGE.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, bandages);
        helper.assertValueEqual(bandages.use(level, player, InteractionHand.MAIN_HAND).getResult(), InteractionResult.CONSUME, "bandage use");
        helper.assertValueEqual(bandages.getUseDuration(player), 24, "bandage use duration");
        bandages.finishUsingItem(level, player);
        MobEffectInstance regen = player.getEffect(MobEffects.REGENERATION);
        helper.assertTrue(regen != null && regen.getAmplifier() == 0 && regen.getDuration() == 200, "Regeneration I for 200 ticks: " + regen);
        helper.assertTrue(player.getCooldowns().isOnCooldown(ModItems.GRASS_BANDAGE.get()), "bandage cooldown");
        helper.assertFalse(player.getCooldowns().isOnCooldown(ModItems.GRASS_PLASTER.get()), "cooldowns are per item");
        helper.assertValueEqual(bandages.getCount(), 1, "one bandage consumed");

        Player other = PlantFiberTests.player(helper, GameType.SURVIVAL);
        ItemStack plaster = new ItemStack(ModItems.GRASS_PLASTER.get());
        other.setItemInHand(InteractionHand.OFF_HAND, plaster);
        helper.assertValueEqual(plaster.use(level, other, InteractionHand.OFF_HAND).getResult(), InteractionResult.CONSUME, "off-hand plaster use");
        plaster.finishUsingItem(level, other);
        MobEffectInstance strong = other.getEffect(MobEffects.REGENERATION);
        helper.assertTrue(strong != null && strong.getAmplifier() == 1 && strong.getDuration() == 160, "Regeneration II for 160 ticks: " + strong);
        helper.assertTrue(plaster.isEmpty(), "last plaster consumed without a negative count");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = DEFAULTS)
    public static void healingKeepsStrongerEffectsAndCreativeStacks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 2));
        ItemStack bandage = new ItemStack(ModItems.GRASS_BANDAGE.get());
        bandage.finishUsingItem(level, player);
        MobEffectInstance regen = player.getEffect(MobEffects.REGENERATION);
        helper.assertTrue(regen != null && regen.getAmplifier() == 2, "vanilla merging keeps the stronger effect: " + regen);

        Player creative = PlantFiberTests.player(helper, GameType.CREATIVE);
        ItemStack creativeBandage = new ItemStack(ModItems.GRASS_BANDAGE.get());
        creativeBandage.finishUsingItem(level, creative);
        helper.assertValueEqual(creativeBandage.getCount(), 1, "creative use does not consume");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = DISABLED)
    public static void disabledHealingNeitherAppliesNorConsumes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = PlantFiberTests.player(helper, GameType.SURVIVAL);
        ItemStack bandage = new ItemStack(ModItems.GRASS_BANDAGE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, bandage);
        helper.assertValueEqual(bandage.use(level, player, InteractionHand.MAIN_HAND).getResult(), InteractionResult.FAIL, "disabled use");
        // Disabled while already applying: completion re-checks and does nothing.
        bandage.finishUsingItem(level, player);
        helper.assertTrue(player.getEffect(MobEffects.REGENERATION) == null, "no unauthorized effect");
        helper.assertFalse(player.getCooldowns().isOnCooldown(ModItems.GRASS_BANDAGE.get()), "no cooldown");
        helper.assertValueEqual(bandage.getCount(), 1, "nothing consumed");
        helper.succeed();
    }
}
