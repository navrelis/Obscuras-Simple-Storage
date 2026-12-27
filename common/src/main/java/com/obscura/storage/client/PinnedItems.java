package com.obscura.storage.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import com.obscura.storage.StorageMod;

/** The item types the player pinned to the top of the terminal grid, kept in {@code config/simple_storage_remastered_pins.json}. */
public final class PinnedItems {
	private static final Gson GSON = new Gson();
	private static Set<String> pins;

	private PinnedItems() {}

	private static Path file() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("simple_storage_remastered_pins.json");
	}

	private static Set<String> pins() {
		if (pins == null) {
			pins = new LinkedHashSet<>();
			Path f = file();
			if (Files.isRegularFile(f)) {
				try (Reader r = Files.newBufferedReader(f)) {
					JsonElement e = GSON.fromJson(r, JsonElement.class);
					if (e != null && e.isJsonObject() && e.getAsJsonObject().get("pinned") instanceof JsonArray a) {
						a.forEach(x -> pins.add(x.getAsString()));
					}
				} catch (Exception e) {
					StorageMod.LOGGER.warn("Could not read the pinned items", e);
				}
			}
		}
		return pins;
	}

	public static boolean isPinned(Item item) {
		return pins().contains(BuiltInRegistries.ITEM.getKey(item).toString());
	}

	/** Pins the item type, or unpins it when it is pinned, and saves the file. */
	public static void toggle(Item item) {
		String id = BuiltInRegistries.ITEM.getKey(item).toString();
		if (!pins().remove(id))pins().add(id);
		JsonObject o = new JsonObject();
		JsonArray a = new JsonArray();
		pins().forEach(a::add);
		o.add("pinned", a);
		try {
			Path f = file();
			Files.createDirectories(f.getParent());
			try (Writer w = Files.newBufferedWriter(f)) {
				GSON.toJson(o, w);
			}
		} catch (IOException e) {
			StorageMod.LOGGER.warn("Could not save the pinned items", e);
		}
	}

	/** Moves the pinned entries to the front, both groups keeping their order. */
	public static <T> void pinFirst(List<T> sorted, Predicate<T> pinned) {
		List<T> rest = new ArrayList<>(sorted.size());
		int n = 0;
		for (T t : sorted) {
			if (pinned.test(t))sorted.set(n++, t);
			else rest.add(t);
		}
		for (T t : rest)sorted.set(n++, t);
	}
}
