package com.obscura.storage.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Player;

import com.obscura.storage.StorageMod;

/** Opens the screen of an accessory mod from a terminal. The mods are only reached by reflection: no dependency on them. */
public final class AccessoryScreens {
	private AccessoryScreens() {}

	/** Accessories' own screen: its client helper sends the open request to the server. */
	public static void openAccessories() {
		try {
			Class.forName("io.wispforest.accessories.client.AccessoriesClient").getMethod("attemptToOpenScreen").invoke(null);
		} catch (ReflectiveOperationException | LinkageError e) {
			StorageMod.LOGGER.warn("Could not open the Accessories screen", e);
		}
	}

	/** Trinkets has no screen of its own: its slots are in the inventory screen, so the terminal closes and that opens. */
	public static void openInventory(Player player) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null)mc.player.closeContainer();
		mc.gui.setScreen(new InventoryScreen(player));
	}
}
