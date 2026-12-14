package com.obscura.storage.fabric.service;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;

import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.fluid.FluidNetwork;
import com.obscura.storage.fabric.fluid.FabricFluidNetwork;
import com.obscura.storage.platform.services.IFluidHelper;

public class FabricFluidHelper implements IFluidHelper {
	@Override
	public long unitsPerMb() {
		return FluidConstants.BUCKET / 1000;
	}

	@Override
	public FluidNetwork create() {
		return new FabricFluidNetwork();
	}

	@Override
	public boolean hasTankAt(Level level, BlockPos pos, BlockState state, Direction side) {
		return FluidStorage.SIDED.find(level, pos, state, null, side) != null;
	}

	@Override
	public FluidNetwork.Tank tank(ServerLevel level, BlockPos pos, Direction side) {
		return FabricFluidNetwork.tankAt(level, pos, side);
	}

	@Override
	public Component name(FluidKey key) {
		return FluidVariantAttributes.getName(FabricFluidNetwork.variant(key));
	}
}
