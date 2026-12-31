package com.obscura.storage.client;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BooleanSupplier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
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
		return (packs, factory) -> {
			active = enabled.getAsBoolean();
			if (!active) return;
			PathPack resources = new PathPack(root);
			try {
				PackMetadataSection meta = resources.getMetadataSection(PackMetadataSection.SERIALIZER);
				// Required and on top: the option alone decides, and the dark sheets replace the mod's own
				if (meta != null) packs.accept(factory.create(StorageMod.modid + "/dark", Component.translatable("resourcePack." + StorageMod.modid + ".dark"),
						true, () -> resources, meta, Pack.Position.TOP, PackSource.BUILT_IN));
			} catch (IOException e) {
				StorageMod.LOGGER.error("Could not read the dark mode pack", e);
			}
		};
	}

	public static void tick(Minecraft mc) {
		if (mc.getOverlay() == null && ++ticks % 20 == 0 && Config.darkMode() != active) {
			mc.reloadResourcePacks();
		}
	}

	/** A pack in a folder of any file system: the vanilla folder pack needs a real folder, which a jar is not. */
	private static final class PathPack extends AbstractPackResources {
		private final Path root;

		PathPack(Path root) {
			super(new File("dark"));
			this.root = root;
		}

		@Override
		protected InputStream getResource(String path) throws IOException {
			return Files.newInputStream(root.resolve(path));
		}

		@Override
		protected boolean hasResource(String path) {
			return Files.isRegularFile(root.resolve(path));
		}

		@Override
		public Collection<ResourceLocation> getResources(PackType type, String namespace, String path, Predicate<ResourceLocation> filter) {
			Path base = root.resolve(type.getDirectory()).resolve(namespace);
			List<ResourceLocation> found = new ArrayList<>();
			if (!Files.isDirectory(base.resolve(path))) return found;
			try (Stream<Path> files = Files.walk(base.resolve(path))) {
				files.filter(Files::isRegularFile).forEach(f -> {
					ResourceLocation id = ResourceLocation.tryBuild(namespace, base.relativize(f).toString().replace('\\', '/'));
					if (id != null && filter.test(id)) found.add(id);
				});
			} catch (IOException e) {
				StorageMod.LOGGER.error("Could not list the dark mode pack", e);
			}
			return found;
		}

		@Override
		public Set<String> getNamespaces(PackType type) {
			return Set.of(StorageMod.modid);
		}

		@Override
		public void close() {}
	}
}
