package com.obscura.storage.menu.workshop;

import net.minecraft.world.inventory.GrindstoneMenu;

/** Grindstone mode: vanilla's {@link GrindstoneMenu}. Its XP orbs appear at the player, see the terminal's menu. */
public class GrindstoneArea extends WorkArea {
	public GrindstoneArea(GrindstoneMenu menu) {
		super(WorkshopMode.GRINDSTONE, menu, 2, 49, 121, 49, 142, 129, 131);
	}
}
