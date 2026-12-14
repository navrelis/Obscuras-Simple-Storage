package com.obscura.storage.forge.fluid;

import com.obscura.storage.util.Compat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.jetbrains.annotations.NotNull;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.fluid.FluidNetwork;

/** The fluid tanks of one network over the Forge fluid capability. Amounts are millibuckets; vanilla cauldrons count as 1000 mB tanks, as on
 * NeoForge (Forge 1.20.1 gives them no fluid capability). */
public class ForgeFluidNetwork extends FluidNetwork {

	private final IFluidHandler handler = new Combined();

	public static IFluidHandler find(Level level, BlockPos pos, BlockState state, Direction side) {
		BlockEntity be = level.getBlockEntity(pos);
		if (be != null) {
			IFluidHandler h = be.getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElse(null);
			if (h != null)return h;
		}
		if (state.is(Blocks.CAULDRON) || state.is(Blocks.WATER_CAULDRON) || state.is(Blocks.LAVA_CAULDRON))return new Cauldron(level, pos);
		return null;
	}

	public static Tank tankAt(ServerLevel level, BlockPos pos, Direction side) {
		return new Tank(level, pos, side);
	}

	/** One tank face, looked up on each use; null while its chunk is not fully loaded or the tank is gone. */
	public static final class Tank implements FluidNetwork.Tank {
		private final ServerLevel level;
		private final BlockPos pos;
		private final Direction side;

		Tank(ServerLevel level, BlockPos pos, Direction side) {
			this.level = level;
			this.pos = pos;
			this.side = side;
		}

		@Override
		public BlockPos pos() {
			return pos;
		}

		@Override
		public IFluidHandler get() {
			// Never loads a chunk; one that is only kept in memory is not saved, fluid moved there could be lost
			if (!level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4))return null;
			return find(level, pos, level.getBlockState(pos), side);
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
		IFluidHandlerItem item = carried.isEmpty() || key.isEmpty() ? null : FluidUtil.getFluidHandler(Compat.copyWithCount(carried, 1)).orElse(null);
		if (item == null)return false;
		long available = extract(key, Integer.MAX_VALUE, true);
		int accepted = item.fill(stack(key, available), FluidAction.SIMULATE);
		if (accepted <= 0 || extract(key, accepted, true) != accepted)return false;
		if (item.fill(stack(key, accepted), FluidAction.EXECUTE) != accepted)return false;
		extract(key, accepted, false);
		giveResult(player, menu, item.getContainer());
		return true;
	}

	@Override
	public boolean emptyCursor(ServerPlayer player, AbstractContainerMenu menu) {
		ItemStack carried = menu.getCarried();
		IFluidHandlerItem item = carried.isEmpty() ? null : FluidUtil.getFluidHandler(Compat.copyWithCount(carried, 1)).orElse(null);
		if (item == null)return false;
		FluidStack in = item.drain(Integer.MAX_VALUE, FluidAction.SIMULATE);
		if (in.isEmpty())return false;
		int room = handler.fill(in, FluidAction.SIMULATE);
		if (room <= 0)return false;
		FluidStack drained = item.drain(withAmount(in, room), FluidAction.SIMULATE);
		if (drained.getAmount() != room)return false;
		drained = item.drain(withAmount(in, room), FluidAction.EXECUTE);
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

	public static FluidStack stack(FluidKey key, long amount) {
		return new FluidStack(key.fluid(), (int) Math.min(Integer.MAX_VALUE, amount), key.nbt());
	}

	static FluidKey key(FluidStack s) {
		return new FluidKey(s.getFluid(), s.getTag());
	}

	private static FluidStack withAmount(FluidStack s, int amount) {
		FluidStack c = s.copy();
		c.setAmount(amount);
		return c;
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
		public @NotNull FluidStack getFluidInTank(int tank) {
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
		public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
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
				left -= h.fill(withAmount(resource, left), action);
			}
			return resource.getAmount() - left;
		}

		@Override
		public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
			if (resource.isEmpty())return FluidStack.EMPTY;
			int left = resource.getAmount();
			for (IFluidHandler h : live()) {
				if (left <= 0)break;
				left -= h.drain(withAmount(resource, left), action).getAmount();
			}
			int got = resource.getAmount() - left;
			return got <= 0 ? FluidStack.EMPTY : withAmount(resource, got);
		}

		@Override
		public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
			for (IFluidHandler h : live()) {
				FluidStack first = h.drain(maxDrain, FluidAction.SIMULATE);
				if (!first.isEmpty())return drain(withAmount(first, maxDrain), action);
			}
			return FluidStack.EMPTY;
		}
	}

	/** A vanilla cauldron as a tank: empty, or a full bucket of water or lava; moves whole buckets only. */
	private record Cauldron(Level level, BlockPos pos) implements IFluidHandler {
		private Fluid fluid() {
			BlockState s = level.getBlockState(pos);
			if (s.is(Blocks.WATER_CAULDRON) && s.getValue(LayeredCauldronBlock.LEVEL) == 3)return Fluids.WATER;
			if (s.is(Blocks.LAVA_CAULDRON))return Fluids.LAVA;
			return Fluids.EMPTY;
		}

		@Override
		public int getTanks() {
			return 1;
		}

		@Override
		public @NotNull FluidStack getFluidInTank(int tank) {
			Fluid f = fluid();
			return f == Fluids.EMPTY ? FluidStack.EMPTY : new FluidStack(f, 1000);
		}

		@Override
		public int getTankCapacity(int tank) {
			return 1000;
		}

		@Override
		public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
			return (stack.getFluid() == Fluids.WATER || stack.getFluid() == Fluids.LAVA) && !stack.hasTag();
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (resource.getAmount() < 1000 || !isFluidValid(0, resource) || !level.getBlockState(pos).is(Blocks.CAULDRON))return 0;
			if (action.execute()) {
				level.setBlockAndUpdate(pos, resource.getFluid() == Fluids.WATER
						? Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3) : Blocks.LAVA_CAULDRON.defaultBlockState());
			}
			return 1000;
		}

		@Override
		public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
			if (resource.getFluid() != fluid() || resource.hasTag())return FluidStack.EMPTY;
			return drain(resource.getAmount(), action);
		}

		@Override
		public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
			Fluid f = fluid();
			if (f == Fluids.EMPTY || maxDrain < 1000)return FluidStack.EMPTY;
			if (action.execute())level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
			return new FluidStack(f, 1000);
		}
	}
}
