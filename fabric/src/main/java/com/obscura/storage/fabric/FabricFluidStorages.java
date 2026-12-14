package com.obscura.storage.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;

import com.obscura.storage.Content;
import com.obscura.storage.fabric.fluid.FabricFluidNetwork;

/** The fluid storages the mod's block entities expose. */
public class FabricFluidStorages {

	public static void register() {
		// Fluid Connector: all tanks of its network as one storage
		FluidStorage.SIDED.registerForBlockEntity((be, side) -> ((FabricFluidNetwork) be.getNetwork()).storage(), Content.fluidConnectorTile.get());
	}
}
