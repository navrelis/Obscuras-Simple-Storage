package com.obscura.storage.neoforge.transfer;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Offers an {@link IFluidHandler} as a fluid capability, see {@link LegacyItemHandler}. An
 * {@link IFluidHandler} cannot address one tank: inserting and extracting go to the handler as a
 * whole, whichever index was asked.
 */
public record LegacyFluidHandler(IFluidHandler handler) implements ResourceHandler<FluidResource> {

	@Override
	public int size() {
		return handler.getTanks();
	}

	@Override
	public FluidResource getResource(int index) {
		return FluidResource.of(handler.getFluidInTank(index));
	}

	@Override
	public long getAmountAsLong(int index) {
		return handler.getFluidInTank(index).getAmount();
	}

	@Override
	public long getCapacityAsLong(int index, FluidResource resource) {
		return handler.getTankCapacity(index);
	}

	@Override
	public boolean isValid(int index, FluidResource resource) {
		return handler.isFluidValid(index, resource.toStack(1));
	}

	@Override
	public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
		return insert(resource, amount, transaction);
	}

	@Override
	public int insert(FluidResource resource, int amount, TransactionContext transaction) {
		if (resource.isEmpty() || amount <= 0)return 0;
		return handler.fill(resource.toStack(amount), FluidAction.EXECUTE);
	}

	@Override
	public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
		return resource.equals(getResource(index)) ? extract(resource, amount, transaction) : 0;
	}

	@Override
	public int extract(FluidResource resource, int amount, TransactionContext transaction) {
		if (resource.isEmpty() || amount <= 0)return 0;
		FluidStack got = handler.drain(resource.toStack(amount), FluidAction.EXECUTE);
		return got.getAmount();
	}
}
