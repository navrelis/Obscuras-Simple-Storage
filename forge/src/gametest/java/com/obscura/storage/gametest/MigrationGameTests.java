package com.obscura.storage.gametest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkType;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ChunkDataEvent;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.gametest.GameTestHolder;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.migration.LegacyFiles;
import com.obscura.storage.migration.LegacyIds;
import com.obscura.storage.forge.LegacyConfigFiles;

/** See {@link MigrationChecks}. */
@GameTestHolder(namespace = StorageMod.modid)
public class MigrationGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void oldRegistryIdsResolve(GameTestHelper h) {
		// Forge's registry aliases answer containsKey for the old ids; there is no attachment registry (the filter is a capability).
		// The creative tab registry is vanilla only on Forge, without aliases (tab ids are not saved anywhere), as on Forge 1.20.1
		LegacyMigrationChecks.checkVanillaRegistries(h, true, false);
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
		h.assertTrue(f != null, "no block filter at the cabinet");
		f.setKeepLast(true);
		f.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));
		h.assertTrue(h.getBlockEntity(cabinet).saveWithFullMetadata(h.getLevel().registryAccess()).getCompound("ForgeCaps").contains(LegacyIds.blockFilterKey()), "capability not saved");
		LegacyMigrationChecks.checkBlockEntities(h, cabinet, new BlockPos(5, 2, 5));
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void oldBlockFilterOnVanillaChestLoads(GameTestHelper h) {
		BlockPos src = new BlockPos(2, 2, 2);
		h.setBlock(src, Blocks.CHEST);
		BlockPos abs = h.absolutePos(src);
		BlockFilter f = BlockFilter.findBlockFilterAt(h.getLevel(), abs);
		h.assertTrue(f != null, "no block filter at the chest");
		f.setSkip(true);
		f.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));
		var reg = h.getLevel().registryAccess();
		LevelChunk chunk = h.getLevel().getChunkAt(abs);
		CompoundTag chunkTag = ChunkSerializer.write(h.getLevel(), chunk);
		MinecraftForge.EVENT_BUS.post(new ChunkDataEvent.Save(chunk, h.getLevel(), chunkTag));
		CompoundTag entry = blockEntityTag(chunkTag, abs);
		h.assertTrue(entry != null, "chest missing from the chunk NBT");

		for (String ns : LegacyIds.OLD_NAMESPACES) {
			// 1. an old NeoForge world: only the attachment, under the old key, through the chunk hook
			CompoundTag oldNeo = (CompoundTag) LegacyMigrationChecks.toLegacy(entry, ns);
			oldNeo.put("neoforge:attachments", oldNeo.get("ForgeCaps"));
			oldNeo.remove("ForgeCaps");
			oldNeo.remove("cardinal_components");
			assertChunkHookFilterLoads(h, abs, oldNeo, ns, reg);

			// 2. an old Fabric world: only the Cardinal Components entry, under the old key, through the chunk hook
			CompoundTag oldFabric = (CompoundTag) LegacyMigrationChecks.toLegacy(entry, ns);
			oldFabric.remove("ForgeCaps");
			assertChunkHookFilterLoads(h, abs, oldFabric, ns, reg);

			// 3. the same through the block entity hook (the mod's own block entities)
			CompoundTag oldFabricBe = (CompoundTag) LegacyMigrationChecks.toLegacy(entry, ns);
			oldFabricBe.remove("ForgeCaps");
			oldFabricBe.putString("id", LegacyIds.old(ns, "filing_cabinet").toString());
			BlockPos cab = new BlockPos(5, 2, 5);
			h.setBlock(cab, Content.filingCabinet.get());
			assertFilterLoads(h, h.absolutePos(cab), oldFabricBe, reg);
		}
		h.succeed();
	}

	private static void assertChunkHookFilterLoads(GameTestHelper h, BlockPos abs, CompoundTag old, String ns, net.minecraft.core.HolderLookup.Provider reg) {
		LegacyMigrationChecks.assertLegacyOnly(h, old, ns);
		CompoundTag fakeChunk = new CompoundTag();
		ListTag list = new ListTag();
		list.add(old);
		fakeChunk.put("block_entities", list);
		MinecraftForge.EVENT_BUS.post(new ChunkDataEvent.Load(h.getLevel().getChunkAt(abs), fakeChunk, ChunkType.LEVELCHUNK));
		h.assertTrue(old.getCompound("ForgeCaps").contains(LegacyIds.blockFilterKey(), Tag.TAG_COMPOUND), "the old filter was not turned into the capability: " + old);
		assertFilterLoads(h, abs, old, reg);
	}

	private static void assertFilterLoads(GameTestHelper h, BlockPos abs, CompoundTag tag, net.minecraft.core.HolderLookup.Provider reg) {
		BlockEntity loaded = BlockEntity.loadStatic(abs, h.getLevel().getBlockState(abs), tag, reg);
		BlockFilter g = loaded == null ? null : GameTestUtil.storedFilter(loaded);
		h.assertTrue(g != null, "old block filter not read from " + tag);
		h.assertTrue(g.filter.getItem(0).is(Content.itemFilter.get()), "filter item lost");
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
			h.assertValueEqual(LegacyConfigFiles.fileName(ModConfig.Type.SERVER), "simple_storage_remastered-server.toml", "server file name");
			for (String ns : LegacyIds.OLD_NAMESPACES) {
				Path d = Files.createDirectories(dir.resolve(ns));
				Files.writeString(d.resolve(ns + "-server.toml"), server, StandardCharsets.UTF_8);
				Files.writeString(d.resolve(ns + "-common.toml"), common, StandardCharsets.UTF_8);
				h.assertTrue(LegacyConfigFiles.migrateDir(d), ns + ": nothing migrated");
				h.assertValueEqual(Files.readString(d.resolve("simple_storage_remastered-server.toml")), server, ns + ": server config content");
				h.assertValueEqual(Files.readString(d.resolve("simple_storage_remastered-common.toml")), common, ns + ": common config content");
				h.assertTrue(Files.exists(d.resolve(ns + "-server.toml" + LegacyFiles.MIGRATED_SUFFIX)), ns + ": old server file not kept");
				h.assertFalse(Files.exists(d.resolve(ns + "-server.toml")), ns + ": old server file still active");
				// Runs once: an old file that shows up again never replaces the new one
				Files.writeString(d.resolve(ns + "-server.toml"), "wirelessReach = 99\n", StandardCharsets.UTF_8);
				h.assertFalse(LegacyConfigFiles.migrateDir(d), ns + ": migrated over an existing file");
				h.assertValueEqual(Files.readString(d.resolve("simple_storage_remastered-server.toml")), server, ns + ": the new file was overwritten");
			}
			// Both old names (a v4 install updated to v5): the v5 file is used, the v4 file stays untouched
			Path both = Files.createDirectories(dir.resolve("both"));
			Files.writeString(both.resolve("obscuras_storage-server.toml"), server, StandardCharsets.UTF_8);
			Files.writeString(both.resolve("toms_storage-server.toml"), "wirelessReach = 99\n", StandardCharsets.UTF_8);
			h.assertTrue(LegacyConfigFiles.migrateDir(both), "newest old file not migrated");
			h.assertValueEqual(Files.readString(both.resolve("simple_storage_remastered-server.toml")), server, "the v5 file was not used");
			h.assertTrue(Files.exists(both.resolve("toms_storage-server.toml")), "v4 file touched");
		} catch (IOException e) {
			throw new RuntimeException(e);
		} finally {
			LegacyMigrationChecks.delete(dir);
		}
		h.succeed();
	}

	private static CompoundTag blockEntityTag(CompoundTag chunkTag, BlockPos pos) {
		ListTag list = chunkTag.getList("block_entities", Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag t = list.getCompound(i);
			if (t.getInt("x") == pos.getX() && t.getInt("y") == pos.getY() && t.getInt("z") == pos.getZ())return t;
		}
		return null;
	}
}
