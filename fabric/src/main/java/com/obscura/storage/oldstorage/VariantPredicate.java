package com.obscura.storage.oldstorage;

import java.util.function.Predicate;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;

import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.inventory.filter.ItemPredicate;

/**
 * An item filter over item variants. The wrapped stack of the last variant is kept, so a scan over equal slots
 * builds it once. Safe off-thread: the pair is replaced as a whole.
 */
public final class VariantPredicate implements Predicate<ItemVariant> {
	private record Wrapped(ItemVariant variant, StoredItemStack stack) {}

	private final ItemPredicate filter;
	private volatile Wrapped last;

	public VariantPredicate(ItemPredicate filter) {
		this.filter = filter;
	}

	public static StoredItemStack wrap(ItemVariant variant) {
		return new StoredItemStack(variant.toStack(), 1);
	}

	@Override
	public boolean test(ItemVariant variant) {
		Wrapped w = last;
		if (w == null || !w.variant().equals(variant))last = w = new Wrapped(variant, wrap(variant));
		return filter.test(w.stack());
	}
}
