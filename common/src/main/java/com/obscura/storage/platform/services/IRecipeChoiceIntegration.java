package com.obscura.storage.platform.services;

import net.minecraft.server.level.ServerLevel;
import java.util.Optional;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import com.obscura.storage.platform.Services;

/** A mod that lets the player pick between conflicting recipes (Polymorph). The default is vanilla's choice. */
public interface IRecipeChoiceIntegration {
	IRecipeChoiceIntegration INSTANCE = Services.loadIntegration("polymorph", IRecipeChoiceIntegration.class, new IRecipeChoiceIntegration() {});

	default Optional<RecipeHolder<CraftingRecipe>> getRecipe(Player player, RecipeType<CraftingRecipe> type, CraftingInput input, Level level) {
		return level instanceof ServerLevel sl ? sl.recipeAccess().getRecipeFor(type, input, level) : Optional.empty();
	}

	/** Client only: adds the choice widget to the Crafting Terminal. */
	default void registerClient() {
	}
}
