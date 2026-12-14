package com.obscura.storage.neoforge.fluid;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Prediction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import com.obscura.storage.neoforge.transfer.IFluidHandler;
import com.obscura.storage.neoforge.transfer.IFluidHandler.FluidAction;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

import com.obscura.storage.neoforge.transfer.TransferFluidHandler;
import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.fluid.FluidNetwork;

/** The fluid tanks of one network over the NeoForge fluid capability. Amounts are millibuckets. */
public class NeoForgeFluidNetwork extends FluidNetwork {
	private final IFluidHandler handler = new Combined();

	public static Tank tankAt(ServerLevel level, BlockPos pos, Direction side) {
		return new Tank(BlockCapabilityCache.create(Capabilities.Fluid.BLOCK, level, pos, side));
	}

	/** One tank face, looked up through a cache; null while its chunk is not fully loaded or the tank is gone. */
	public static final class Tank implements FluidNetwork.Tank {
		private final BlockCapabilityCache<ResourceHandler<FluidResource>, Direction> cache;

		Tank(BlockCapabilityCache<ResourceHandler<FluidResource>, Direction> cache) {
			this.cache = cache;
		}

		@Override
		public BlockPos pos() {
			return cache.pos();
		}

		@Override
		public IFluidHandler get() {
			BlockPos p = cache.pos();
			// Never loads a chunk; one that is only kept in memory is not saved, fluid moved there could be lost
			if (!cache.level().getChunkSource().hasChunk(p.getX() >> 4, p.getZ() >> 4))return null;
			return TransferFluidHandler.of(cache.getCapability());
		}
	}

	/** All loaded tanks as one handler; what the Fluid Connector exposes on its sides. */
	public IFluidHandler handler() {
		return handler;
	}

	private List<IFluidHandler> live() {
		List<IFluidHandler> l = new ArrayList<>(tanks.size());
		for (Supplier<?> t : tanks) {
			IFluidHandler h = (IFluidHandler) t.get();
			if (h != null)l.add(h);
		}
		return l;
	}

	@Override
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

	@Override
	public long insert(FluidKey key, long amount, boolean simulate) {
		if (amount <= 0 || key.isEmpty())return 0;
		return handler.fill(stack(key, amount), simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
	}

	@Override
	public long extract(FluidKey key, long amount, boolean simulate) {
		if (amount <= 0 || key.isEmpty())return 0;
		return handler.drain(stack(key, amount), simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE).getAmount();
	}

	@Override
	public boolean fillCursor(ServerPlayer player, AbstractContainerMenu menu, FluidKey key) {
		ItemStack carried = menu.getCarried();
		if (carried.isEmpty() || key.isEmpty())return false;
		SimpleContainer slot = new SimpleContainer(carried.copyWithCount(1));
		IFluidHandler item = itemHandler(slot);
		if (item == null)return false;
		long available = extract(key, Integer.MAX_VALUE, true);
		int accepted = item.fill(stack(key, available), FluidAction.SIMULATE);
		if (accepted <= 0 || extract(key, accepted, true) != accepted)return false;
		if (item.fill(stack(key, accepted), FluidAction.EXECUTE) != accepted)return false;
		extract(key, accepted, false);
		giveResult(player, menu, slot.getItem(0));
		return true;
	}

	@Override
	public boolean emptyCursor(ServerPlayer player, AbstractContainerMenu menu) {
		ItemStack carried = menu.getCarried();
		if (carried.isEmpty())return false;
		SimpleContainer slot = new SimpleContainer(carried.copyWithCount(1));
		IFluidHandler item = itemHandler(slot);
		if (item == null)return false;
		FluidStack in = item.drain(Integer.MAX_VALUE, FluidAction.SIMULATE);
		if (in.isEmpty())return false;
		int room = handler.fill(in, FluidAction.SIMULATE);
		if (room <= 0)return false;
		FluidStack drained = item.drain(in.copyWithAmount(room), FluidAction.SIMULATE);
		if (drained.getAmount() != room)return false;
		drained = item.drain(in.copyWithAmount(room), FluidAction.EXECUTE);
		handler.fill(drained, FluidAction.EXECUTE);
		giveResult(player, menu, slot.getItem(0));
		return true;
	}

	/** The fluid handler of the item in {@code slot}; filling or draining replaces that item. Null when it holds no fluids. */
	private static IFluidHandler itemHandler(SimpleContainer slot) {
		return TransferFluidHandler.of(ItemAccess.forHandlerIndex(VanillaContainerWrapper.of(slot), 0).getCapability(Capabilities.Fluid.ITEM));
	}

	/** The filled or emptied container replaces one of the cursor's; with more than one there it goes to the inventory. */
	private static void giveResult(ServerPlayer player, AbstractContainerMenu menu, ItemStack result) {
		ItemStack carried = menu.getCarried();
		if (carried.getCount() <= 1) {
			menu.setCarried(result);
		} else {
			carried.shrink(1);
			if (!player.getInventory().add(result))player.drop(result, false, Prediction.SERVER_ONLY);
		}
	}

	public static FluidStack stack(FluidKey key, long amount) {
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
