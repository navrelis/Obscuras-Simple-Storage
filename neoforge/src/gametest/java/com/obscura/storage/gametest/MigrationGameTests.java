package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestHelpers.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.migration.LegacyFiles;
import com.obscura.storage.migration.LegacyIds;
import com.obscura.storage.neoforge.LegacyConfigFiles;
import com.obscura.storage.neoforge.service.NeoForgeRegistryHelper;

/** See {@link MigrationChecks}. */
public class MigrationGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void oldRegistryIdsResolve(GameTestHelper h) {
		LegacyMigrationChecks.checkVanillaRegistries(h);
		assertValueEqual(h, LegacyMigrationChecks.checkRegistry(h, NeoForgeRegistries.ATTACHMENT_TYPES), 1, "attachment types");
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			assertTrue(h, NeoForgeRegistries.ATTACHMENT_TYPES.getValue(LegacyIds.old(ns, LegacyIds.BLOCK_FILTER_PATH)) == NeoForgeRegistryHelper.BLOCK_FILTER.get(), "old attachment id " + ns);
		}
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void oldBlockStatesLoad(GameTestHelper h) {
		MigrationChecks.oldBlockStatesLoad(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void oldItemStacksLoad(GameTestHelper h) {
		MigrationChecks.oldItemStacksLoad(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void oldBlockEntitiesLoad(GameTestHelper h) {
		BlockPos cabinet = new BlockPos(2, 2, 2);
		// The cabinet also carries a block filter: its attachment is saved as <old ns>:block_filter
		h.setBlock(cabinet, Content.filingCabinet.get());
		BlockFilter f = BlockFilter.getOrCreateFilterAt(h.getLevel(), h.absolutePos(cabinet));
		assertTrue(h, f != null, "no block filter at the cabinet");
		f.setKeepLast(true);
		f.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));
		assertTrue(h, blockEntity(h, cabinet).saveWithFullMetadata(h.getLevel().registryAccess()).getCompoundOrEmpty("neoforge:attachments").contains(LegacyIds.blockFilterKey()), "attachment not saved");
		LegacyMigrationChecks.checkBlockEntities(h, cabinet, new BlockPos(5, 2, 5));
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void oldBlockFilterOnVanillaChestLoads(GameTestHelper h) {
		BlockPos src = new BlockPos(2, 2, 2);
		h.setBlock(src, Blocks.CHEST);
		BlockPos abs = h.absolutePos(src);
		BlockFilter f = BlockFilter.findBlockFilterAt(h.getLevel(), abs);
		assertTrue(h, f != null, "no block filter at the chest");
		f.setSkip(true);
		f.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));
		var reg = h.getLevel().registryAccess();
		LevelChunk chunk = h.getLevel().getChunkAt(abs);
		CompoundTag chunkTag = SerializableChunkData.copyOf(h.getLevel(), chunk).write();
		CompoundTag entry = blockEntityTag(chunkTag, abs);
		assertTrue(h, entry != null, "chest missing from the chunk NBT");

		for (String ns : LegacyIds.OLD_NAMESPACES) {
			// 1. an old NeoForge world: the attachment under the old key
			CompoundTag oldNeo = (CompoundTag) LegacyMigrationChecks.toLegacy(entry, ns);
			oldNeo.remove("cardinal_components");
			LegacyMigrationChecks.assertLegacyOnly(h, oldNeo, ns);
			assertFilterLoads(h, abs, oldNeo, reg);

			// 2. an old Fabric world: only the Cardinal Components entry, under the old key, through the chunk hook
			CompoundTag oldFabric = (CompoundTag) LegacyMigrationChecks.toLegacy(entry, ns);
			oldFabric.remove("neoforge:attachments");
			LegacyMigrationChecks.assertLegacyOnly(h, oldFabric, ns);
			CompoundTag fakeChunk = new CompoundTag();
			ListTag list = new ListTag();
			list.add(oldFabric);
			fakeChunk.put("block_entities", list);
			SerializableChunkData.parse(h.getLevel(), h.getLevel().palettedContainerFactory(), fakeChunk);
			assertTrue(h, oldFabric.getCompoundOrEmpty("neoforge:attachments").getCompound(LegacyIds.blockFilterKey()).isPresent(), "the old Fabric filter was not turned into the attachment: " + oldFabric);
			assertFilterLoads(h, abs, oldFabric, reg);

			// 3. the same through the block entity hook (the mod's own block entities)
			CompoundTag oldFabricBe = (CompoundTag) LegacyMigrationChecks.toLegacy(entry, ns);
			oldFabricBe.remove("neoforge:attachments");
			oldFabricBe.putString("id", LegacyIds.old(ns, "filing_cabinet").toString());
			BlockPos cab = new BlockPos(5, 2, 5);
			h.setBlock(cab, Content.filingCabinet.get());
			assertFilterLoads(h, h.absolutePos(cab), oldFabricBe, reg);
		}
		h.succeed();
	}

	private static void assertFilterLoads(GameTestHelper h, BlockPos abs, CompoundTag tag, net.minecraft.core.HolderLookup.Provider reg) {
		BlockEntity loaded = BlockEntity.loadStatic(abs, h.getLevel().getBlockState(abs), tag, reg);
		assertTrue(h, loaded != null && loaded.hasData(NeoForgeRegistryHelper.BLOCK_FILTER), "old block filter not read from " + tag);
		BlockFilter g = loaded.getData(NeoForgeRegistryHelper.BLOCK_FILTER).getFilter();
		assertTrue(h, g.filter.getItem(0).is(Content.itemFilter.get()), "filter item lost");
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void oldSavedDataLoads(GameTestHelper h) {
		MigrationChecks.oldSavedDataLoads(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void oldConfigFilesMove(GameTestHelper h) {
		Path dir = null;
		try {
			dir = Files.createTempDirectory("obscura-config-migration");
			String server = "configVersion = 0\nwirelessReach = 16\n";
			String common = "blockedMods = [\"create\"]\n";
			assertValueEqual(h, LegacyConfigFiles.fileName(ModConfig.Type.SYNCED), "simple_storage_remastered-synced.toml", "server file name");
			for (String ns : LegacyIds.OLD_NAMESPACES) {
				Path d = Files.createDirectories(dir.resolve(ns));
				Files.writeString(d.resolve(ns + "-server.toml"), server, StandardCharsets.UTF_8);
				Files.writeString(d.resolve(ns + "-common.toml"), common, StandardCharsets.UTF_8);
				assertTrue(h, LegacyConfigFiles.migrateDir(d), ns + ": nothing migrated");
				assertValueEqual(h, Files.readString(d.resolve("simple_storage_remastered-synced.toml")), server, ns + ": server config content");
				assertValueEqual(h, Files.readString(d.resolve("simple_storage_remastered-local.toml")), common, ns + ": common config content");
				assertTrue(h, Files.exists(d.resolve(ns + "-server.toml" + LegacyFiles.MIGRATED_SUFFIX)), ns + ": old server file not kept");
				assertFalse(h, Files.exists(d.resolve(ns + "-server.toml")), ns + ": old server file still active");
				// Runs once: an old file that shows up again never replaces the new one
				Files.writeString(d.resolve(ns + "-server.toml"), "wirelessReach = 99\n", StandardCharsets.UTF_8);
				assertFalse(h, LegacyConfigFiles.migrateDir(d), ns + ": migrated over an existing file");
				assertValueEqual(h, Files.readString(d.resolve("simple_storage_remastered-synced.toml")), server, ns + ": the new file was overwritten");
			}
			// This id's own files of the builds before 26.3 get the new type names
			Path own = Files.createDirectories(dir.resolve("own"));
			Files.writeString(own.resolve("simple_storage_remastered-server.toml"), server, StandardCharsets.UTF_8);
			Files.writeString(own.resolve("simple_storage_remastered-common.toml"), common, StandardCharsets.UTF_8);
			assertTrue(h, LegacyConfigFiles.migrateDir(own), "own old files not migrated");
			assertValueEqual(h, Files.readString(own.resolve("simple_storage_remastered-synced.toml")), server, "own server config content");
			assertValueEqual(h, Files.readString(own.resolve("simple_storage_remastered-local.toml")), common, "own common config content");
			// Both old names (a v4 install updated to v5): the v5 file is used, the v4 file stays untouched
			Path both = Files.createDirectories(dir.resolve("both"));
			Files.writeString(both.resolve("obscuras_storage-server.toml"), server, StandardCharsets.UTF_8);
			Files.writeString(both.resolve("toms_storage-server.toml"), "wirelessReach = 99\n", StandardCharsets.UTF_8);
			assertTrue(h, LegacyConfigFiles.migrateDir(both), "newest old file not migrated");
			assertValueEqual(h, Files.readString(both.resolve("simple_storage_remastered-synced.toml")), server, "the v5 file was not used");
			assertTrue(h, Files.exists(both.resolve("toms_storage-server.toml")), "v4 file touched");
		} catch (IOException e) {
			throw new RuntimeException(e);
		} finally {
			LegacyMigrationChecks.delete(dir);
		}
		h.succeed();
	}

	private static CompoundTag blockEntityTag(CompoundTag chunkTag, BlockPos pos) {
		ListTag list = chunkTag.getListOrEmpty("block_entities");
		for (int i = 0; i < list.size(); i++) {
			CompoundTag t = list.getCompoundOrEmpty(i);
			if (t.getIntOr("x", 0) == pos.getX() && t.getIntOr("y", 0) == pos.getY() && t.getIntOr("z", 0) == pos.getZ())return t;
		}
		return null;
	}
}
