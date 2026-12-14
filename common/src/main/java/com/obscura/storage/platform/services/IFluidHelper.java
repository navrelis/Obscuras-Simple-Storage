package com.obscura.storage.platform.services;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.fluid.FluidNetwork;
import com.obscura.storage.platform.Services;

/** The loader's fluid storages; the facade is {@link FluidNetwork}. */
public interface IFluidHelper {
	IFluidHelper INSTANCE = Services.load(IFluidHelper.class);

	/** The loader's native fluid units per millibucket. */
	long unitsPerMb();

	/** A network without tanks. */
	FluidNetwork create();

	boolean hasTankAt(Level level, BlockPos pos, BlockState state, Direction side);

	FluidNetwork.Tank tank(ServerLevel level, BlockPos pos, Direction side);

	Component name(FluidKey key);
}
