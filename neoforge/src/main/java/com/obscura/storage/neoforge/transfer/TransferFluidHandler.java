package com.obscura.storage.neoforge.transfer;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** The fluid twin of {@link TransferItemHandler}: a fluid capability as {@link IFluidHandler}, also inside a transaction. */
public record TransferFluidHandler(ResourceHandler<FluidResource> handler) implements IFluidHandler {

	/** Null for null; a handler of this mod's blocks is returned as it is. */
	public static IFluidHandler of(ResourceHandler<FluidResource> handler) {
		if (handler == null)return null;
		if (handler instanceof LegacyFluidHandler l)return l.handler();
		return new TransferFluidHandler(handler);
	}

	@Override
	public int getTanks() {
		return handler.size();
	}

	@Override
	public FluidStack getFluidInTank(int tank) {
		FluidResource r = handler.getResource(tank);
		return r.isEmpty() ? FluidStack.EMPTY : r.toStack(handler.getAmountAsInt(tank));
	}

	@Override
	public int getTankCapacity(int tank) {
		return handler.getCapacityAsInt(tank, FluidResource.EMPTY);
	}

	@Override
	public boolean isFluidValid(int tank, FluidStack stack) {
		return handler.isValid(tank, FluidResource.of(stack));
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		if (resource.isEmpty())return 0;
		try (Transaction tx = Transaction.open(Transaction.getCurrentOpenedTransaction())) {
			int filled = handler.insert(FluidResource.of(resource), resource.getAmount(), tx);
			if (action.execute())tx.commit();
			return filled;
		}
	}

	@Override
	public FluidStack drain(FluidStack resource, FluidAction action) {
		if (resource.isEmpty())return FluidStack.EMPTY;
		return drain(FluidResource.of(resource), resource.getAmount(), action);
	}

	@Override
	public FluidStack drain(int maxDrain, FluidAction action) {
		for (int i = 0; i < handler.size(); i++) {
			FluidResource r = handler.getResource(i);
			if (!r.isEmpty())return drain(r, maxDrain, action);
		}
		return FluidStack.EMPTY;
	}

	private FluidStack drain(FluidResource resource, int amount, FluidAction action) {
		if (amount <= 0)return FluidStack.EMPTY;
		try (Transaction tx = Transaction.open(Transaction.getCurrentOpenedTransaction())) {
			int got = handler.extract(resource, amount, tx);
			if (action.execute())tx.commit();
			return got > 0 ? resource.toStack(got) : FluidStack.EMPTY;
		}
	}
}
