package com.obscura.storage.fabric.fluid;

import com.obscura.storage.fabric.inventory.Transfer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.fluid.FluidNetwork;

/** The fluid tanks of one network over the Fabric Transfer API. Amounts are droplets. */
public class FabricFluidNetwork extends FluidNetwork {

	public static Tank tankAt(ServerLevel level, BlockPos pos, Direction side) {
		return new Tank(BlockApiCache.create(FluidStorage.SIDED, level, pos), side);
	}

	/** One tank face, looked up through a cache; null while its chunk is not fully loaded or the tank is gone. */
	public static final class Tank implements FluidNetwork.Tank {
		private final BlockApiCache<Storage<FluidVariant>, Direction> cache;
		private final Direction side;

		Tank(BlockApiCache<Storage<FluidVariant>, Direction> cache, Direction side) {
			this.cache = cache;
			this.side = side;
		}

		@Override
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

	/** All loaded tanks as one storage; what the Fluid Connector exposes on its sides. */
	public Storage<FluidVariant> storage() {
		List<Storage<FluidVariant>> l = new ArrayList<>(tanks.size());
		for (Supplier<?> t : tanks) {
			@SuppressWarnings("unchecked")
			Storage<FluidVariant> s = (Storage<FluidVariant>) t.get();
			if (s != null)l.add(s);
		}
		return new CombinedStorage<>(l);
	}

	@Override
	public Map<FluidKey, Long> contents() {
		Map<FluidKey, Long> m = new LinkedHashMap<>();
		for (StorageView<FluidVariant> v : storage()) {
			if (v.isResourceBlank() || v.getAmount() <= 0)continue;
			m.merge(key(v.getResource()), v.getAmount(), Long::sum);
		}
		return m;
	}

	@Override
	public long insert(FluidKey key, long amount, boolean simulate) {
		if (amount <= 0 || key.isEmpty())return 0;
		try (Transaction tx = Transaction.openOuter()) {
			long n = storage().insert(variant(key), amount, tx);
			if (!simulate)tx.commit();
			return n;
		}
	}

	@Override
	public long extract(FluidKey key, long amount, boolean simulate) {
		if (amount <= 0 || key.isEmpty())return 0;
		try (Transaction tx = Transaction.openOuter()) {
			long n = storage().extract(variant(key), amount, tx);
			if (!simulate)tx.commit();
			return n;
		}
	}

	@Override
	public boolean fillCursor(ServerPlayer player, AbstractContainerMenu menu, FluidKey key) {
		Storage<FluidVariant> item = ContainerItemContext.ofPlayerCursor(player, menu).find(FluidStorage.ITEM);
		if (item == null || key.isEmpty())return false;
		FluidVariant v = variant(key);
		Storage<FluidVariant> net = storage();
		try (Transaction tx = Transaction.openOuter()) {
			long available = net.simulateExtract(v, Long.MAX_VALUE, tx);
			long accepted = item.insert(v, available, tx);
			if (accepted <= 0 || net.extract(v, accepted, tx) != accepted)return false;
			tx.commit();
			return true;
		}
	}

	@Override
	public boolean emptyCursor(ServerPlayer player, AbstractContainerMenu menu) {
		Storage<FluidVariant> item = ContainerItemContext.ofPlayerCursor(player, menu).find(FluidStorage.ITEM);
		if (item == null)return false;
		Storage<FluidVariant> net = storage();
		for (StorageView<FluidVariant> view : Transfer.nonEmptyViews(item)) {
			FluidVariant v = view.getResource();
			try (Transaction tx = Transaction.openOuter()) {
				long room = net.simulateInsert(v, view.getAmount(), tx);
				long drained = item.extract(v, room, tx);
				if (drained <= 0 || net.insert(v, drained, tx) != drained)continue;
				tx.commit();
				return true;
			}
		}
		return false;
	}

	public static FluidVariant variant(FluidKey key) {
		return FluidVariant.of(key.fluid(), key.nbt());
	}

	static FluidKey key(FluidVariant v) {
		return new FluidKey(v.getFluid(), v.copyNbt());
	}
}
