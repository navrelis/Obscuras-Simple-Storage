package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestHelpers.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;

import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.gametest.GameTest;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.forge.ForgeBlockFilters;
import com.obscura.storage.forge.LegacyConfigFiles;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.migration.LegacyFiles;
import com.obscura.storage.migration.LegacyIds;

/** See {@link MigrationChecks}. */
@GameTestNamespace(StorageMod.modid)
public class MigrationGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void oldRegistryIdsResolve(GameTestHelper h) {
		// Not LegacyMigrationChecks.checkRegistry: Forge's containsKey answers for an alias, so "not registered itself"
		// is asked of the key set here
		checkRegistry(h, BuiltInRegistries.BLOCK, 23);
		checkRegistry(h, BuiltInRegistries.ITEM, 31);
		checkRegistry(h, BuiltInRegistries.BLOCK_ENTITY_TYPE, 18);
		checkRegistry(h, BuiltInRegistries.DATA_COMPONENT_TYPE, 7);
		checkRegistry(h, BuiltInRegistries.MENU, 14);
		// No creative tab: that registry is vanilla only, Forge has no aliases for it, and nothing saves a tab id
		assertTrue(h, BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("stone")) == Blocks.STONE, "vanilla lookup broken");
		assertTrue(h, BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("minecraft", "inventory_cable")).isEmpty(), "another namespace was redirected");
		h.succeed();
	}

	private static <T> void checkRegistry(GameTestHelper h, Registry<T> reg, int entries) {
		int n = 0;
		for (Identifier id : List.copyOf(reg.keySet())) {
			if (!id.getNamespace().equals(StorageMod.modid))continue;
			T v = reg.getValue(id);
			assertTrue(h, v != null, "missing " + id);
			for (String ns : LegacyIds.OLD_NAMESPACES) {
				Identifier old = LegacyIds.old(ns, id.getPath());
				String what = reg.key().identifier() + " " + old;
				assertTrue(h, reg.getValue(old) == v, what + ": get(Identifier)");
				assertTrue(h, reg.getOptional(old).orElse(null) == v, what + ": getOptional");
				assertTrue(h, reg.get(old).map(Holder::value).orElse(null) == v, what + ": getHolder(Identifier)");
				ResourceKey<T> oldKey = ResourceKey.create(reg.key(), old);
				assertTrue(h, reg.getValue(oldKey) == v, what + ": get(ResourceKey)");
				assertTrue(h, reg.get(oldKey).map(Holder::value).orElse(null) == v, what + ": getHolder(ResourceKey)");
				assertTrue(h, ((HolderLookup.RegistryLookup<T>) reg).get(oldKey).map(Holder::value).orElse(null) == v, what + ": lookup");
				assertTrue(h, reg.byNameCodec().parse(NbtOps.INSTANCE, StringTag.valueOf(old.toString())).result().orElse(null) == v, what + ": byNameCodec");
				assertFalse(h, reg.keySet().contains(old), what + ": the old id must not be registered itself");
			}
			n++;
		}
		assertValueEqual(h, n, entries, reg.key().identifier() + ": entries of the mod");
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			assertTrue(h, reg.getOptional(LegacyIds.old(ns, "no_such_entry_" + n)).isEmpty(), reg.key().identifier() + ": an unknown old id resolved in " + ns);
		}
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void oldBlockStatesLoad(GameTestHelper h) {
		MigrationChecks.oldBlockStatesLoad(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void oldItemStacksLoad(GameTestHelper h) {
		MigrationChecks.oldItemStacksLoad(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void oldBlockEntitiesLoad(GameTestHelper h) {
		BlockPos cabinet = new BlockPos(2, 2, 2);
		// The cabinet also carries a block filter: its capability is saved as <old ns>:block_filter
		h.setBlock(cabinet, Content.filingCabinet.get());
		BlockFilter f = BlockFilter.getOrCreateFilterAt(h.getLevel(), h.absolutePos(cabinet));
		assertTrue(h, f != null, "no block filter at the cabinet");
		f.setKeepLast(true);
		f.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));
		assertTrue(h, blockEntity(h, cabinet).saveWithFullMetadata(h.getLevel().registryAccess()).getCompoundOrEmpty(GameTestUtil.FILTER_TAG).contains(LegacyIds.blockFilterKey()), "capability not saved");
		LegacyMigrationChecks.checkBlockEntities(h, cabinet, new BlockPos(5, 2, 5));
		h.succeed();
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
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
			// 1. an old NeoForge world: the attachment under the old key, through the chunk hook. No Forge build saved a
			// filter under an old id (1.20.1 used a file in data/)
			CompoundTag oldNeo = (CompoundTag) LegacyMigrationChecks.toLegacy(entry, ns);
			oldNeo.remove("cardinal_components");
			oldNeo.put("neoforge:attachments", oldNeo.getCompoundOrEmpty(GameTestUtil.FILTER_TAG));
			oldNeo.remove(GameTestUtil.FILTER_TAG);
			LegacyMigrationChecks.assertLegacyOnly(h, oldNeo, ns);
			loadThroughChunkHook(h, oldNeo);
			assertFilterLoads(h, abs, oldNeo, reg);

			// 2. an old Fabric world: only the Cardinal Components entry, under the old key, through the chunk hook
			CompoundTag oldFabric = (CompoundTag) LegacyMigrationChecks.toLegacy(entry, ns);
			oldFabric.remove(GameTestUtil.FILTER_TAG);
			LegacyMigrationChecks.assertLegacyOnly(h, oldFabric, ns);
			loadThroughChunkHook(h, oldFabric);
			assertFilterLoads(h, abs, oldFabric, reg);
		}
		h.succeed();
	}

	/** Reading a chunk turns a foreign filter entry into Forge's (SerializableChunkDataMixin). */
	private static void loadThroughChunkHook(GameTestHelper h, CompoundTag blockEntity) {
		CompoundTag fakeChunk = new CompoundTag();
		ListTag list = new ListTag();
		list.add(blockEntity);
		fakeChunk.put("block_entities", list);
		SerializableChunkData.parse(h.getLevel(), h.getLevel().palettedContainerFactory(), fakeChunk);
	}

	private static void assertFilterLoads(GameTestHelper h, BlockPos abs, CompoundTag tag, HolderLookup.Provider reg) {
		BlockEntity loaded = BlockEntity.loadStatic(abs, h.getLevel().getBlockState(abs), tag, reg);
		assertTrue(h, loaded != null, "block entity not loaded from " + tag);
		BlockFilter g = ForgeBlockFilters.get(loaded, false);
		assertTrue(h, g != null, "old block filter not read from " + tag);
		assertTrue(h, g.filter.getItem(0).is(Content.itemFilter.get()), "filter item lost");
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void oldSavedDataLoads(GameTestHelper h) {
		MigrationChecks.oldSavedDataLoads(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void oldConfigFilesMove(GameTestHelper h) {
		Path dir = null;
		try {
			dir = Files.createTempDirectory("obscura-config-migration");
			String server = "configVersion = 0\nwirelessReach = 16\n";
			String common = "blockedMods = [\"create\"]\n";
			assertValueEqual(h, LegacyConfigFiles.fileName(ModConfig.Type.SERVER), "simple_storage_remastered-server.toml", "server file name");
			for (String ns : LegacyIds.OLD_NAMESPACES) {
				Path d = Files.createDirectories(dir.resolve(ns));
				Files.writeString(d.resolve(ns + "-server.toml"), server, StandardCharsets.UTF_8);
				Files.writeString(d.resolve(ns + "-common.toml"), common, StandardCharsets.UTF_8);
				assertTrue(h, LegacyConfigFiles.migrateDir(d), ns + ": nothing migrated");
				assertValueEqual(h, Files.readString(d.resolve("simple_storage_remastered-server.toml")), server, ns + ": server config content");
				assertValueEqual(h, Files.readString(d.resolve("simple_storage_remastered-common.toml")), common, ns + ": common config content");
				assertTrue(h, Files.exists(d.resolve(ns + "-server.toml" + LegacyFiles.MIGRATED_SUFFIX)), ns + ": old server file not kept");
				assertFalse(h, Files.exists(d.resolve(ns + "-server.toml")), ns + ": old server file still active");
				// Runs once: an old file that shows up again never replaces the new one
				Files.writeString(d.resolve(ns + "-server.toml"), "wirelessReach = 99\n", StandardCharsets.UTF_8);
				assertFalse(h, LegacyConfigFiles.migrateDir(d), ns + ": migrated over an existing file");
				assertValueEqual(h, Files.readString(d.resolve("simple_storage_remastered-server.toml")), server, ns + ": the new file was overwritten");
			}
			// Both old names (a v4 install updated to v5): the v5 file is used, the v4 file stays untouched
			Path both = Files.createDirectories(dir.resolve("both"));
			Files.writeString(both.resolve("obscuras_storage-server.toml"), server, StandardCharsets.UTF_8);
			Files.writeString(both.resolve("toms_storage-server.toml"), "wirelessReach = 99\n", StandardCharsets.UTF_8);
			assertTrue(h, LegacyConfigFiles.migrateDir(both), "newest old file not migrated");
			assertValueEqual(h, Files.readString(both.resolve("simple_storage_remastered-server.toml")), server, "the v5 file was not used");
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
