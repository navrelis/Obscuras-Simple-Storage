package com.obscura.storage.util;

/** How much an Ejector or Exporter handles per operation. The ordinal is saved to NBT, only append new values. */
public enum FilterAmount {
	/** A single item. */
	ITEM,
	/** Up to one stack of one item, see {@link FilterBlockLogic#batchSize}. */
	STACK,
	/** Exporter only: fill the target up to a set number of matching items, up to one stack per operation. */
	KEEP;

	/** The per-operation amounts, what the Ejector offers. */
	public static final FilterAmount[] VALUES = {ITEM, STACK};
	/** What the Exporter offers: the per-operation amounts and Keep N. */
	public static final FilterAmount[] EXPORTER = values();

	/** One of {@link #VALUES}; unknown or missing ids load as {@code def}. */
	public static FilterAmount byId(int id, FilterAmount def) {
		return byId(VALUES, id, def);
	}

	/** One of {@code values}; unknown or missing ids load as {@code def}. */
	public static FilterAmount byId(FilterAmount[] values, int id, FilterAmount def) {
		return id >= 0 && id < values.length ? values[id] : def;
	}
}
