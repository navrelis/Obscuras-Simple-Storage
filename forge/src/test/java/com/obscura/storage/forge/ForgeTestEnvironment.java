package com.obscura.storage.forge;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import net.minecraftforge.fml.ModList;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Forge has no unit test harness like NeoForge's: without FML's mod lists `ModList` cannot initialize (the platform
 * helper and vanilla's `Items` ask it). Two empty lists are enough. Registered for every test class
 * through `META-INF/services` (see `test` in build.gradle).
 */
public class ForgeTestEnvironment implements BeforeAllCallback {
	static {
		try {
			// The mod sorter's result, from which LoadingModList builds itself on first use
			Constructor<?> state = Class.forName("net.minecraftforge.fml.loading.ModSorter$State").getDeclaredConstructor(List.class, List.class);
			state.setAccessible(true);
			Field temp = Class.forName("net.minecraftforge.fml.loading.LoadingModListImpl").getDeclaredField("temp");
			temp.setAccessible(true);
			temp.set(null, state.newInstance(List.of(), List.of()));
			Method loaded = ModList.class.getDeclaredMethod("setLoadedMods", List.class);
			loaded.setAccessible(true);
			loaded.invoke(null, List.of());
		} catch (ReflectiveOperationException e) {
			throw new ExceptionInInitializerError(e);
		}
	}

	@Override
	public void beforeAll(ExtensionContext context) {}
}
