package com.obscura.storage.neoforge;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import com.obscura.storage.neoforge.transfer.ContainerResourceHandler;
import com.obscura.storage.neoforge.transfer.LegacyItemHandler;

import com.obscura.storage.Content;
import com.obscura.storage.neoforge.inventory.NeoForgeCrateContainer;
import com.obscura.storage.neoforge.inventory.NeoForgeNetworkHandler;

/** The item handler capabilities of the mod's block entities. */
public class NeoForgeItemStorages {

	public static void register(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.Item.BLOCK, Content.openCrateBE.get(), (be, side) -> ((NeoForgeCrateContainer) be).handler());
		event.registerBlockEntity(Capabilities.Item.BLOCK, Content.connectorBE.get(), (be, side) -> new LegacyItemHandler(new NeoForgeNetworkHandler(be)));
		event.registerBlockEntity(Capabilities.Item.BLOCK, Content.invInterfaceBE.get(), (be, side) -> new LegacyItemHandler(new NeoForgeNetworkHandler(be)));
		event.registerBlockEntity(Capabilities.Item.BLOCK, Content.filingCabinetBE.get(), (be, side) -> new ContainerResourceHandler(be.getInv()));
		// Shulker Dock: 27 slots while a box is docked, 0 otherwise (the wrapper reads the size live)
		event.registerBlockEntity(Capabilities.Item.BLOCK, Content.shulkerDockBE.get(), (be, side) -> new ContainerResourceHandler(be.getInv()));
		event.registerBlockEntity(Capabilities.Item.BLOCK, Content.invProxyBE.get(), (be, side) -> new LegacyItemHandler(new NeoForgeNetworkHandler(be)));
	}
}
