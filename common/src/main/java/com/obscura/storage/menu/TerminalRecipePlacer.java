package com.obscura.storage.menu;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.recipebook.PlaceRecipeHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.RecipeBookMenu.PostPlaceAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import com.obscura.storage.block.entity.CraftingTerminalBlockEntity;
import com.obscura.storage.inventory.StoredItemStack;

/**
 * Vanilla's {@code ServerPlaceRecipe}, which can no longer be extended, with the network as a second source of
 * ingredients and a grid that is emptied into the network.
 */
class TerminalRecipePlacer {
	private final CraftingTerminalMenu menu;
	private final CraftingTerminalBlockEntity te;
	private final Inventory inventory;

	public TerminalRecipePlacer(CraftingTerminalMenu menu, CraftingTerminalBlockEntity te, Inventory inventory) {
		this.menu = menu;
		this.te = te;
		this.inventory = inventory;
	}

	public PostPlaceAction place(RecipeHolder<CraftingRecipe> recipe, boolean useMaxItems, boolean creative) {
		if (!creative && !testClearGrid())return PostPlaceAction.NOTHING;
		StackedItemContents contents = new StackedItemContents();
		inventory.fillStackedContents(contents);
		menu.fillCraftSlotsStackedContents(contents);
		PostPlaceAction action = PostPlaceAction.NOTHING;
		if (contents.canCraft(recipe.value(), null)) {
			placeRecipe(recipe, contents, useMaxItems);
		} else {
			clearGrid();
			action = PostPlaceAction.PLACE_GHOST_RECIPE;
		}
		inventory.setChanged();
		return action;
	}

	private void placeRecipe(RecipeHolder<CraftingRecipe> recipe, StackedItemContents contents, boolean useMaxItems) {
		List<Slot> grid = menu.getInputGridSlots();
		boolean matches = menu.recipeMatches(recipe);
		int biggest = contents.getBiggestCraftableStack(recipe.value(), null);
		if (matches) {
			for (Slot slot : grid) {
				ItemStack stack = slot.getItem();
				if (!stack.isEmpty() && Math.min(biggest, stack.getMaxStackSize()) < stack.getCount() + 1)return;
			}
		}

		int amount = amountToCraft(biggest, matches, useMaxItems);
		List<Holder<Item>> picked = new ArrayList<>();
		if (!contents.canCraft(recipe.value(), amount, picked::add))return;
		int clamped = amount;
		for (Holder<Item> item : picked)clamped = Math.min(clamped, item.value().getDefaultMaxStackSize());
		if (clamped != amount) {
			picked.clear();
			if (!contents.canCraft(recipe.value(), clamped, picked::add))return;
		}

		clearGrid();
		int count = clamped;
		PlaceRecipeHelper.placeRecipe(3, 3, recipe.value(), recipe.value().placementInfo().slotsToIngredientIndex(), (ingredient, index, x, y) -> {
			if (ingredient != -1) {
				int left = count;
				while (left > 0) {
					left = moveItemToGrid(grid.get(index), picked.get(ingredient), left);
					if (left == -1)return;
				}
			}
		});
	}

	private int amountToCraft(int biggest, boolean matches, boolean useMaxItems) {
		if (useMaxItems)return biggest;
		if (!matches)return 1;
		int least = Integer.MAX_VALUE;
		for (Slot slot : menu.getInputGridSlots()) {
			ItemStack stack = slot.getItem();
			if (!stack.isEmpty() && least > stack.getCount())least = stack.getCount();
		}
		return least != Integer.MAX_VALUE ? least + 1 : least;
	}

	private int moveItemToGrid(Slot slotToFill, Holder<Item> item, int count) {
		int inInv = inventory.findSlotMatchingCraftingIngredient(item, slotToFill.getItem());
		if (inInv != -1) {
			final ItemStack itemStack2 = inventory.getItem(inInv);
			int k;
			if (count < itemStack2.getCount()) {
				inventory.removeItem(inInv, count);
				k = count;
			} else {
				inventory.removeItemNoUpdate(inInv);
				k = itemStack2.getCount();
			}
			if (slotToFill.getItem().isEmpty()) {
				slotToFill.set(itemStack2.copyWithCount(k));
			} else {
				slotToFill.getItem().grow(k);
			}
			return count - k;
		} else if(this.te != null) {
			StoredItemStack st = this.te.pullStack(new StoredItemStack(new ItemStack(item)), 1);
			if(st != null) {
				if (slotToFill.getItem().isEmpty()) {
					slotToFill.set(st.getActualStack());
				} else if (ItemStack.isSameItemSameComponents(slotToFill.getItem(), st.getStack())) {
					slotToFill.getItem().grow((int) st.getQuantity());
				} else {
					// Only grow the grid stack by the same item; anything else goes back
					this.te.pushOrDrop(st.getActualStack());
					return -1;
				}
				return -1;
			}
		}
		return -1;
	}

	private void clearGrid() {
		this.te.clear(inventory.player);
		this.menu.clearCraftingContent();
	}

	/** Vanilla's check that the grid's content still fits into the inventory. */
	private boolean testClearGrid() {
		List<ItemStack> rest = new ArrayList<>();
		int free = 0;
		for (ItemStack stack : inventory.getNonEquipmentItems()) {
			if (stack.isEmpty())free++;
		}
		for (Slot slot : menu.getInputGridSlots()) {
			ItemStack stack = slot.getItem().copy();
			if (stack.isEmpty() || inventory.getSlotWithRemainingSpace(stack) != -1)continue;
			if (rest.size() > free)return false;
			for (ItemStack other : rest) {
				if (ItemStack.isSameItem(other, stack) && other.getCount() != other.getMaxStackSize()
						&& other.getCount() + stack.getCount() <= other.getMaxStackSize()) {
					other.grow(stack.getCount());
					stack.setCount(0);
					break;
				}
			}
			if (!stack.isEmpty()) {
				if (rest.size() >= free)return false;
				rest.add(stack);
			}
		}
		return true;
	}
}
