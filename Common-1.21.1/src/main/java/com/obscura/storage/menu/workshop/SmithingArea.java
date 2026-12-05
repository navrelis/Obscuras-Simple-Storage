package com.obscura.storage.menu.workshop;

import net.minecraft.world.inventory.SmithingMenu;

/** Smithing mode: vanilla's {@link SmithingMenu}. */
public class SmithingArea extends WorkArea {
	public SmithingArea(SmithingMenu menu) {
		super(WorkshopMode.SMITHING, menu, 3, 8, 136, 26, 136, 44, 136, 98, 136);
	}
}
