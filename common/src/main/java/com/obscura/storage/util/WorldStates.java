package com.obscura.storage.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.world.level.Level;

import com.google.common.collect.MapMaker;

import com.obscura.storage.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.obscura.storage.inventory.InventoryCableNetwork;

public class WorldStates {
	/** The tracker of each network by its handler, compared by identity. Weak, and safe to fill from any thread. */
	public static Map<Object, IInventoryChangeTracker> trackers = new MapMaker().weakKeys().weakValues().makeMap();
	public static Map<Level, InventoryCableNetwork> cableNetworks = new ConcurrentHashMap<>();

	/** Called when the server stops: nothing of a closed world may survive into the next one. */
	public static void clearWorldStates() {
		trackers.clear();
		cableNetworks.clear();
	}
}
