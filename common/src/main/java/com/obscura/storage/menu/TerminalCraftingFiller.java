package com.obscura.storage.menu;

import net.minecraft.world.item.Item;
import net.minecraft.core.Holder;
import java.util.Optional;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;

import com.obscura.storage.block.entity.CraftingTerminalBlockEntity;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.util.TerminalSyncManager;


public class TerminalCraftingFiller {
	private static final int GRID_SIZE = 3;
	private CraftingTerminalBlockEntity te;
	private Player player;
	private Map<Item, List<ItemStack>> allItems = new HashMap<>();
	private TerminalSyncManager sync;

	public TerminalCraftingFiller(CraftingTerminalBlockEntity te, Player player, TerminalSyncManager sync) {
		this.te = te;
		this.player = player;
		this.sync = sync;
	}

	public void placeRecipe(Recipe<?> recipe) {
		int rw;
		if (recipe instanceof ShapedRecipe sr) {
			rw = sr.getWidth();
		} else {
			int cnt = recipe.placementInfo().ingredients().size();
			if (cnt == 1) {
				rw = 1;
			} else if (cnt <= 4) {
				rw = 2;
			} else {
				rw = 3;
			}
		}
		// A shaped recipe keeps its empty places, every other one lists its ingredients only
		List<Optional<Ingredient>> ings = recipe instanceof ShapedRecipe sr ? sr.getIngredients() : recipe.placementInfo().ingredients().stream().map(Optional::of).toList();
		// Validate the layout before touching the grid or pulling anything: every ingredient index
		// must map into the 3x3 crafting grid.
		if (rw < 1 || rw > GRID_SIZE || (ings.size() + rw - 1) / rw > GRID_SIZE)return;
		te.clear(player);
		sync.fillCraftingFiller(this);
		for (var i : player.getInventory().getNonEquipmentItems()) {
			accountStack(i);
		}
		for (int i = 0; i < ings.size(); i++) {
			if (ings.get(i).isEmpty())continue;
			Ingredient ingr = ings.get(i).get();
			int x = i % rw;
			int y = i / rw;
			if (x >= GRID_SIZE || y >= GRID_SIZE)break;
			boolean filled = false;
			for (Holder<Item> v : ingr.items().toList()) {
				var lst = allItems.get(v.value());
				if (lst != null) {
					for (var item : lst) {
						if (ingr.test(item)) {
							var pull = te.pullStack(new StoredItemStack(item), 1);
							if (pull != null) {
								filled = true;
								te.setCraftSlot(x, y, pull.getActualStack());
								break;
							} else {
								int id = player.getInventory().findSlotMatchingItem(item);
								if (id != -1) {
									te.setCraftSlot(x, y, player.getInventory().removeItem(id, 1));
									filled = true;
									break;
								}
							}
						}
					}
					if (filled)break;
				}
			}
		}
	}

	public void accountStack(ItemStack st) {
		if (st.has(DataComponents.CUSTOM_NAME))return;
		allItems.computeIfAbsent(st.getItem(), __ -> new ArrayList<>()).add(st);
	}
}
