package com.obscura.storage.fabric;

import java.nio.file.Path;

import com.obscura.storage.StorageMod;
import com.obscura.storage.migration.LegacyFiles;

/**
 * Moves the Cloth config file that older versions wrote under an old mod id
 * ({@code config/obscuras_storage.json}, before v5.0.0 {@code config/toms_storage.json}; the newest one)
 * to the new name ({@code config/simple_storage_remastered.json}) before
 * AutoConfig reads it. The JSON keys never changed, so the old content is used as is and
 * {@link FabricConfig#migrate} applies the usual {@code configVersion} steps. See {@link LegacyFiles#migrate}
 * for the rules (once, never overwrites, old file kept as {@code *.migrated}).
 */
public final class LegacyConfigFiles {
	private LegacyConfigFiles() {}

	public static String oldFileName(String namespace) {
		return namespace + ".json";
	}

	/** Same name AutoConfig derives from {@code @Config(name = StorageMod.modid)}. */
	public static String fileName() {
		return StorageMod.modid + ".json";
	}

	/** @return whether an old file was moved */
	public static boolean migrate(Path configDir) {
		return LegacyFiles.migrateNewest(configDir, LegacyConfigFiles::oldFileName, configDir.resolve(fileName()));
	}
}
