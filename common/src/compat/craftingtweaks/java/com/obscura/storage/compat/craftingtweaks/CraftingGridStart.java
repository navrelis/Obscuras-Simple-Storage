package com.obscura.storage.compat.craftingtweaks;

import java.util.function.Function;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

import com.obscura.storage.menu.CraftingTerminalMenu;

/**
 * Named by craftingtweaks/grids/crafting_terminal.json: Crafting Tweaks loads it by
 * name and asks where the crafting grid starts in the menu (it follows the storage slots, whose count varies).
 * Needs no Crafting Tweaks class, so the mod runs the same without it.
 */
public class CraftingGridStart implements Function<AbstractContainerMenu, Integer> {
	@Override
	public Integer apply(AbstractContainerMenu menu) {
		for (Slot s : menu.slots) {
			if (s instanceof CraftingTerminalMenu.SlotCrafting)return s.index;
		}
		return 0;
	}
}
