package com.obscura.storage.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import com.obscura.storage.Content;

/** The item storages the mod's block entities expose. */
public class FabricItemStorages {

	public static void register() {
		ItemStorage.SIDED.registerForBlockEntity((be, side) -> InventoryStorage.of(be.getInv(), side), Content.filingCabinetTile.get());
		ItemStorage.SIDED.registerForBlockEntity((be, side) -> be.getItemStorage(side), Content.invInterfaceTile.get());
		// Shulker Dock: 27 slots while a box is docked, 0 otherwise (Fabric resizes the wrapper per lookup)
		ItemStorage.SIDED.registerForBlockEntity((be, side) -> InventoryStorage.of(be.getInv(), side), Content.shulkerDockTile.get());
	}
}
