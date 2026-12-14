package com.obscura.storage.platform.services;

import java.util.Optional;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import com.obscura.storage.platform.Services;

/** A mod that lets the player pick between conflicting recipes (Polymorph). The default is vanilla's choice. */
public interface IRecipeChoiceIntegration {
	IRecipeChoiceIntegration INSTANCE = Services.loadIntegration("polymorph", IRecipeChoiceIntegration.class, new IRecipeChoiceIntegration() {});

	default Optional<CraftingRecipe> getRecipe(Player player, RecipeType<CraftingRecipe> type, CraftingContainer input, Level level) {
		return level.getRecipeManager().getRecipeFor(type, input, level);
	}

	/** Client only: adds the choice widget to the Crafting Terminal. */
	default void registerClient() {
	}
}
