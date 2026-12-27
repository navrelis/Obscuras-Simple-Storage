package com.obscura.storage.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Player;

/** Opens the screen of an accessory mod from a terminal. */
public final class AccessoryScreens {
	private AccessoryScreens() {}

	/** Trinkets has no screen of its own: its slots are in the inventory screen, so the terminal closes and that opens. */
	public static void openInventory(Player player) {
		Minecraft.getInstance().player.closeContainer();
		Minecraft.getInstance().setScreen(new InventoryScreen(player));
	}
}
