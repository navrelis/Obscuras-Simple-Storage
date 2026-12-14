package com.obscura.storage.gametest;

import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Worlds and saved data written under an old mod id ({@code obscuras_storage} of v5.x, {@code toms_storage}
 * before v5.0.0; each test covers both) load in this version:
 * registry aliases (MappedRegistryMixin), block entities, item stacks, the Cardinal Components block
 * filter under its old key (BlockEntityMixin) and the Inventory Link saved data.
 */
public final class MigrationChecks {
	private MigrationChecks() {}

	public static void oldBlockStatesLoad(GameTestHelper h) {
		LegacyMigrationChecks.checkBlockStates(h);
		h.succeed();
	}

	public static void oldItemStacksLoad(GameTestHelper h) {
		LegacyMigrationChecks.checkItemStacks(h);
		h.succeed();
	}

	public static void oldSavedDataLoads(GameTestHelper h) {
		LegacyMigrationChecks.checkSavedData(h);
		h.succeed();
	}
}
