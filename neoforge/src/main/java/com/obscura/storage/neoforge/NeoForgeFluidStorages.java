package com.obscura.storage.neoforge;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import com.obscura.storage.Content;
import com.obscura.storage.neoforge.transfer.LegacyFluidHandler;
import com.obscura.storage.neoforge.fluid.NeoForgeFluidNetwork;

/** The fluid handler capabilities of the mod's block entities. */
public class NeoForgeFluidStorages {

	public static void register(RegisterCapabilitiesEvent event) {
		// Fluid Connector: all tanks of its network as one handler
		event.registerBlockEntity(Capabilities.Fluid.BLOCK, Content.fluidConnectorBE.get(), (be, side) -> new LegacyFluidHandler(((NeoForgeFluidNetwork) be.getNetwork()).handler()));
	}
}
