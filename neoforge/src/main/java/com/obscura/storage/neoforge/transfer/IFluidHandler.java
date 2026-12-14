package com.obscura.storage.neoforge.transfer;

import net.neoforged.neoforge.fluids.FluidStack;

/** The fluid twin of {@link IItemHandler}; amounts in mB. */
public interface IFluidHandler {
	enum FluidAction {
		EXECUTE, SIMULATE;

		public boolean execute() {
			return this == EXECUTE;
		}

		public boolean simulate() {
			return this == SIMULATE;
		}
	}

	int getTanks();

	FluidStack getFluidInTank(int tank);

	int getTankCapacity(int tank);

	boolean isFluidValid(int tank, FluidStack stack);

	/** Returns the amount filled. */
	int fill(FluidStack resource, FluidAction action);

	FluidStack drain(FluidStack resource, FluidAction action);

	FluidStack drain(int maxDrain, FluidAction action);
}
