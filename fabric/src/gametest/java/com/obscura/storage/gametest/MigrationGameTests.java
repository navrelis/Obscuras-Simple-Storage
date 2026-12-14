package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestHelpers.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.obscura.storage.Content;
import com.obscura.storage.fabric.BlockFilterComponent;
import com.obscura.storage.fabric.StorageModComponents;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.migration.LegacyIds;

/** See {@link MigrationChecks}. */
public class MigrationGameTests {
	@GameTest(maxTicks = 20)
	public void oldRegistryIdsResolve(GameTestHelper h) {
		LegacyMigrationChecks.checkVanillaRegistries(h);
		h.succeed();
	}

	@GameTest(maxTicks = 20)
	public void oldBlockStatesLoad(GameTestHelper h) {
		MigrationChecks.oldBlockStatesLoad(h);
	}

	@GameTest(maxTicks = 20)
	public void oldItemStacksLoad(GameTestHelper h) {
		MigrationChecks.oldItemStacksLoad(h);
	}

	@GameTest(maxTicks = 20)
	public void oldBlockEntitiesLoad(GameTestHelper h) {
		BlockPos cabinet = new BlockPos(2, 2, 2);
		// The cabinet also carries a block filter: saved as cardinal_components/<old ns>:block_filter
		h.setBlock(cabinet, Content.filingCabinet.get());
		BlockFilter f = BlockFilter.getOrCreateFilterAt(h.getLevel(), h.absolutePos(cabinet));
		assertTrue(h, f != null, "no block filter at the cabinet");
		f.setKeepLast(true);
		f.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));
		BlockEntity be = blockEntity(h, cabinet);
		assertTrue(h, be.saveWithFullMetadata(h.getLevel().registryAccess()).getCompoundOrEmpty(BlockFilterComponent.CCA_KEY).getCompound(LegacyIds.blockFilterKey()).isPresent(), "block filter not saved");
		LegacyMigrationChecks.checkBlockEntities(h, cabinet, new BlockPos(5, 2, 5));
		h.succeed();
	}

	@GameTest(maxTicks = 20)
	public void oldBlockFilterOnVanillaChestLoads(GameTestHelper h) {
		// The component sits on every block entity; a vanilla chest goes through the same load path
		BlockPos src = new BlockPos(2, 2, 2);
		h.setBlock(src, Blocks.CHEST);
		BlockFilter f = BlockFilter.findBlockFilterAt(h.getLevel(), h.absolutePos(src));
		assertTrue(h, f != null, "no block filter at the chest");
		f.setSkip(true);
		f.setKeepLast(true);
		f.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));
		HolderLookup.Provider reg = h.getLevel().registryAccess();
		BlockEntity chest = blockEntity(h, src);
		BlockPos dst = new BlockPos(5, 2, 5);
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			CompoundTag old = (CompoundTag) LegacyMigrationChecks.toLegacy(chest.saveWithFullMetadata(reg), ns);
			LegacyMigrationChecks.assertLegacyOnly(h, old, ns);
			assertTrue(h, old.getCompoundOrEmpty(BlockFilterComponent.CCA_KEY).getCompound(ns + ":" + LegacyIds.BLOCK_FILTER_PATH).isPresent(), "test data lacks the old key: " + old);

			h.setBlock(dst, Blocks.CHEST);
			BlockEntity loaded = BlockEntity.loadStatic(h.absolutePos(dst), h.getBlockState(dst), old, reg);
			assertTrue(h, loaded != null, "chest not loaded");
			BlockFilterComponent comp = StorageModComponents.BLOCK_FILTER.getNullable(loaded);
			BlockFilter g = comp == null ? null : comp.getFilter(false);
			assertTrue(h, g != null, ns + ": old block filter not read");
			assertTrue(h, g.skip() && g.isKeepLast(), ns + ": skip or keep last lost");
			assertTrue(h, g.filter.getItem(0).is(Content.itemFilter.get()), ns + ": filter item lost");
		}
		h.succeed();
	}

	@GameTest(maxTicks = 20)
	public void oldSavedDataLoads(GameTestHelper h) {
		MigrationChecks.oldSavedDataLoads(h);
	}
}
