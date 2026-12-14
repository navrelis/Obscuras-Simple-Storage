package com.obscura.storage.forge.service;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;



import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.fluid.FluidNetwork;
import com.obscura.storage.forge.fluid.ForgeFluidNetwork;
import com.obscura.storage.platform.services.IFluidHelper;

public class ForgeFluidHelper implements IFluidHelper {
	@Override
	public long unitsPerMb() {
		return 1;
	}

	@Override
	public FluidNetwork create() {
		return new ForgeFluidNetwork();
	}

	@Override
	public boolean hasTankAt(Level level, BlockPos pos, BlockState state, Direction side) {
		return ForgeFluidNetwork.find(level, pos, state, side) != null;
	}

	@Override
	public FluidNetwork.Tank tank(ServerLevel level, BlockPos pos, Direction side) {
		return ForgeFluidNetwork.tankAt(level, pos, side);
	}

	@Override
	public Component name(FluidKey key) {
		return ForgeFluidNetwork.stack(key, 1).getDisplayName();
	}
}
