package com.obscura.storage.neoforge;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

import com.obscura.storage.Content;
import com.obscura.storage.neoforge.inventory.NeoForgeCrateContainer;
import com.obscura.storage.neoforge.inventory.NeoForgeNetworkHandler;

/** The item handler capabilities of the mod's block entities. */
public class NeoForgeItemStorages {

	public static void register(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.openCrateBE.get(), (be, side) -> new InvWrapper((NeoForgeCrateContainer) be));
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.connectorBE.get(), (be, side) -> new NeoForgeNetworkHandler(be));
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.invInterfaceBE.get(), (be, side) -> new NeoForgeNetworkHandler(be));
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.filingCabinetBE.get(), (be, side) -> new InvWrapper(be.getInv()));
		// Shulker Dock: 27 slots while a box is docked, 0 otherwise (InvWrapper reads the size live)
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.shulkerDockBE.get(), (be, side) -> new InvWrapper(be.getInv()));
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.invProxyBE.get(), (be, side) -> new NeoForgeNetworkHandler(be));
	}
}
