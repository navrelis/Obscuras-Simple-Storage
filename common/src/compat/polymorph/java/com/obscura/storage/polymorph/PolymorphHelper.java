package com.obscura.storage.polymorph;

import java.util.Optional;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import com.illusivesoulworks.polymorph.common.crafting.RecipeSelection;
import com.obscura.storage.platform.services.IRecipeChoiceIntegration;

public class PolymorphHelper implements IRecipeChoiceIntegration {

	@Override
	public Optional<CraftingRecipe> getRecipe(Player pl, RecipeType<CraftingRecipe> crafting, CraftingContainer input, Level level) {
		return RecipeSelection.getPlayerRecipe(pl.containerMenu, crafting, input, level, pl);
	}

	@Override
	public void registerClient() {
		PolymorphTerminalWidget.register();
	}
}
