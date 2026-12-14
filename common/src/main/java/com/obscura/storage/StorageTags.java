package com.obscura.storage;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public class StorageTags {
	public static final TagKey<Block> REMOTE_ACTIVATE = create("remote_activate");
	public static final TagKey<Block> TRIMS = create("trims");
	public static final TagKey<Block> INV_CONNECTOR_SKIP = create("inventory_connector_skip");
	/** Machines (furnaces, hoppers): never network storage for the Inventory Connector. Exporter, Ejector and Disposal still work on them. */
	public static final TagKey<Block> NOT_STORAGE = create("not_storage");
	public static final TagKey<Block> INV_CONFIG_SKIP = create("inventory_configurator_skip");
	/** Blocks the Tidy button never moves items into or out of (machines, redstone parts). */
	public static final TagKey<Block> TIDY_SKIP = create("tidy_skip");

	private static TagKey<Block> create(String loc) {
		return TagKey.create(Registries.BLOCK, ResourceLocation.tryBuild(StorageMod.modid, loc));
	}
}
