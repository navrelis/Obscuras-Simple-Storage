package com.obscura.storage.screen;

import java.util.List;

import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.recipebook.GhostSlots;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.gui.screens.recipebook.SearchRecipeBookCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.recipebook.PlaceRecipeHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;

import com.obscura.storage.menu.CraftingTerminalMenu;

/** Vanilla's {@code CraftingRecipeBookComponent}, which only takes an {@code AbstractCraftingMenu}. */
public class TerminalRecipeBookComponent extends RecipeBookComponent<CraftingTerminalMenu> {
	private static final WidgetSprites FILTER_BUTTON_SPRITES = new WidgetSprites(
			Identifier.withDefaultNamespace("recipe_book/filter_enabled"),
			Identifier.withDefaultNamespace("recipe_book/filter_disabled"),
			Identifier.withDefaultNamespace("recipe_book/filter_enabled_highlighted"),
			Identifier.withDefaultNamespace("recipe_book/filter_disabled_highlighted"));
	private static final Component ONLY_CRAFTABLES_TOOLTIP = Component.translatable("gui.recipebook.toggleRecipes.craftable");
	private static final List<RecipeBookComponent.TabInfo> TABS = List.of(
			new RecipeBookComponent.TabInfo(SearchRecipeBookCategory.CRAFTING),
			new RecipeBookComponent.TabInfo(Items.IRON_AXE, Items.GOLDEN_SWORD, RecipeBookCategories.CRAFTING_EQUIPMENT),
			new RecipeBookComponent.TabInfo(Items.BRICKS, RecipeBookCategories.CRAFTING_BUILDING_BLOCKS),
			new RecipeBookComponent.TabInfo(Items.LAVA_BUCKET, Items.APPLE, RecipeBookCategories.CRAFTING_MISC),
			new RecipeBookComponent.TabInfo(Items.REDSTONE, RecipeBookCategories.CRAFTING_REDSTONE));

	public TerminalRecipeBookComponent(CraftingTerminalMenu menu) {
		super(menu, TABS);
	}

	@Override
	protected boolean isCraftingSlot(Slot slot) {
		return menu.getCraftingResultSlot() == slot || menu.getInputGridSlots().contains(slot);
	}

	@Override
	protected void fillGhostRecipe(GhostSlots ghostSlots, RecipeDisplay recipeDisplay, ContextMap contextMap) {
		ghostSlots.setResult(menu.getCraftingResultSlot(), contextMap, recipeDisplay.result());
		List<Slot> grid = menu.getInputGridSlots();
		if (recipeDisplay instanceof ShapedCraftingRecipeDisplay shaped) {
			PlaceRecipeHelper.placeRecipe(3, 3, shaped.width(), shaped.height(), shaped.ingredients(),
					(slotDisplay, index, x, y) -> ghostSlots.setInput(grid.get(index), contextMap, slotDisplay));
		} else if (recipeDisplay instanceof ShapelessCraftingRecipeDisplay shapeless) {
			for (int i = 0; i < Math.min(shapeless.ingredients().size(), grid.size()); i++) {
				ghostSlots.setInput(grid.get(i), contextMap, shapeless.ingredients().get(i));
			}
		}
	}

	@Override
	protected WidgetSprites getFilterButtonTextures() {
		return FILTER_BUTTON_SPRITES;
	}

	@Override
	protected Component getRecipeFilterName() {
		return ONLY_CRAFTABLES_TOOLTIP;
	}

	@Override
	protected void selectMatchingRecipes(RecipeCollection recipeCollection, StackedItemContents contents) {
		recipeCollection.selectRecipes(contents, display -> display instanceof ShapedCraftingRecipeDisplay shaped ? shaped.width() <= 3 && shaped.height() <= 3
				: display instanceof ShapelessCraftingRecipeDisplay shapeless && shapeless.ingredients().size() <= 9);
	}
}
