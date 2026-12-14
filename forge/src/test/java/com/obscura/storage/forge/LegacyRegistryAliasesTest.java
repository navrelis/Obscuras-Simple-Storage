package com.obscura.storage.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;

import com.obscura.storage.StorageMod;
import com.obscura.storage.migration.LegacyIds;

public class LegacyRegistryAliasesTest {

	@Test
	void renamedPathsInEveryNamespace() {
		ResourceLocation current = StorageMod.id("inv_proxy");
		Map<ResourceLocation, ResourceLocation> map = LegacyRegistryAliases.aliases(Registries.BLOCK_ENTITY_TYPE, "inv_proxy");
		assertEquals(current, map.get(StorageMod.id("inventory_proxy")));
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			assertEquals(current, map.get(LegacyIds.old(ns, "inventory_proxy")));
			assertEquals(current, map.get(LegacyIds.old(ns, "inv_proxy")));
		}
		assertTrue(map.values().stream().allMatch(current::equals));
		assertEquals(current, LegacyRegistryAliases.currentId(Registries.BLOCK_ENTITY_TYPE, StorageMod.id("inventory_proxy")));
		assertNull(LegacyRegistryAliases.currentId(Registries.BLOCK_ENTITY_TYPE, current));
	}
}
