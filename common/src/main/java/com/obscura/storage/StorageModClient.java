package com.obscura.storage;

import net.minecraft.client.KeyMapping;

/** Client state both loaders share; only client code may load this class. */
public class StorageModClient {
	public static KeyMapping openTerm;
	public static KeyMapping toggleRestock;
	public static KeyMapping highlightNetwork;
}
