package com.obscura.storage.menu.workshop;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** An upgrade slot of the Workshop Terminal: takes one block of its mode, nothing else. */
public class UpgradeSlot extends Slot {
	public final WorkshopMode mode;

	public UpgradeSlot(Container upgrades, WorkshopMode mode, int x, int y) {
		super(upgrades, mode.upgradeSlot(), x, y, Slot.Section.CONTAINER);
		this.mode = mode;
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		return mode.isUpgrade(stack);
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}
}
