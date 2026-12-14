package com.obscura.storage.neoforge;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.config.ConfigTracker;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;

import com.obscura.storage.StorageMod;
import com.obscura.storage.migration.LegacyFiles;

/**
 * Moves the TOML config files that older versions wrote to the names NeoForge uses since 26.3:
 * {@code <id>-common.toml} and {@code <id>-server.toml} become
 * {@code simple_storage_remastered-local.toml} and {@code -synced.toml}, a world's override moves from
 * {@code serverconfig/} to {@code syncedconfig/}. {@code <id>} is this mod's id or an old one (v5.x
 * {@code obscuras_storage}, before v5.0.0 {@code toms_storage}; the newest file wins). The TOML keys never
 * changed, so the old content is used as is; {@link NeoForgeConfig#migrate} then applies the usual
 * {@code configVersion} steps. See {@link LegacyFiles#migrate} for the rules (once, never overwrites,
 * old file kept as {@code *.migrated}).
 *
 * <p>The CLIENT config kept its name, so there is no client file to move.
 */
public final class LegacyConfigFiles {
	/** The registered config types whose file names changed. */
	private static final List<ModConfig.Type> TYPES = List.of(ModConfig.Type.LOCAL, ModConfig.Type.SYNCED);
	/** Where NeoForge looked for a world's overrides before 26.3, and where it looks now. */
	private static final String SERVERCONFIG = "serverconfig";
	private static final String SYNCEDCONFIG = "syncedconfig";

	private LegacyConfigFiles() {}

	/** The name the file of {@code type} had before 26.3. */
	public static String oldFileName(String namespace, ModConfig.Type type) {
		return namespace + "-" + (type == ModConfig.Type.SYNCED ? "server" : "common") + ".toml";
	}

	/** Same name NeoForge picks for {@code registerConfig(type, spec)}. */
	public static String fileName(ModConfig.Type type) {
		return StorageMod.modid + "-" + type.extension() + ".toml";
	}

	/** Moves the old files of every config type found in {@code dir}. */
	public static boolean migrateDir(Path dir) {
		boolean any = false;
		for (ModConfig.Type type : TYPES)any |= migrate(dir, dir, type);
		return any;
	}

	/** Moves a world's server config override to where NeoForge now looks for it. */
	public static boolean migrateWorldDir(Path world) {
		return migrate(world.resolve(SERVERCONFIG), world.resolve(SYNCEDCONFIG), ModConfig.Type.SYNCED);
	}

	/** This mod's own file under the old name wins over those of old mod ids. */
	private static boolean migrate(Path from, Path to, ModConfig.Type type) {
		Path target = to.resolve(fileName(type));
		Path own = from.resolve(oldFileName(StorageMod.modid, type));
		if (Files.isRegularFile(own))return LegacyFiles.migrate(own, target);
		return LegacyFiles.migrateNewest(from, ns -> oldFileName(ns, type), target);
	}

	/**
	 * Called from the mod constructor, before the configs are registered (and so before NeoForge reads
	 * them): {@code config/}, {@code defaultconfigs/} and the per-world server config overrides that can
	 * be found without a running server ({@code saves/<world>/} on a client, the
	 * {@code level-name} world of server.properties on a dedicated server).
	 */
	public static void migrateAtStartup() {
		try {
			migrateDir(FMLPaths.CONFIGDIR.get());
			migrateDir(FMLPaths.GAMEDIR.get().resolve(FMLConfig.defaultConfigPath()));
			Path gameDir = FMLPaths.GAMEDIR.get();
			if (FMLEnvironment.getDist().isClient()) {
				Path saves = gameDir.resolve("saves");
				if (Files.isDirectory(saves)) {
					try (DirectoryStream<Path> worlds = Files.newDirectoryStream(saves, Files::isDirectory)) {
						for (Path world : worlds)migrateWorldDir(world);
					}
				}
			} else {
				migrateWorldDir(gameDir.resolve(dedicatedServerLevelName(gameDir)));
			}
		} catch (IOException | RuntimeException e) {
			StorageMod.LOGGER.warn("Could not look for config files of an older version", e);
		}
	}

	private static String dedicatedServerLevelName(Path gameDir) {
		Path props = gameDir.resolve("server.properties");
		if (Files.isRegularFile(props)) {
			Properties p = new Properties();
			try (Reader r = Files.newBufferedReader(props, StandardCharsets.UTF_8)) {
				p.load(r);
				String name = p.getProperty("level-name");
				if (name != null && !name.isBlank())return name;
			} catch (IOException | RuntimeException e) {
				StorageMod.LOGGER.debug("Could not read {}", props, e);
			}
		}
		return "world";
	}

	/**
	 * Safety net for a world whose server config override was not found at startup (a world opened
	 * from another directory, a dedicated server started with --world). NeoForge has already read the
	 * SERVER configs when this runs (ServerAboutToStartEvent), so after moving the file the SERVER
	 * configs are read again. Only happens on the first start of such a world.
	 *
	 * <p>Unlike on Forge 1.20.1 no generated default file has to be moved aside first: NeoForge reads
	 * a world's {@code syncedconfig/<file>} only as an override and, when it does not exist, loads (and
	 * creates from the defaults) {@code config/<file>} instead, so the new name never exists in the
	 * world directory at this point and {@link LegacyFiles#migrate} is not blocked. Verified on a
	 * dedicated server started with {@code --world}, with and without an existing
	 * {@code config/simple_storage_remastered-synced.toml}.
	 */
	public static void migrateWorld(MinecraftServer server) {
		try {
			Path world = server.getWorldPath(LevelResource.ROOT);
			if (migrateWorldDir(world)) {
				ModConfig.Type type = ModConfig.Type.SYNCED;
				ConfigTracker.INSTANCE.unloadConfigs(type);
				ConfigTracker.INSTANCE.loadConfigs(type, FMLPaths.CONFIGDIR.get(), world.resolve(SYNCEDCONFIG));
				StorageMod.LOGGER.info("Reloaded the server configs after moving the world's server config file");
			}
		} catch (RuntimeException e) {
			StorageMod.LOGGER.warn("Could not migrate the server config file of the world", e);
		}
	}
}
