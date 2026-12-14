package com.obscura.storage.neoforge.service;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;

import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.fluid.FluidNetwork;
import com.obscura.storage.neoforge.fluid.NeoForgeFluidNetwork;
import com.obscura.storage.platform.services.IFluidHelper;

public class NeoForgeFluidHelper implements IFluidHelper {
	@Override
	public long unitsPerMb() {
		return 1;
	}

	@Override
	public FluidNetwork create() {
		return new NeoForgeFluidNetwork();
	}

	@Override
	public boolean hasTankAt(Level level, BlockPos pos, BlockState state, Direction side) {
		return level.getCapability(Capabilities.FluidHandler.BLOCK, pos, state, null, side) != null;
	}

	@Override
	public FluidNetwork.Tank tank(ServerLevel level, BlockPos pos, Direction side) {
		return NeoForgeFluidNetwork.tankAt(level, pos, side);
	}

	@Override
	public Component name(FluidKey key) {
		return NeoForgeFluidNetwork.stack(key, 1).getHoverName();
	}
}
