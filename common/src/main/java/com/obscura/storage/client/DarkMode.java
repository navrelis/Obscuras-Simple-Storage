package com.obscura.storage.client;

import java.nio.file.Path;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;

import com.obscura.storage.Config;
import com.obscura.storage.StorageMod;

/**
 * The darkMode option: a built-in resource pack with dark GUI textures, offered only while the option is
 * on. Each loader adds {@link #source(Path)} to the client's packs and calls {@link #tick} every client
 * tick, which reloads the resources once the option no longer matches what is loaded.
 */
public final class DarkMode {
	/** Folder of the pack inside the mod jar. */
	public static final String PACK_PATH = "resourcepacks/dark";

	private static volatile boolean active;
	private static int ticks;

	private DarkMode() {}

	/** Whether the dark textures are loaded, which text drawn by code has to match. */
	public static boolean active() {
		return active;
	}

	public static RepositorySource source(Path root) {
		return source(root, Config::darkMode);
	}

	/** {@code enabled} is asked on every pack search, for a loader whose config is not loaded on the first one. */
	public static RepositorySource source(Path root, BooleanSupplier enabled) {
		return packs -> {
			active = enabled.getAsBoolean();
			if (!active) return;
			PackLocationInfo info = new PackLocationInfo(StorageMod.modid + "/dark",
					Component.translatable("resourcePack." + StorageMod.modid + ".dark"), PackSource.BUILT_IN, Optional.empty());
			// Required and on top: the option alone decides, and the dark sheets replace the mod's own
			Pack pack = Pack.readMetaAndCreate(info, new PathPackResources.PathResourcesSupplier(root), PackType.CLIENT_RESOURCES,
					new PackSelectionConfig(true, Pack.Position.TOP, false));
			if (pack != null) packs.accept(pack);
		};
	}

	public static void tick(Minecraft mc) {
		if (mc.getOverlay() == null && ++ticks % 20 == 0 && Config.darkMode() != active) {
			mc.reloadResourcePacks();
		}
	}
}
