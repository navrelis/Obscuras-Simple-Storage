package com.obscura.storage.inventory.filter;

import net.minecraft.world.item.ItemStack;

import com.obscura.storage.inventory.StoredItemStack;

/** The filter of a filter item or of a plain item in a block filter slot. */
public interface ItemFilter extends ItemPredicate {

	/** Whether this filter is still the one of {@code stack}. */
	default boolean configMatch(ItemStack stack) {
		return true;
	}

	ItemFilter TRUE = new ItemFilter() {
		@Override
		public boolean test(StoredItemStack stack) {
			return true;
		}

		@Override
		public long stateVersion() {
			// Never changes its answer
			return 0L;
		}
	};

	/** Matches the item and NBT of {@code ref}. */
	static ItemFilter sameItemSameTags(ItemStack ref) {
		return new ItemFilter() {
			@Override
			public boolean test(StoredItemStack stack) {
				return test(stack.getStack());
			}

			@Override
			public boolean test(ItemStack stack) {
				return ItemStack.isSameItemSameTags(stack, ref);
			}
		};
	}
}
