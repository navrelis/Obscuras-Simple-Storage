package com.obscura.storage.fluid;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.platform.services.IFluidHelper;

/**
 * The fluid tanks of one network. Amounts are the loader's native units, {@link #MB} per millibucket (81 droplets on
 * Fabric, 1 mB on NeoForge).
 */
public abstract class FluidNetwork {
	/** Native fluid units per millibucket. */
	public static final long MB = IFluidHelper.INSTANCE.unitsPerMb();

	/** Each supplies the loader's tank storage, or null while it cannot be used. */
	protected final List<Supplier<?>> tanks = new ArrayList<>();

	public static FluidNetwork create() {
		return IFluidHelper.INSTANCE.create();
	}

	public static boolean hasTankAt(Level level, BlockPos pos, BlockState state, Direction side) {
		return IFluidHelper.INSTANCE.hasTankAt(level, pos, state, side);
	}

	public static Tank tank(ServerLevel level, BlockPos pos, Direction side) {
		return IFluidHelper.INSTANCE.tank(level, pos, side);
	}

	public static Component name(FluidKey key) {
		return IFluidHelper.INSTANCE.name(key);
	}

	/** One tank face of a block. */
	public interface Tank extends Supplier<Object> {
		BlockPos pos();
	}

	public void setTanks(Collection<? extends Supplier<?>> t) {
		tanks.clear();
		tanks.addAll(t);
	}

	public int tankCount() {
		return tanks.size();
	}

	/** Positions of the tanks that are blocks (the highlight shows them). */
	public List<BlockPos> tankPositions() {
		List<BlockPos> l = new ArrayList<>(tanks.size());
		for (var t : tanks) {
			if (t instanceof Tank k)l.add(k.pos());
		}
		return l;
	}

	public abstract Map<FluidKey, Long> contents();

	public abstract long insert(FluidKey key, long amount, boolean simulate);

	public abstract long extract(FluidKey key, long amount, boolean simulate);

	/** Fills the container on the player's cursor (a bucket) with {@code key}. All or nothing. */
	public abstract boolean fillCursor(ServerPlayer player, AbstractContainerMenu menu, FluidKey key);

	/** Empties the container on the player's cursor into the network. All or nothing. */
	public abstract boolean emptyCursor(ServerPlayer player, AbstractContainerMenu menu);
}
