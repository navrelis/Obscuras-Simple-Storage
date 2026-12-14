package com.obscura.storage.gametest;

import net.neoforged.neoforge.fluids.FluidStack;

import com.obscura.storage.neoforge.transfer.IFluidHandler;

/** A one-tank fluid handler of another mod. NeoForge removed its class of this name in 26.3. */
public class FluidTank implements IFluidHandler {
	private final int capacity;
	private FluidStack fluid = FluidStack.EMPTY;

	public FluidTank(int capacity) {
		this.capacity = capacity;
	}

	public int getFluidAmount() {
		return fluid.getAmount();
	}

	@Override
	public int getTanks() {
		return 1;
	}

	@Override
	public FluidStack getFluidInTank(int tank) {
		return fluid;
	}

	@Override
	public int getTankCapacity(int tank) {
		return capacity;
	}

	@Override
	public boolean isFluidValid(int tank, FluidStack stack) {
		return true;
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		if (resource.isEmpty() || !fluid.isEmpty() && !FluidStack.isSameFluidSameComponents(fluid, resource))return 0;
		int moved = Math.min(capacity - fluid.getAmount(), resource.getAmount());
		if (moved > 0 && action.execute())fluid = resource.copyWithAmount(fluid.getAmount() + moved);
		return Math.max(moved, 0);
	}

	@Override
	public FluidStack drain(FluidStack resource, FluidAction action) {
		return FluidStack.isSameFluidSameComponents(fluid, resource) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
	}

	@Override
	public FluidStack drain(int maxDrain, FluidAction action) {
		int moved = Math.min(maxDrain, fluid.getAmount());
		if (moved <= 0)return FluidStack.EMPTY;
		FluidStack out = fluid.copyWithAmount(moved);
		if (action.execute())fluid = moved == fluid.getAmount() ? FluidStack.EMPTY : fluid.copyWithAmount(fluid.getAmount() - moved);
		return out;
	}
}
