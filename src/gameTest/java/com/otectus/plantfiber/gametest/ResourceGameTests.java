package com.otectus.plantfiber.gametest;

import static com.otectus.plantfiber.gametest.PlantFiberTests.TEMPLATE;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.registry.ModBlocks;
import com.otectus.plantfiber.registry.ModItems;
import com.otectus.plantfiber.registry.ModTags;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The loaded data graph: recipes and their economy, unlocks, loot tables, tags and enchantability. */
@GameTestHolder(PlantFiberMod.MODID)
@PrefixGameTestTemplate(false)
public final class ResourceGameTests {
    private static final String BATCH = "pf_resources";

    private record Output(Item item, int count) {
    }

    private static final Map<String, Output> RECIPES = Map.ofEntries(
            Map.entry("string_from_plant_fiber", new Output(Items.STRING, 1)),
            Map.entry("grass_fiber_block", new Output(Items.AIR, 1)),
            Map.entry("plant_fiber_from_grass_fiber_block", new Output(Items.AIR, 9)),
            Map.entry("grass_bandage", new Output(Items.AIR, 1)),
            Map.entry("grass_plaster", new Output(Items.AIR, 1)),
            Map.entry("grass_bed", new Output(Items.AIR, 1)),
            Map.entry("grass_helmet", new Output(Items.AIR, 1)),
            Map.entry("grass_chestplate", new Output(Items.AIR, 1)),
            Map.entry("grass_leggings", new Output(Items.AIR, 1)),
            Map.entry("grass_boots", new Output(Items.AIR, 1)),
            Map.entry("plant_mesh", new Output(Items.AIR, 1)),
            Map.entry("paper_from_plant_mesh", new Output(Items.PAPER, 1)),
            Map.entry("paper_from_plant_mesh_campfire", new Output(Items.PAPER, 1)),
            Map.entry("reinforced_fibers", new Output(Items.AIR, 1)),
            Map.entry("rope", new Output(Items.AIR, 3)));

    private ResourceGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void before(ServerLevel level) {
        PlantFiberTests.useDefaults();
    }

    @AfterBatch(batch = BATCH)
    public static void after(ServerLevel level) {
        PlantFiberTests.restoreConfig();
    }

    private static Item expectedItem(String id, Output output) {
        if (output.item() != Items.AIR) {
            return output.item();
        }
        return switch (id) {
            case "grass_fiber_block" -> ModItems.GRASS_FIBER_BLOCK_ITEM.get();
            case "plant_fiber_from_grass_fiber_block" -> ModItems.PLANT_FIBER.get();
            case "grass_bandage" -> ModItems.GRASS_BANDAGE.get();
            case "grass_plaster" -> ModItems.GRASS_PLASTER.get();
            case "grass_bed" -> ModItems.GRASS_BED_ITEM.get();
            case "grass_helmet" -> ModItems.GRASS_HELMET.get();
            case "grass_chestplate" -> ModItems.GRASS_CHESTPLATE.get();
            case "grass_leggings" -> ModItems.GRASS_LEGGINGS.get();
            case "grass_boots" -> ModItems.GRASS_BOOTS.get();
            case "plant_mesh" -> ModItems.PLANT_MESH.get();
            case "reinforced_fibers" -> ModItems.REINFORCED_FIBERS.get();
            case "rope" -> ModItems.ROPE_ITEM.get();
            default -> throw new IllegalArgumentException(id);
        };
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(PlantFiberMod.MODID, path);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void exactlyTheFifteenRecipesLoadWithTheirOutputs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RecipeManager recipes = level.getRecipeManager();
        Set<String> loaded = recipes.getRecipes().stream()
                .map(RecipeHolder::id)
                .filter(id -> id.getNamespace().equals(PlantFiberMod.MODID))
                .map(ResourceLocation::getPath)
                .collect(Collectors.toCollection(TreeSet::new));
        helper.assertValueEqual(loaded, new TreeSet<>(RECIPES.keySet()), "loaded plantfiber recipe ids");

        RECIPES.forEach((path, output) -> {
            Recipe<?> recipe = recipes.byKey(id(path)).orElseThrow().value();
            ItemStack result = recipe.getResultItem(level.registryAccess());
            helper.assertTrue(result.is(expectedItem(path, output)), path + " should make " + expectedItem(path, output) + ", made " + result);
            helper.assertValueEqual(result.getCount(), output.count(), path + " result count");
        });

        for (String path : List.of("paper_from_plant_mesh", "paper_from_plant_mesh_campfire")) {
            AbstractCookingRecipe cooking = (AbstractCookingRecipe) recipes.byKey(id(path)).orElseThrow().value();
            helper.assertValueEqual(cooking.getCookingTime(), 200, path + " cooking time");
            helper.assertValueEqual(cooking.getExperience(), 0.1F, path + " experience");
        }

        // One unlock advancement per recipe, loaded under the vanilla recipe-advancement layout.
        for (String path : RECIPES.keySet()) {
            boolean unlockLoaded = level.getServer().getAdvancements().getAllAdvancements().stream()
                    .anyMatch(advancement -> advancement.id().getNamespace().equals(PlantFiberMod.MODID)
                            && advancement.id().getPath().startsWith("recipes/")
                            && advancement.id().getPath().endsWith("/" + path));
            helper.assertTrue(unlockLoaded, "no recipe unlock advancement for " + path);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void materialTagsDriveInputsButNeverOutputs(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getRecipeManager();
        // Every raw-fiber input is the #plantfiber:fibers tag, not the item.
        for (String path : List.of("string_from_plant_fiber", "grass_fiber_block", "grass_bandage", "grass_plaster",
                "plant_mesh", "reinforced_fibers")) {
            List<Ingredient> fiberInputs = recipes.byKey(id(path)).orElseThrow().value().getIngredients().stream()
                    .filter(ingredient -> ingredient.test(new ItemStack(ModItems.PLANT_FIBER.get())))
                    .toList();
            helper.assertFalse(fiberInputs.isEmpty(), path + " takes no plant fiber");
            for (Ingredient ingredient : fiberInputs) {
                helper.assertTrue(isTag(ingredient, ModTags.FIBERS), path + " fiber input is not #plantfiber:fibers");
            }
        }
        List<Ingredient> ropeInputs = recipes.byKey(id("rope")).orElseThrow().value().getIngredients().stream()
                .filter(ingredient -> !ingredient.isEmpty()).toList();
        helper.assertTrue(ropeInputs.stream().allMatch(ingredient -> isTag(ingredient, ModTags.REINFORCED_FIBERS)),
                "rope input is not #plantfiber:reinforced_fibers");
        boolean stringIsConventionTag = recipes.byKey(id("reinforced_fibers")).orElseThrow().value().getIngredients().stream()
                .anyMatch(ingredient -> isTag(ingredient, Tags.Items.STRINGS));
        helper.assertTrue(stringIsConventionTag, "reinforced fibers do not take #c:strings");
        helper.assertTrue(new ItemStack(Items.STRING).is(Tags.Items.STRINGS), "vanilla string is not in #c:strings");
        // Equivalence never turns raw fiber into string, and decompression consumes the exact block.
        helper.assertFalse(new ItemStack(ModItems.PLANT_FIBER.get()).is(Tags.Items.STRINGS), "plant fiber must not be a string");
        Ingredient blockInput = recipes.byKey(id("plant_fiber_from_grass_fiber_block")).orElseThrow().value().getIngredients().get(0);
        helper.assertFalse(isTag(blockInput, ModTags.FIBERS), "decompression must consume the exact block");
        helper.assertTrue(blockInput.test(new ItemStack(ModItems.GRASS_FIBER_BLOCK_ITEM.get())), "decompression input");
        // Armor repairs with the fiber tag.
        ItemStack helmet = new ItemStack(ModItems.GRASS_HELMET.get());
        helper.assertTrue(helmet.getItem().isValidRepairItem(helmet, new ItemStack(ModItems.PLANT_FIBER.get())), "fiber repairs grass armor");
        helper.assertFalse(helmet.getItem().isValidRepairItem(helmet, new ItemStack(Items.STRING)), "string must not repair grass armor");
        helper.succeed();
    }

    private static boolean isTag(Ingredient ingredient, TagKey<Item> tag) {
        return ingredient.getValues().length == 1 && ingredient.getValues()[0] instanceof Ingredient.TagValue value
                && value.tag().equals(tag);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void storageAndMeshCraftingKeepTheEconomy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RecipeManager recipes = level.getRecipeManager();
        ItemStack fiber = new ItemStack(ModItems.PLANT_FIBER.get());

        CraftingInput nine = CraftingInput.of(3, 3, java.util.Collections.nCopies(9, fiber));
        RecipeHolder<CraftingRecipe> compress = recipes.getRecipeFor(RecipeType.CRAFTING, nine, level).orElseThrow();
        helper.assertValueEqual(compress.id(), id("grass_fiber_block"), "9 fibers craft");
        CraftingInput one = CraftingInput.of(1, 1, List.of(new ItemStack(ModItems.GRASS_FIBER_BLOCK_ITEM.get())));
        ItemStack back = recipes.getRecipeFor(RecipeType.CRAFTING, one, level).orElseThrow().value().assemble(one, level.registryAccess());
        helper.assertValueEqual(back.getCount(), 9, "fibers back from one block");

        CraftingInput mesh = CraftingInput.of(3, 2, Arrays.asList(fiber, fiber, fiber,
                ItemStack.EMPTY, new ItemStack(Items.WATER_BUCKET), ItemStack.EMPTY));
        RecipeHolder<CraftingRecipe> meshRecipe = recipes.getRecipeFor(RecipeType.CRAFTING, mesh, level).orElseThrow();
        helper.assertValueEqual(meshRecipe.id(), id("plant_mesh"), "mesh recipe");
        long buckets = meshRecipe.value().getRemainingItems(mesh).stream().filter(stack -> stack.is(Items.BUCKET)).count();
        long leftovers = meshRecipe.value().getRemainingItems(mesh).stream().filter(stack -> !stack.isEmpty()).count();
        helper.assertValueEqual(buckets, 1L, "buckets returned by the mesh recipe");
        helper.assertValueEqual(leftovers, 1L, "non-empty remainders of the mesh recipe");
        helper.succeed();
    }

    /** The 1.21.1 Crafter crafts the mesh and ejects both the mesh and the bucket remainder. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 60)
    public static void crafterMakesMeshAndReturnsTheBucket(GameTestHelper helper) {
        BlockPos crafterPos = new BlockPos(4, 3, 4);
        helper.setBlock(crafterPos, Blocks.CRAFTER);
        CrafterBlockEntity crafter = (CrafterBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(crafterPos));
        helper.assertTrue(crafter != null, "crafter block entity");
        for (int slot = 0; slot < 3; slot++) {
            crafter.setItem(slot, new ItemStack(ModItems.PLANT_FIBER.get()));
        }
        crafter.setItem(4, new ItemStack(Items.WATER_BUCKET));
        helper.setBlock(crafterPos.above(), Blocks.REDSTONE_BLOCK);
        helper.succeedWhen(() -> {
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, ModItems.PLANT_MESH.get()), 1, "meshes ejected");
            helper.assertValueEqual(PlantFiberTests.droppedCount(helper, Items.BUCKET), 1, "buckets ejected");
            for (int slot = 0; slot < 9; slot++) {
                helper.assertTrue(crafter.getItem(slot).isEmpty(), "crafter slot " + slot + " still holds " + crafter.getItem(slot));
            }
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void blockLootTablesAndTagsLoad(GameTestHelper helper) {
        for (Block block : List.of(ModBlocks.GRASS_FIBER_BLOCK.get(), ModBlocks.GRASS_BED.get(), ModBlocks.ROPE.get())) {
            LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(block.getLootTable());
            helper.assertTrue(table != LootTable.EMPTY, "missing loot table for " + block);
        }
        helper.assertValueEqual(blockTagSize(ModTags.VEGETATION), 43, "#plantfiber:vegetation size");
        helper.assertTrue(Blocks.SHORT_GRASS.defaultBlockState().is(ModTags.VEGETATION), "short grass is vegetation");
        helper.assertValueEqual(BuiltInRegistries.ITEM.getTag(ModTags.BANDAGE_PLANTS).map(HolderSet::size).orElse(0), 6,
                "#plantfiber:bandage_plants size");
        helper.assertTrue(new ItemStack(Items.SHORT_GRASS).is(ModTags.BANDAGE_PLANTS), "short grass is a bandage plant");
        helper.assertTrue(new ItemStack(ModItems.PLANT_FIBER.get()).is(ModTags.FIBERS), "#plantfiber:fibers");
        helper.assertTrue(new ItemStack(ModItems.REINFORCED_FIBERS.get()).is(ModTags.REINFORCED_FIBERS), "#plantfiber:reinforced_fibers");
        helper.assertTrue(Blocks.OAK_FENCE.defaultBlockState().is(ModTags.ROPE_FENCE_ANCHORS), "fences anchor rope");
        helper.assertTrue(Blocks.CAVE_AIR.defaultBlockState().is(ModTags.ROPE_REPLACEABLE_BLOCKS), "cave air is replaceable");
        helper.assertValueEqual(blockTagSize(ModTags.ROPE_ANCHOR_BLOCKS), 0, "#plantfiber:rope_anchor_blocks size");
        helper.assertTrue(ModBlocks.ROPE.get().defaultBlockState().is(BlockTags.CLIMBABLE), "rope is climbable");
        helper.assertTrue(ModBlocks.GRASS_FIBER_BLOCK.get().defaultBlockState().is(BlockTags.MINEABLE_WITH_HOE), "fiber block is hoe-mineable");
        helper.succeed();
    }

    private static int blockTagSize(TagKey<Block> tag) {
        return BuiltInRegistries.BLOCK.getTag(tag).map(HolderSet::size).orElse(0);
    }

    /**
     * 1.21 enchantability is data driven. The slot tags give each piece the armor, slot-specific,
     * durability and curse enchantments the Forge edition had, at the table as well as the anvil, and
     * nothing else; trims stay off as in the Forge edition.
     */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void armorEnchantabilityMatchesTheForgeEdition(GameTestHelper helper) {
        Registry<Enchantment> enchantments = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        ItemStack helmet = new ItemStack(ModItems.GRASS_HELMET.get());
        ItemStack chestplate = new ItemStack(ModItems.GRASS_CHESTPLATE.get());
        ItemStack leggings = new ItemStack(ModItems.GRASS_LEGGINGS.get());
        ItemStack boots = new ItemStack(ModItems.GRASS_BOOTS.get());
        List<ItemStack> set = List.of(helmet, chestplate, leggings, boots);

        for (ItemStack piece : set) {
            helper.assertTrue(piece.isEnchantable(), piece + " is enchantable");
            helper.assertValueEqual(piece.getItem().getEnchantmentValue(piece), 15, piece + " enchantability");
            for (ResourceKey<Enchantment> key : List.of(Enchantments.PROTECTION, Enchantments.UNBREAKING, Enchantments.MENDING,
                    Enchantments.BINDING_CURSE, Enchantments.VANISHING_CURSE)) {
                helper.assertTrue(piece.supportsEnchantment(enchantments.getHolderOrThrow(key)), piece + " supports " + key.location());
            }
            helper.assertTrue(piece.isPrimaryItemFor(enchantments.getHolderOrThrow(Enchantments.PROTECTION)),
                    piece + " gets Protection at the enchanting table");
            for (ResourceKey<Enchantment> key : List.of(Enchantments.SHARPNESS, Enchantments.EFFICIENCY, Enchantments.POWER)) {
                helper.assertFalse(piece.supportsEnchantment(enchantments.getHolderOrThrow(key)), piece + " must not support " + key.location());
            }
            helper.assertFalse(piece.is(ItemTags.TRIMMABLE_ARMOR), piece + " must not become trimmable");
            helper.assertFalse(piece.is(ItemTags.DYEABLE), piece + " must not become dyeable");
        }
        Holder<Enchantment> respiration = enchantments.getHolderOrThrow(Enchantments.RESPIRATION);
        Holder<Enchantment> aquaAffinity = enchantments.getHolderOrThrow(Enchantments.AQUA_AFFINITY);
        Holder<Enchantment> featherFalling = enchantments.getHolderOrThrow(Enchantments.FEATHER_FALLING);
        Holder<Enchantment> depthStrider = enchantments.getHolderOrThrow(Enchantments.DEPTH_STRIDER);
        helper.assertTrue(helmet.supportsEnchantment(respiration) && helmet.supportsEnchantment(aquaAffinity), "helmet-only enchantments");
        helper.assertFalse(boots.supportsEnchantment(respiration), "boots must not take Respiration");
        helper.assertTrue(boots.supportsEnchantment(featherFalling) && boots.supportsEnchantment(depthStrider), "boots-only enchantments");
        helper.assertFalse(helmet.supportsEnchantment(featherFalling), "helmet must not take Feather Falling");
        helper.assertFalse(Enchantment.areCompatible(enchantments.getHolderOrThrow(Enchantments.PROTECTION),
                enchantments.getHolderOrThrow(Enchantments.FIRE_PROTECTION)), "protection types stay exclusive");
        helper.succeed();
    }
}
