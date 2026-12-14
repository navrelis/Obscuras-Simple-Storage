package com.obscura.storage.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import com.obscura.storage.Content;
import com.obscura.storage.fabric.inventory.FabricNetworkHandler;

/** The item storages the mod's block entities expose. */
public class FabricItemStorages {

	public static void register() {
		ItemStorage.SIDED.registerForBlockEntity((be, side) -> FabricNetworkHandler.of(be), Content.connectorBE.get());
		ItemStorage.SIDED.registerForBlockEntity((be, side) -> FabricNetworkHandler.of(be), Content.invInterfaceBE.get());
		ItemStorage.SIDED.registerForBlockEntity((be, side) -> ContainerStorage.of(be.getInv(), side), Content.filingCabinetBE.get());
		// Shulker Dock: 27 slots while a box is docked, 0 otherwise (Fabric resizes the wrapper per lookup)
		ItemStorage.SIDED.registerForBlockEntity((be, side) -> ContainerStorage.of(be.getInv(), side), Content.shulkerDockBE.get());
		ItemStorage.SIDED.registerForBlockEntity((be, side) -> FabricNetworkHandler.of(be), Content.invProxyBE.get());
	}
}
