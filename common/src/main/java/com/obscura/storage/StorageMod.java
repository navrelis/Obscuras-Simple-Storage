package com.obscura.storage;

import net.minecraft.resources.Identifier;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class StorageMod {
	public static final String modid = "simple_storage_remastered";

	// Directly reference a log4j logger.
	public static final Logger LOGGER = LogManager.getLogger();

	public static boolean polymorph;

	public static Identifier id(String id) {
		return Identifier.tryBuild(modid, id);
	}
}
