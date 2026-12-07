package com.obscura.storage.fluid;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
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

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

/**
 * The fluid tanks of one network (Fabric Transfer API). Amounts are droplets, {@link #MB} per millibucket. The
 * loaders each have this class with the same public methods; only {@link #storage()} is Fabric's own.
 */
public class FluidNetwork {
	/** Native fluid units per millibucket: 81 droplets. */
	public static final long MB = FluidConstants.BUCKET / 1000;

	private final List<Supplier<Storage<FluidVariant>>> tanks = new ArrayList<>();

	public static boolean hasTankAt(Level level, BlockPos pos, BlockState state, Direction side) {
		return FluidStorage.SIDED.find(level, pos, state, null, side) != null;
	}

	public static Tank tank(ServerLevel level, BlockPos pos, Direction side) {
		return new Tank(BlockApiCache.create(FluidStorage.SIDED, level, pos), side);
	}

	public static Component name(FluidKey key) {
		return FluidVariantAttributes.getName(variant(key));
	}

	/** One tank face, looked up through a cache; null while its chunk is not fully loaded or the tank is gone. */
	public static final class Tank implements Supplier<Storage<FluidVariant>> {
		private final BlockApiCache<Storage<FluidVariant>, Direction> cache;
		private final Direction side;

		private Tank(BlockApiCache<Storage<FluidVariant>, Direction> cache, Direction side) {
			this.cache = cache;
			this.side = side;
		}

		public BlockPos pos() {
			return cache.getPos();
		}

		@Override
		public Storage<FluidVariant> get() {
			BlockPos p = cache.getPos();
			// Never loads a chunk; one that is only kept in memory is not saved, fluid moved there could be lost
			if (!cache.getWorld().getChunkSource().hasChunk(p.getX() >> 4, p.getZ() >> 4))return null;
			return cache.find(side);
		}
	}

	public void setTanks(Collection<? extends Supplier<Storage<FluidVariant>>> t) {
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

	/** All loaded tanks as one storage; what the Fluid Connector exposes on its sides. */
	public Storage<FluidVariant> storage() {
		List<Storage<FluidVariant>> l = new ArrayList<>(tanks.size());
		for (Supplier<Storage<FluidVariant>> t : tanks) {
			Storage<FluidVariant> s = t.get();
			if (s != null)l.add(s);
		}
		return new CombinedStorage<>(l);
	}

	public Map<FluidKey, Long> contents() {
		Map<FluidKey, Long> m = new LinkedHashMap<>();
		for (StorageView<FluidVariant> v : storage()) {
			if (v.isResourceBlank() || v.getAmount() <= 0)continue;
			m.merge(key(v.getResource()), v.getAmount(), Long::sum);
		}
		return m;
	}

	public long insert(FluidKey key, long amount, boolean simulate) {
		if (amount <= 0 || key.isEmpty())return 0;
		try (Transaction tx = Transaction.openOuter()) {
			long n = storage().insert(variant(key), amount, tx);
			if (!simulate)tx.commit();
			return n;
		}
	}

	public long extract(FluidKey key, long amount, boolean simulate) {
		if (amount <= 0 || key.isEmpty())return 0;
		try (Transaction tx = Transaction.openOuter()) {
			long n = storage().extract(variant(key), amount, tx);
			if (!simulate)tx.commit();
			return n;
		}
	}

	/** Fills the container on the player's cursor (a bucket) with {@code key}. All or nothing. */
	public boolean fillCursor(ServerPlayer player, AbstractContainerMenu menu, FluidKey key) {
		Storage<FluidVariant> item = ContainerItemContext.ofPlayerCursor(player, menu).find(FluidStorage.ITEM);
		if (item == null || key.isEmpty())return false;
		FluidVariant v = variant(key);
		Storage<FluidVariant> net = storage();
		try (Transaction tx = Transaction.openOuter()) {
			long available = StorageUtil.simulateExtract(net, v, Long.MAX_VALUE, tx);
			long accepted = item.insert(v, available, tx);
			if (accepted <= 0 || net.extract(v, accepted, tx) != accepted)return false;
			tx.commit();
			return true;
		}
	}

	/** Empties the container on the player's cursor into the network. All or nothing. */
	public boolean emptyCursor(ServerPlayer player, AbstractContainerMenu menu) {
		Storage<FluidVariant> item = ContainerItemContext.ofPlayerCursor(player, menu).find(FluidStorage.ITEM);
		if (item == null)return false;
		Storage<FluidVariant> net = storage();
		for (StorageView<FluidVariant> view : item.nonEmptyViews()) {
			FluidVariant v = view.getResource();
			try (Transaction tx = Transaction.openOuter()) {
				long room = StorageUtil.simulateInsert(net, v, view.getAmount(), tx);
				long drained = item.extract(v, room, tx);
				if (drained <= 0 || net.insert(v, drained, tx) != drained)continue;
				tx.commit();
				return true;
			}
		}
		return false;
	}

	static FluidVariant variant(FluidKey key) {
		return FluidVariant.of(key.fluid(), key.components());
	}

	static FluidKey key(FluidVariant v) {
		return new FluidKey(v.getFluid(), v.getComponents());
	}
}
