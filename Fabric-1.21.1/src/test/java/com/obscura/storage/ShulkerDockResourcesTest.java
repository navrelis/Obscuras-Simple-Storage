package com.obscura.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonReader;

/**
 * The Shulker Dock's shared resource files (Common-1.21.1), read as plain strict JSON: every one of
 * the 72 blockstate variants points at an existing model with existing textures, and the data files
 * say what the design decided. The in-world GameTests check the same against the real block.
 */
@DisplayName("Shulker Dock resources")
public class ShulkerDockResourcesTest {
	private static final Path RES = Paths.get("..", "Common-1.21.1", "src", "main", "resources");
	private static final Path ASSETS = RES.resolve("assets").resolve("simple_storage_remastered");
	private static final Path DATA = RES.resolve("data");
	private static final List<String> BOXES = List.of("none", "shulker", "white", "orange", "magenta", "light_blue",
			"yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");
	private static final Map<String, Integer> FACINGS = Map.of("north", 0, "east", 90, "south", 180, "west", 270);

	private static JsonObject parseStrict(Path p) throws IOException {
		assertTrue(Files.isRegularFile(p), "missing " + p);
		try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
			JsonReader jr = new JsonReader(r);
			jr.setLenient(false);
			JsonElement e = new Gson().getAdapter(JsonElement.class).read(jr);
			assertTrue(e.isJsonObject(), p + " is not an object");
			return e.getAsJsonObject();
		}
	}

	private static String model(String box) {
		return "simple_storage_remastered:block/shulker_dock" + (box.equals("none") ? "" : box.equals("shulker") ? "_box" : "_box_" + box);
	}

	@Test
	@DisplayName("72 blockstate variants: 18 windows x 4 facings, right model and rotation")
	void blockstateVariants() throws IOException {
		JsonObject variants = parseStrict(ASSETS.resolve("blockstates/shulker_dock.json")).getAsJsonObject("variants");
		assertEquals(72, variants.size(), "variants");
		for (String box : BOXES) {
			for (var f : FACINGS.entrySet()) {
				String key = "box=" + box + ",facing=" + f.getKey();
				assertTrue(variants.has(key), "missing variant " + key);
				JsonObject v = variants.getAsJsonObject(key);
				assertEquals(model(box), v.get("model").getAsString(), key);
				assertEquals((int) f.getValue(), v.has("y") ? v.get("y").getAsInt() : 0, key + " rotation");
			}
		}
	}

	@Test
	@DisplayName("Every model resolves: parents, own textures exist, the window shows the vanilla shulker texture")
	void modelsResolve() throws IOException {
		Set<String> models = new HashSet<>();
		for (String box : BOXES)models.add(model(box));
		models.add("simple_storage_remastered:item/shulker_dock");
		for (String m : models)checkModel(m, new ArrayList<>());
		for (String box : BOXES) {
			if (box.equals("none"))continue;
			JsonObject m = parseStrict(ASSETS.resolve("models/" + model(box).substring("simple_storage_remastered:".length()) + ".json"));
			String inner = m.getAsJsonObject("textures").get("inner").getAsString();
			assertEquals(box.equals("shulker") ? "minecraft:block/shulker_box" : "minecraft:block/" + box + "_shulker_box", inner, box);
		}
	}

	private static void checkModel(String model, List<String> chain) throws IOException {
		assertFalse(chain.contains(model), "parent loop " + chain);
		chain.add(model);
		if (model.equals("minecraft:block/block"))return;
		assertTrue(model.startsWith("simple_storage_remastered:"), "unexpected parent " + model);
		JsonObject m = parseStrict(ASSETS.resolve("models/" + model.substring("simple_storage_remastered:".length()) + ".json"));
		if (m.has("textures")) {
			for (var e : m.getAsJsonObject("textures").entrySet()) {
				String t = e.getValue().getAsString();
				if (t.startsWith("#"))continue;
				if (t.startsWith("minecraft:")) {
					assertTrue(t.matches("minecraft:block/([a-z_]+_)?shulker_box"), "unexpected vanilla texture " + t);
				} else {
					assertTrue(t.startsWith("simple_storage_remastered:"), "texture namespace " + t);
					Path png = ASSETS.resolve("textures/" + t.substring("simple_storage_remastered:".length()) + ".png");
					assertTrue(Files.isRegularFile(png), "missing texture " + png);
				}
			}
		}
		if (m.has("parent"))checkModel(m.get("parent").getAsString(), chain);
		else assertTrue(m.has("elements"), model + " has neither parent nor elements");
	}

	@Test
	@DisplayName("Recipe, advancement, loot table and tags")
	void dataFiles() throws IOException {
		JsonObject recipe = parseStrict(DATA.resolve("simple_storage_remastered/recipe/shulker_dock.json"));
		assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
		assertEquals("simple_storage_remastered:shulker_dock", recipe.getAsJsonObject("result").get("id").getAsString());
		JsonArray ing = recipe.getAsJsonArray("ingredients");
		assertEquals(4, ing.size(), "ingredients");
		assertEquals("[{\"item\":\"minecraft:barrel\"},{\"item\":\"simple_storage_remastered:inventory_cable\"},{\"tag\":\"c:ingots/iron\"},{\"tag\":\"c:ingots/iron\"}]", ing.toString());

		JsonObject adv = parseStrict(DATA.resolve("simple_storage_remastered/advancement/recipes/decorations/shulker_dock.json"));
		assertEquals("simple_storage_remastered:shulker_dock", adv.getAsJsonObject("rewards").getAsJsonArray("recipes").get(0).getAsString());

		JsonObject loot = parseStrict(DATA.resolve("simple_storage_remastered/loot_table/blocks/shulker_dock.json"));
		assertTrue(loot.toString().contains("\"name\":\"simple_storage_remastered:shulker_dock\""), "loot drops the dock");

		JsonArray dockable = parseStrict(DATA.resolve("simple_storage_remastered/tags/item/dockable.json")).getAsJsonArray("values");
		assertEquals(17, dockable.size(), "dockable boxes");
		Set<String> ids = new HashSet<>();
		for (JsonElement e : dockable)ids.add(e.getAsString());
		assertTrue(ids.contains("minecraft:shulker_box"));
		for (String box : BOXES) {
			if (!box.equals("none") && !box.equals("shulker"))assertTrue(ids.contains("minecraft:" + box + "_shulker_box"), box);
		}

		JsonArray axe = parseStrict(DATA.resolve("minecraft/tags/block/mineable/axe.json")).getAsJsonArray("values");
		assertTrue(axe.toString().contains("\"simple_storage_remastered:shulker_dock\""), "mineable with an axe");
	}
}
