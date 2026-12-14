package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestHelpers.*;

import java.util.Collection;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import com.obscura.storage.StorageMod;
import com.obscura.storage.StorageTags;

/**
 * Every shared data file of the mod loaded on NeoForge: each recipe, advancement and loot table JSON
 * in the jar must show up in the server's loaded data (a file that fails to parse is only logged by
 * vanilla), and the block tags must resolve.
 */
public class DataLoadGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	private static int files(MinecraftServer server, String dir) {
		return server.getResourceManager().listResources(dir, rl -> rl.getNamespace().equals(StorageMod.modid) && rl.getPath().endsWith(".json")).size();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void allDataFilesLoad(GameTestHelper h) {
		MinecraftServer server = h.getLevel().getServer();

		int recipeFiles = files(server, "recipe");
		long recipes = server.getRecipeManager().getRecipes().stream().filter(r -> r.id().identifier().getNamespace().equals(StorageMod.modid)).count();
		assertTrue(h, recipeFiles > 0, "no recipe files found");
		assertValueEqual(h, recipes, (long) recipeFiles, "loaded recipes vs recipe files");

		int advFiles = files(server, "advancement");
		long adv = server.getAdvancements().getAllAdvancements().stream().filter(a -> a.id().getNamespace().equals(StorageMod.modid)).count();
		assertTrue(h, advFiles > 0, "no advancement files found");
		assertValueEqual(h, adv, (long) advFiles, "loaded advancements vs advancement files");

		int lootFiles = files(server, "loot_table");
		Collection<Identifier> loot = server.reloadableRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE).listElementIds().map(k -> k.identifier()).toList();
		long lootOwn = loot.stream().filter(l -> l.getNamespace().equals(StorageMod.modid)).count();
		assertTrue(h, lootFiles > 0, "no loot table files found");
		assertValueEqual(h, lootOwn, (long) lootFiles, "loaded loot tables vs loot table files");

		assertTrue(h, BuiltInRegistries.BLOCK.get(StorageTags.TRIMS).map(t -> t.size() > 0).orElse(false), "block tag simple_storage_remastered:trims is empty");
		assertTrue(h, BuiltInRegistries.BLOCK.get(StorageTags.INV_CONNECTOR_SKIP).isPresent(), "block tag simple_storage_remastered:inventory_connector_skip missing");
		h.succeed();
	}
}
