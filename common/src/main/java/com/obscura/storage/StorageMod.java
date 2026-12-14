package com.obscura.storage;

import net.minecraft.resources.ResourceLocation;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class StorageMod {
	public static final String modid = "simple_storage_remastered";

	// Directly reference a log4j logger.
	public static final Logger LOGGER = LogManager.getLogger();

	public static boolean polymorph;

	public static ResourceLocation id(String id) {
		return ResourceLocation.tryBuild(modid, id);
	}
}
