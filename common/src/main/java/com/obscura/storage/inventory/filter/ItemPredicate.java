package com.obscura.storage.inventory.filter;

import java.util.concurrent.atomic.AtomicLong;

import net.minecraft.world.item.ItemStack;

import com.obscura.storage.inventory.StoredItemStack;

/** Item filter test; the count of the stack is ignored. */
public interface ItemPredicate {
	/** {@link #stateVersion()} of a predicate that cannot tell when its answers change. */
	long UNVERSIONED = Long.MIN_VALUE;

	boolean test(StoredItemStack stack);

	default boolean test(ItemStack stack) {
		return test(new StoredItemStack(stack, stack.getCount()));
	}

	/** {@link #test} for a stack that may be empty; an empty one never matches. */
	default boolean testStack(ItemStack stack) {
		return !stack.isEmpty() && test(stack);
	}

	default void updateState() {}

	/**
	 * A value that changes whenever {@link #test} may answer differently for the same stack. Values are taken
	 * from {@link #nextStateVersion()}. The default, {@link #UNVERSIONED}, disables caching of test() results.
	 */
	default long stateVersion() {
		return UNVERSIONED;
	}

	/** A fresh, globally increasing, positive {@link #stateVersion()} value. */
	static long nextStateVersion() {
		return StateVersions.SEQ.incrementAndGet();
	}

	final class StateVersions {
		private static final AtomicLong SEQ = new AtomicLong();

		private StateVersions() {
		}
	}
}
