package com.obscura.storage.forge;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;

import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.AttachCapabilitiesEvent;


import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.FluidConnectorBlockEntity;
import com.obscura.storage.forge.fluid.ForgeFluidNetwork;

/** The fluid handler capabilities of the mod's block entities. */
public class ForgeFluidStorages {
	private static final Identifier ID = StorageMod.id("fluids");

	public static void register() {
		AttachCapabilitiesEvent.BlockEntities.BUS.addListener(ForgeFluidStorages::attach);
	}

	private static void attach(AttachCapabilitiesEvent.BlockEntities event) {
		// Fluid Connector: all tanks of its network as one handler
		if (!(event.getObject() instanceof FluidConnectorBlockEntity be))return;
		ForgeItemStorages.Provider<?> provider = new ForgeItemStorages.Provider<>(ForgeCapabilities.FLUID_HANDLER,
				() -> ((ForgeFluidNetwork) be.getNetwork()).handler());
		event.addCapability(ID, provider);
		event.addListener(provider::invalidate);
	}
}
