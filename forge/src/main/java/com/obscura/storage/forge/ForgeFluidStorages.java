package com.obscura.storage.forge;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.FluidConnectorBlockEntity;
import com.obscura.storage.forge.fluid.ForgeFluidNetwork;

/** The fluid handlers the mod's block entities expose. */
public class ForgeFluidStorages {
	private static final ResourceLocation CAP_ID = StorageMod.id("fluid_connector_fluids");

	public static void register(IEventBus forge) {
		// Fluid Connector: all tanks of its network as one handler (Fabric: FluidStorage.SIDED)
		forge.addGenericListener(BlockEntity.class, ForgeFluidStorages::attach);
	}

	/** Forge: the Fluid Connector's fluid capability, attached (its block entity is shared with Fabric). */
	public static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
		if (!(event.getObject() instanceof FluidConnectorBlockEntity be))return;
		ICapabilityProvider p = new ICapabilityProvider() {
			private final LazyOptional<IFluidHandler> cap = LazyOptional.of(() -> ((ForgeFluidNetwork) be.getNetwork()).handler());

			@Override
			public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> c, @Nullable Direction side) {
				return c == ForgeCapabilities.FLUID_HANDLER && !be.isRemoved() ? cap.cast() : LazyOptional.empty();
			}
		};
		event.addCapability(CAP_ID, p);
	}
}
