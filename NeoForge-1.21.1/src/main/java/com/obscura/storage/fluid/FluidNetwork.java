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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/**
 * The fluid tanks of one network (NeoForge fluid capability). Amounts are millibuckets ({@link #MB} = 1). The
 * loaders each have this class with the same public methods; only {@link #handler()} is NeoForge's own.
 */
public class FluidNetwork {
	/** Native fluid units per millibucket. */
	public static final long MB = 1;

	private final List<Supplier<IFluidHandler>> tanks = new ArrayList<>();
	private final IFluidHandler handler = new Combined();

	public static boolean hasTankAt(Level level, BlockPos pos, BlockState state, Direction side) {
		return level.getCapability(Capabilities.FluidHandler.BLOCK, pos, state, null, side) != null;
	}

	public static Tank tank(ServerLevel level, BlockPos pos, Direction side) {
		return new Tank(BlockCapabilityCache.create(Capabilities.FluidHandler.BLOCK, level, pos, side));
	}

	public static Component name(FluidKey key) {
		return stack(key, 1).getHoverName();
	}

	/** One tank face, looked up through a cache; null while its chunk is not fully loaded or the tank is gone. */
	public static final class Tank implements Supplier<IFluidHandler> {
		private final BlockCapabilityCache<IFluidHandler, Direction> cache;

		private Tank(BlockCapabilityCache<IFluidHandler, Direction> cache) {
			this.cache = cache;
		}

		public BlockPos pos() {
			return cache.pos();
		}

		@Override
		public IFluidHandler get() {
			BlockPos p = cache.pos();
			// Never loads a chunk; one that is only kept in memory is not saved, fluid moved there could be lost
			if (!cache.level().getChunkSource().hasChunk(p.getX() >> 4, p.getZ() >> 4))return null;
			return cache.getCapability();
		}
	}

	public void setTanks(Collection<? extends Supplier<IFluidHandler>> t) {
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

	/** All loaded tanks as one handler; what the Fluid Connector exposes on its sides. */
	public IFluidHandler handler() {
		return handler;
	}

	private List<IFluidHandler> live() {
		List<IFluidHandler> l = new ArrayList<>(tanks.size());
		for (Supplier<IFluidHandler> t : tanks) {
			IFluidHandler h = t.get();
			if (h != null)l.add(h);
		}
		return l;
	}

	public Map<FluidKey, Long> contents() {
		Map<FluidKey, Long> m = new LinkedHashMap<>();
		for (IFluidHandler h : live()) {
			for (int i = 0; i < h.getTanks(); i++) {
				FluidStack s = h.getFluidInTank(i);
				if (!s.isEmpty())m.merge(key(s), (long) s.getAmount(), Long::sum);
			}
		}
		return m;
	}

	public long insert(FluidKey key, long amount, boolean simulate) {
		if (amount <= 0 || key.isEmpty())return 0;
		return handler.fill(stack(key, amount), simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
	}

	public long extract(FluidKey key, long amount, boolean simulate) {
		if (amount <= 0 || key.isEmpty())return 0;
		return handler.drain(stack(key, amount), simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE).getAmount();
	}

	/** Fills the container on the player's cursor (a bucket) with {@code key}. All or nothing. */
	public boolean fillCursor(ServerPlayer player, AbstractContainerMenu menu, FluidKey key) {
		ItemStack carried = menu.getCarried();
		IFluidHandlerItem item = carried.isEmpty() || key.isEmpty() ? null : FluidUtil.getFluidHandler(carried.copyWithCount(1)).orElse(null);
		if (item == null)return false;
		long available = extract(key, Integer.MAX_VALUE, true);
		int accepted = item.fill(stack(key, available), FluidAction.SIMULATE);
		if (accepted <= 0 || extract(key, accepted, true) != accepted)return false;
		if (item.fill(stack(key, accepted), FluidAction.EXECUTE) != accepted)return false;
		extract(key, accepted, false);
		giveResult(player, menu, item.getContainer());
		return true;
	}

	/** Empties the container on the player's cursor into the network. All or nothing. */
	public boolean emptyCursor(ServerPlayer player, AbstractContainerMenu menu) {
		ItemStack carried = menu.getCarried();
		IFluidHandlerItem item = carried.isEmpty() ? null : FluidUtil.getFluidHandler(carried.copyWithCount(1)).orElse(null);
		if (item == null)return false;
		FluidStack in = item.drain(Integer.MAX_VALUE, FluidAction.SIMULATE);
		if (in.isEmpty())return false;
		int room = handler.fill(in, FluidAction.SIMULATE);
		if (room <= 0)return false;
		FluidStack drained = item.drain(in.copyWithAmount(room), FluidAction.SIMULATE);
		if (drained.getAmount() != room)return false;
		drained = item.drain(in.copyWithAmount(room), FluidAction.EXECUTE);
		handler.fill(drained, FluidAction.EXECUTE);
		giveResult(player, menu, item.getContainer());
		return true;
	}

	/** The filled or emptied container replaces one of the cursor's; with more than one there it goes to the inventory. */
	private static void giveResult(ServerPlayer player, AbstractContainerMenu menu, ItemStack result) {
		ItemStack carried = menu.getCarried();
		if (carried.getCount() <= 1) {
			menu.setCarried(result);
		} else {
			carried.shrink(1);
			if (!player.getInventory().add(result))player.drop(result, false);
		}
	}

	static FluidStack stack(FluidKey key, long amount) {
		return new FluidStack(key.fluid().builtInRegistryHolder(), (int) Math.min(Integer.MAX_VALUE, amount), key.components());
	}

	static FluidKey key(FluidStack s) {
		return new FluidKey(s.getFluid(), s.getComponentsPatch());
	}

	/** The loaded tanks as one handler: fills tank by tank, drains one kind of fluid from all of them. */
	private final class Combined implements IFluidHandler {
		@Override
		public int getTanks() {
			int n = 0;
			for (IFluidHandler h : live())n += h.getTanks();
			return n;
		}

		@Override
		public FluidStack getFluidInTank(int tank) {
			for (IFluidHandler h : live()) {
				if (tank < h.getTanks())return h.getFluidInTank(tank);
				tank -= h.getTanks();
			}
			return FluidStack.EMPTY;
		}

		@Override
		public int getTankCapacity(int tank) {
			for (IFluidHandler h : live()) {
				if (tank < h.getTanks())return h.getTankCapacity(tank);
				tank -= h.getTanks();
			}
			return 0;
		}

		@Override
		public boolean isFluidValid(int tank, FluidStack stack) {
			for (IFluidHandler h : live()) {
				if (tank < h.getTanks())return h.isFluidValid(tank, stack);
				tank -= h.getTanks();
			}
			return false;
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (resource.isEmpty())return 0;
			int left = resource.getAmount();
			for (IFluidHandler h : live()) {
				if (left <= 0)break;
				left -= h.fill(resource.copyWithAmount(left), action);
			}
			return resource.getAmount() - left;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			if (resource.isEmpty())return FluidStack.EMPTY;
			int left = resource.getAmount();
			for (IFluidHandler h : live()) {
				if (left <= 0)break;
				left -= h.drain(resource.copyWithAmount(left), action).getAmount();
			}
			int got = resource.getAmount() - left;
			return got <= 0 ? FluidStack.EMPTY : resource.copyWithAmount(got);
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			for (IFluidHandler h : live()) {
				FluidStack first = h.drain(maxDrain, FluidAction.SIMULATE);
				if (!first.isEmpty())return drain(first.copyWithAmount(maxDrain), action);
			}
			return FluidStack.EMPTY;
		}
	}
}
