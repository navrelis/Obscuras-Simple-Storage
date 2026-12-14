package com.obscura.storage.forge;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

import cpw.mods.modlauncher.api.IModuleLayerManager;

import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.LoadingModList;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Forge has no unit test harness like NeoForge's: without FML's mod lists vanilla's `Items` cannot initialize
 * (Forge's item component hook asks the mod loader). Two empty lists are enough. Registered for every test class
 * through `META-INF/services` (see `test` in build.gradle).
 */
public class ForgeTestEnvironment implements BeforeAllCallback {
	static {
		try {
			Field loading = FMLLoader.class.getDeclaredField("loadingModList");
			loading.setAccessible(true);
			LoadingModList files = LoadingModList.of(List.of(), List.of(), null);
			files.setBrokenFiles(List.of());
			loading.set(null, files);
			Field layers = FMLLoader.class.getDeclaredField("moduleLayerManager");
			layers.setAccessible(true);
			layers.set(null, (IModuleLayerManager) layer -> Optional.of(ModuleLayer.boot()));
			ModList mods = ModList.of(List.of(), List.of());
			Method loaded = ModList.class.getDeclaredMethod("setLoadedMods", List.class);
			loaded.setAccessible(true);
			loaded.invoke(mods, List.of());
		} catch (ReflectiveOperationException e) {
			throw new ExceptionInInitializerError(e);
		}
	}

	@Override
	public void beforeAll(ExtensionContext context) {}
}
