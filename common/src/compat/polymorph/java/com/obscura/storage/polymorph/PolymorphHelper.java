package com.obscura.storage.polymorph;

import java.util.Optional;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import com.illusivesoulworks.polymorph.api.PolymorphApi;
import com.obscura.storage.platform.services.IRecipeChoiceIntegration;

public class PolymorphHelper implements IRecipeChoiceIntegration {

	@Override
	public Optional<RecipeHolder<CraftingRecipe>> getRecipe(Player pl, RecipeType<CraftingRecipe> crafting, CraftingInput input, Level level) {
		return PolymorphApi.getInstance().getRecipeManager().getPlayerRecipe(pl.containerMenu, crafting, input, level, pl);
	}

	@Override
	public void registerClient() {
		PolymorphTerminalWidget.register();
	}
}
