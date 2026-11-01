package com.otectus.plantfiber.datagen;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.crafting.ConfigCondition;
import com.otectus.plantfiber.registry.ModItems;
import com.otectus.plantfiber.registry.ModTags;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.Tags;

/**
 * The 15 recipes, under their existing IDs and with the Forge edition's results, counts, patterns and
 * cooking times. Raw-fiber inputs accept {@code #plantfiber:fibers}, rope accepts
 * {@code #plantfiber:reinforced_fibers} and string accepts {@code #c:strings}; every output stays the
 * canonical item. Each recipe gets an ingredient-triggered recipe-book unlock, and the three
 * config-gated recipes carry the same {@code plantfiber:config} condition on recipe and unlock alike.
 */
public class ModRecipeProvider extends RecipeProvider {
    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.STRING)
                .requires(ModTags.FIBERS)
                .requires(ModTags.FIBERS)
                .requires(ModTags.FIBERS)
                .unlockedBy("has_fibers", has(ModTags.FIBERS))
                .save(output, id("string_from_plant_fiber"));

        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModItems.GRASS_FIBER_BLOCK_ITEM.get())
                .pattern("PPP")
                .pattern("PPP")
                .pattern("PPP")
                .define('P', ModTags.FIBERS)
                .unlockedBy("has_fibers", has(ModTags.FIBERS))
                .save(output, id("grass_fiber_block"));

        // Decompression consumes the exact block and always yields canonical Plant Fiber.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.PLANT_FIBER.get(), 9)
                .requires(ModItems.GRASS_FIBER_BLOCK_ITEM.get())
                .unlockedBy("has_grass_fiber_block", has(ModItems.GRASS_FIBER_BLOCK_ITEM.get()))
                .save(output, id("plant_fiber_from_grass_fiber_block"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.GRASS_BANDAGE.get())
                .requires(ModTags.BANDAGE_PLANTS)
                .requires(ModTags.BANDAGE_PLANTS)
                .requires(ModTags.FIBERS)
                .unlockedBy("has_fibers", has(ModTags.FIBERS))
                .save(output, id("grass_bandage"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.GRASS_PLASTER.get())
                .requires(ModTags.BANDAGE_PLANTS)
                .requires(ModTags.BANDAGE_PLANTS)
                .requires(ModTags.BANDAGE_PLANTS)
                .requires(ModTags.FIBERS)
                .requires(ModTags.FIBERS)
                .unlockedBy("has_fibers", has(ModTags.FIBERS))
                .save(output, id("grass_plaster"));

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.GRASS_BED_ITEM.get())
                .pattern("GGG")
                .pattern("PPP")
                .define('G', ModItems.GRASS_FIBER_BLOCK_ITEM.get())
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_grass_fiber_block", has(ModItems.GRASS_FIBER_BLOCK_ITEM.get()))
                .save(output, id("grass_bed"));

        // A full set costs 24 fiber blocks (216 raw fibers), unchanged from the Forge edition.
        armor(output, "grass_helmet", ModItems.GRASS_HELMET.get(), "GGG", "G G");
        armor(output, "grass_chestplate", ModItems.GRASS_CHESTPLATE.get(), "G G", "GGG", "GGG");
        armor(output, "grass_leggings", ModItems.GRASS_LEGGINGS.get(), "GGG", "G G", "G G");
        armor(output, "grass_boots", ModItems.GRASS_BOOTS.get(), "G G", "G G");

        // The water bucket is returned by the vanilla crafting remainder; no extra handling.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.PLANT_MESH.get())
                .pattern("PPP")
                .pattern(" W ")
                .define('P', ModTags.FIBERS)
                .define('W', Items.WATER_BUCKET)
                .unlockedBy("has_fibers", has(ModTags.FIBERS))
                .save(output, id("plant_mesh"));

        RecipeOutput paperRecipes = output.withConditions(new ConfigCondition(ConfigCondition.Flag.ENABLE_PLANT_MESH_PAPER_RECIPE));
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.PLANT_MESH.get()), RecipeCategory.MISC, Items.PAPER, 0.1F, 200)
                .unlockedBy("has_plant_mesh", has(ModItems.PLANT_MESH.get()))
                .save(paperRecipes, id("paper_from_plant_mesh"));
        SimpleCookingRecipeBuilder.campfireCooking(Ingredient.of(ModItems.PLANT_MESH.get()), RecipeCategory.MISC, Items.PAPER, 0.1F, 200)
                .unlockedBy("has_plant_mesh", has(ModItems.PLANT_MESH.get()))
                .save(paperRecipes, id("paper_from_plant_mesh_campfire"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.REINFORCED_FIBERS.get())
                .requires(ModTags.FIBERS)
                .requires(Tags.Items.STRINGS)
                .unlockedBy("has_fibers", has(ModTags.FIBERS))
                .save(output.withConditions(new ConfigCondition(ConfigCondition.Flag.ENABLE_REINFORCED_FIBERS)),
                        id("reinforced_fibers"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.ROPE_ITEM.get(), 3)
                .pattern("R")
                .pattern("R")
                .pattern("R")
                .define('R', ModTags.REINFORCED_FIBERS)
                .unlockedBy("has_reinforced_fibers", has(ModTags.REINFORCED_FIBERS))
                .save(output.withConditions(new ConfigCondition(ConfigCondition.Flag.ENABLE_ROPE)), id("rope"));
    }

    private static void armor(RecipeOutput output, String name, net.minecraft.world.level.ItemLike result, String... pattern) {
        ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, result);
        for (String row : pattern) {
            builder.pattern(row);
        }
        builder.define('G', ModItems.GRASS_FIBER_BLOCK_ITEM.get())
                .unlockedBy("has_grass_fiber_block", has(ModItems.GRASS_FIBER_BLOCK_ITEM.get()))
                .save(output, id(name));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(PlantFiberMod.MODID, path);
    }
}
