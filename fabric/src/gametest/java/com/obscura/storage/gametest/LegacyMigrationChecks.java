package com.obscura.storage.gametest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.DimensionDataStorage;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.IPaintable;
import com.obscura.storage.block.InventoryCableBlock;
import com.obscura.storage.migration.LegacyFiles;
import com.obscura.storage.migration.LegacyIds;
import com.obscura.storage.block.entity.FilingCabinetBlockEntity;
import com.obscura.storage.block.entity.FilteredInventoryCableConnectorBlockEntity;
import com.obscura.storage.block.entity.PaintedBlockEntity;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.BlockFilterData;
import com.obscura.storage.util.Priority;
import com.obscura.storage.inventory.RemoteConnections;

/**
 * Loader independent checks for loading data saved by an older version (ids in the {@code obscuras_storage}
 * namespace of v5.x or the {@code toms_storage} namespace of v4.x), used by the loader's MigrationGameTests.
 * Every check runs for both old namespaces. Same file in both loaders' gametest sources.
 */
public final class LegacyMigrationChecks {
	private LegacyMigrationChecks() {}

	/** Every string (keys and values) of {@code tag} with {@code simple_storage_remastered:} replaced by {@code <ns>:}. */
	public static Tag toLegacy(Tag tag, String ns) {
		if (tag instanceof CompoundTag c) {
			CompoundTag out = new CompoundTag();
			for (String k : c.getAllKeys())out.put(legacy(k, ns), toLegacy(c.get(k), ns));
			return out;
		}
		if (tag instanceof ListTag l) {
			ListTag out = new ListTag();
			for (Tag e : l)out.add(toLegacy(e, ns));
			return out;
		}
		if (tag instanceof StringTag s)return StringTag.valueOf(legacy(s.getAsString(), ns));
		return tag.copy();
	}

	private static String legacy(String s, String ns) {
		return s.replace(StorageMod.modid + ":", ns + ":");
	}

	public static void assertLegacyOnly(GameTestHelper h, Tag tag, String ns) {
		String s = tag.toString();
		GameTestUtil.assertFalse(h, s.contains(StorageMod.modid), "test data still has a new id: " + s);
		GameTestUtil.assertTrue(h, s.contains(ns + ":"), "test data has no old id: " + s);
	}

	/** No string of {@code tag} names an old namespace any more. */
	public static void assertCurrentOnly(GameTestHelper h, Tag tag, String what) {
		for (String ns : LegacyIds.OLD_NAMESPACES)GameTestUtil.assertFalse(h, tag.toString().contains(ns), what + " still has an old id: " + tag);
	}

	/**
	 * Every entry of {@code reg} in the mod's namespace is found under its old id by the by-name lookups
	 * (and the by-name codec), while the old id is not registered itself.
	 *
	 * @param holderLookups also check the holder lookups by key (getHolder, HolderGetter). Fabric resolves
	 *        them (MappedRegistryMixin); Forge's registry aliases only cover the lookups by name.
	 * @return the number of entries checked
	 */
	public static <T> int checkRegistry(GameTestHelper h, Registry<T> reg, boolean holderLookups) {
		int n = 0;
		for (ResourceLocation id : List.copyOf(reg.keySet())) {
			if (!id.getNamespace().equals(StorageMod.modid))continue;
			for (String ns : LegacyIds.OLD_NAMESPACES) {
				ResourceLocation old = LegacyIds.old(ns, id.getPath());
				T v = reg.get(id);
				String what = reg.key().location() + " " + old;
				GameTestUtil.assertTrue(h, v != null, "missing " + id);
				GameTestUtil.assertTrue(h, reg.get(old) == v, what + ": get(ResourceLocation)");
				GameTestUtil.assertTrue(h, reg.getOptional(old).orElse(null) == v, what + ": getOptional");
				ResourceKey<T> oldKey = ResourceKey.create(reg.key(), old);
				GameTestUtil.assertTrue(h, reg.get(oldKey) == v, what + ": get(ResourceKey)");
				GameTestUtil.assertTrue(h, reg.byNameCodec().parse(NbtOps.INSTANCE, StringTag.valueOf(old.toString())).result().orElse(null) == v, what + ": byNameCodec");
				if (holderLookups) {
					GameTestUtil.assertTrue(h, reg.getHolder(oldKey).map(Holder::value).orElse(null) == v, what + ": getHolder(ResourceKey)");
				}
				GameTestUtil.assertFalse(h, reg.keySet().contains(old), what + ": the old id must not be registered itself");
			}
			n++;
		}
		GameTestUtil.assertTrue(h, n > 0, "no entries of the mod in " + reg.key().location());
		// Nothing else changes: unknown old ids stay unknown, other namespaces are untouched
		for (String ns : LegacyIds.OLD_NAMESPACES)GameTestUtil.assertTrue(h, reg.getOptional(LegacyIds.old(ns, "no_such_entry_" + n)).isEmpty(), reg.key().location() + ": an unknown old id resolved");
		return n;
	}

	/**
	 * The registries this mod registers into: 27 blocks (with the three {@code ts.*} painted variants
	 * and the Filtered Connector converter), 32 items, 19 block entity types, 14 menus (1.19.2 has no creative tab registry).
	 */
	public static void checkVanillaRegistries(GameTestHelper h, boolean holderLookups) {
		GameTestUtil.eq(checkRegistry(h, Registry.BLOCK, holderLookups), 27, "blocks");
		GameTestUtil.eq(checkRegistry(h, Registry.ITEM, holderLookups), 32, "items");
		GameTestUtil.eq(checkRegistry(h, Registry.BLOCK_ENTITY_TYPE, holderLookups), 19, "block entity types");
		GameTestUtil.eq(checkRegistry(h, Registry.MENU, holderLookups), 14, "menu types");
		// The ts.* painted blocks and the converter keep their paths
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			GameTestUtil.assertTrue(h, Registry.BLOCK.get(LegacyIds.old(ns, "ts.inventory_cable_painted")) == Content.invCablePainted.get(), ns + " painted cable");
			GameTestUtil.assertTrue(h, Registry.BLOCK.get(LegacyIds.old(ns, "ts.inventory_cable_connector_painted")) == Content.invCableConnectorPainted.get(), ns + " painted connector");
			GameTestUtil.assertTrue(h, Registry.BLOCK.get(LegacyIds.old(ns, "ts.inventory_proxy_painted")) == Content.invProxyPainted.get(), ns + " painted proxy");
			GameTestUtil.assertTrue(h, Registry.BLOCK.get(LegacyIds.old(ns, "inventory_cable_connector_filtered")) == Content.invCableConnectorFiltered.get(), ns + " filtered connector block");
			GameTestUtil.assertTrue(h, Registry.ITEM.get(LegacyIds.old(ns, "inventory_cable_connector_filtered")) == Content.invCableConnectorFiltered.get().asItem(), ns + " filtered connector item");
			GameTestUtil.assertTrue(h, Registry.BLOCK_ENTITY_TYPE.get(LegacyIds.old(ns, "inventory_cable_connector_filtered")) == Content.invCableConnectorFilteredTile.get(), ns + " filtered connector block entity");
		}
		GameTestUtil.assertTrue(h, Registry.BLOCK.get(new ResourceLocation("stone")) == Blocks.STONE, "vanilla lookup broken");
		GameTestUtil.assertTrue(h, Registry.ITEM.getOptional(new ResourceLocation("minecraft", "inventory_cable")).isEmpty(), "another namespace was redirected");
	}

	/**
	 * Block states as a chunk palette (BlockState.CODEC) and painted blocks (IPaintable, NBT) store them.
	 *
	 * @param holderLookups also NbtUtils.readBlockState with the level's holder lookup (structures)
	 */
	public static void checkBlockStates(GameTestHelper h, boolean holderLookups) {
		for (String ns : LegacyIds.OLD_NAMESPACES)checkBlockStates(h, holderLookups, ns);
	}

	private static void checkBlockStates(GameTestHelper h, boolean holderLookups, String ns) {
		BlockState st = Content.invCable.get().defaultBlockState().setValue(InventoryCableBlock.NORTH, true).setValue(InventoryCableBlock.UP, true);
		CompoundTag old = (CompoundTag) toLegacy(NbtUtils.writeBlockState(st), ns);
		assertLegacyOnly(h, old, ns);
		BlockState viaCodec = BlockState.CODEC.parse(NbtOps.INSTANCE, old).result().orElse(null);
		GameTestUtil.eq(viaCodec, st, "palette entry (BlockState.CODEC)");
		GameTestUtil.eq(IPaintable.readBlockState(h.getLevel(), old), st, "painted state (IPaintable)");
		GameTestUtil.eq(IPaintable.readBlockState(null, old), st, "painted state without a level (IPaintable)");
		if (holderLookups) {
			GameTestUtil.eq(NbtUtils.readBlockState(old), st, "NbtUtils.readBlockState");
		}
		BlockState painted = Content.invCablePainted.get().defaultBlockState();
		GameTestUtil.eq(BlockState.CODEC.parse(NbtOps.INSTANCE, toLegacy(NbtUtils.writeBlockState(painted), ns)).result().orElse(null), painted, "ts.* painted block in a palette");
	}

	/** The stacks whose NBT holds ids of this mod. */
	public static List<ItemStack> legacyStacks() {
		ItemStack filter = GameTestUtil.itemFilter(Items.DIAMOND, Items.IRON_INGOT);
		ItemStack filterWithModItem = GameTestUtil.itemFilter(Content.terminal.get().asItem(), Content.paintingKit.get());
		ItemStack terminal = new ItemStack(Content.advWirelessTerminal.get());
		CompoundTag t = terminal.getOrCreateTag();
		t.putInt("BindX", 10);
		t.putInt("BindY", 64);
		t.putInt("BindZ", -3);
		t.putString("BindDim", "minecraft:overworld");
		ItemStack painted = new ItemStack(Content.invCableFramed.get(), 7);
		painted.getOrCreateTagElement("BlockEntityTag").put("block", NbtUtils.writeBlockState(Content.inventoryTrim.get().defaultBlockState()));
		ItemStack kit = new ItemStack(Content.paintingKit.get());
		kit.getOrCreateTag().put("block", NbtUtils.writeBlockState(Content.invCable.get().defaultBlockState().setValue(InventoryCableBlock.EAST, true)));
		ItemStack tagFilter = new ItemStack(Content.tagItemFliter.get());
		ListTag tags = new ListTag();
		tags.add(StringTag.valueOf(StorageMod.modid + ":trims"));
		tags.add(StringTag.valueOf("minecraft:logs"));
		tagFilter.getOrCreateTag().put("tags", tags);
		tagFilter.getOrCreateTag().putBoolean("allowlist", true);
		return List.of(filter, filterWithModItem, terminal, painted, kit, tagFilter, GameTestUtil.conditionFilter(), new ItemStack(Content.invCableConnectorFiltered.get(), 2));
	}

	/** Item stacks with the old item id and old ids in their NBT load with all their data, saved again in the current format. */
	public static void checkItemStacks(GameTestHelper h) {
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			for (ItemStack s : legacyStacks()) {
				CompoundTag current = s.save(new CompoundTag());
				CompoundTag old = (CompoundTag) toLegacy(current, ns);
				assertLegacyOnly(h, old, ns);
				ItemStack parsed = ItemStack.of(old);
				GameTestUtil.assertTrue(h, parsed.getItem() == s.getItem() && parsed.getCount() == s.getCount(), "old stack " + old + " loaded as " + parsed);
				GameTestUtil.eq(parsed.save(new CompoundTag()), current, "stack data after loading the old format");
			}
			// The painted item still names its block, the tag filter its tags
			ItemStack painted = ItemStack.of((CompoundTag) toLegacy(legacyStacks().get(3).save(new CompoundTag()), ns));
			GameTestUtil.assertTrue(h, painted.getHoverName().getString().contains(Content.inventoryTrim.get().getName().getString()), "painted item name: " + painted.getHoverName().getString());
		}
	}

	/**
	 * A Filing Cabinet (items with ids in their NBT inside) and a painted block saved with old ids load as
	 * the new block entities with all their data: saving them again gives exactly the current format.
	 */
	public static void checkBlockEntities(GameTestHelper h, BlockPos cabinetPos, BlockPos paintedPos) {
		h.setBlock(cabinetPos, Content.filingCabinet.get());
		FilingCabinetBlockEntity cab = (FilingCabinetBlockEntity) h.getBlockEntity(cabinetPos);
		List<ItemStack> stacks = legacyStacks();
		for (int i = 0; i < stacks.size(); i++)cab.getInv().setItem(i, stacks.get(i));
		cab.getInv().setItem(stacks.size(), new ItemStack(Items.COBBLESTONE, 12));
		checkBlockEntity(h, cabinetPos);

		h.setBlock(paintedPos, Content.paintedTrim.get());
		PaintedBlockEntity pbe = (PaintedBlockEntity) h.getBlockEntity(paintedPos);
		BlockState paint = Content.invCable.get().defaultBlockState().setValue(InventoryCableBlock.EAST, true);
		pbe.setPaintedBlockState(paint);
		PaintedBlockEntity loaded = (PaintedBlockEntity) checkBlockEntity(h, paintedPos);
		GameTestUtil.eq(loaded.getPaintedBlockState(), paint, "painted state");

		// A ts.* painted block (own block id, the painted block entity type)
		BlockPos p2 = paintedPos.above();
		h.setBlock(p2, Content.invCablePainted.get());
		((PaintedBlockEntity) h.getBlockEntity(p2)).setPaintedBlockState(Content.inventoryTrim.get().defaultBlockState());
		checkBlockEntity(h, p2);
	}

	public static BlockEntity checkBlockEntity(GameTestHelper h, BlockPos rel) {
		BlockEntity be = h.getBlockEntity(rel);
		CompoundTag current = be.saveWithFullMetadata();
		BlockEntity loaded = null;
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			CompoundTag old = (CompoundTag) toLegacy(current, ns);
			assertLegacyOnly(h, old, ns);
			loaded = BlockEntity.loadStatic(h.absolutePos(rel), h.getBlockState(rel), old);
			GameTestUtil.assertTrue(h, loaded != null, "old block entity " + old + " was not loaded");
			GameTestUtil.assertTrue(h, loaded.getType() == be.getType(), "loaded as " + loaded.getType());
			CompoundTag again = loaded.saveWithFullMetadata();
			GameTestUtil.eq(again, current, "block entity data after loading the old format");
			assertCurrentOnly(h, again, "saved block entity");
		}
		return loaded;
	}

	/** The removed Filtered Connector, saved with its old id, still loads as the converter block entity. */
	public static void checkFilteredConnectorLoads(GameTestHelper h, BlockPos rel) {
		h.setBlock(rel, Content.invCableConnectorFiltered.get());
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			CompoundTag old = new CompoundTag();
			old.putString("id", LegacyIds.old(ns, "inventory_cable_connector_filtered").toString());
			old.putInt("x", h.absolutePos(rel).getX());
			old.putInt("y", h.absolutePos(rel).getY());
			old.putInt("z", h.absolutePos(rel).getZ());
			BlockEntity loaded = BlockEntity.loadStatic(h.absolutePos(rel), h.getBlockState(rel), old);
			GameTestUtil.assertTrue(h, loaded instanceof FilteredInventoryCableConnectorBlockEntity, ns + " filtered connector loaded as " + loaded);
		}
	}

	/** Old saved data file layout: {@code {data: ..., DataVersion: n}}, gzip compressed (as SavedData#save writes it). */
	private static void writeSavedData(Path file, CompoundTag data) throws IOException {
		CompoundTag root = new CompoundTag();
		root.put("data", data);
		root.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
		NbtIo.writeCompressed(root, file.toFile());
	}

	/** Inventory Link channels in {@code obscuras_storage_rc.dat} or {@code toms_storage_rc.dat} are moved to the new file and read. */
	public static void checkSavedData(GameTestHelper h) {
		for (String ns : LegacyIds.OLD_NAMESPACES)checkSavedData(h, ns);
		checkNewestSavedDataWins(h);
	}

	private static void checkSavedData(GameTestHelper h, String ns) {
		var server = h.getLevel().getServer();
		Path dir = null;
		try {
			dir = Files.createTempDirectory("obscura-rc-migration");
			Player owner = h.makeMockPlayer();
			DimensionDataStorage scratch = new DimensionDataStorage(dir.resolve("scratch").toFile(), server.getFixerUpper());
			RemoteConnections rc = RemoteConnections.load(scratch);
			CompoundTag ch = new CompoundTag();
			ch.putString(RemoteConnections.DISPLAY_NAME, "Old channel");
			ch.putBoolean(RemoteConnections.PUBLIC_TAG, true);
			UUID channel = rc.makeChannel(ch, owner);
			GameTestUtil.assertTrue(h, channel != null, "channel not created");
			Path oldFile = dir.resolve(RemoteConnections.legacyId(ns) + ".dat");
			Path newFile = dir.resolve(RemoteConnections.ID + ".dat");
			GameTestUtil.eq(RemoteConnections.legacyId(ns), ns + "_rc", "old file name");
			writeSavedData(oldFile, rc.save(new CompoundTag()));

			GameTestUtil.assertTrue(h, RemoteConnections.migrateLegacyFile(dir), "old file not migrated");
			GameTestUtil.assertTrue(h, Files.isRegularFile(newFile), "new file missing");
			GameTestUtil.assertFalse(h, Files.exists(oldFile), "old file still in place");
			GameTestUtil.assertTrue(h, Files.isRegularFile(dir.resolve(RemoteConnections.legacyId(ns) + ".dat" + LegacyFiles.MIGRATED_SUFFIX)), "old file not kept as .migrated");
			GameTestUtil.assertFalse(h, RemoteConnections.migrateLegacyFile(dir), "migration ran twice");

			RemoteConnections.Channel c = RemoteConnections.load(new DimensionDataStorage(dir.toFile(), server.getFixerUpper())).getChannel(channel);
			GameTestUtil.assertTrue(h, c != null, "channel lost");
			GameTestUtil.eq(c.displayName, "Old channel", "channel name");
			GameTestUtil.assertTrue(h, c.publicChannel, "public flag lost");
			GameTestUtil.eq(c.owner, owner.getUUID(), "owner");
		} catch (IOException e) {
			throw new RuntimeException(e);
		} finally {
			delete(dir);
		}
	}

	/** A world with both old files (v4 data a v5 version already moved): the v5 file is used, the v4 file stays untouched. */
	private static void checkNewestSavedDataWins(GameTestHelper h) {
		var server = h.getLevel().getServer();
		Path dir = null;
		try {
			dir = Files.createTempDirectory("obscura-rc-migration-both");
			Player owner = h.makeMockPlayer();
			RemoteConnections v5 = RemoteConnections.load(new DimensionDataStorage(dir.resolve("v5").toFile(), server.getFixerUpper()));
			CompoundTag ch = new CompoundTag();
			ch.putString(RemoteConnections.DISPLAY_NAME, "v5 channel");
			UUID channel5 = v5.makeChannel(ch, owner);
			RemoteConnections v4 = RemoteConnections.load(new DimensionDataStorage(dir.resolve("v4").toFile(), server.getFixerUpper()));
			ch.putString(RemoteConnections.DISPLAY_NAME, "v4 channel");
			UUID channel4 = v4.makeChannel(ch, owner);
			Path file5 = dir.resolve(RemoteConnections.legacyId(LegacyIds.OBSCURA_NAMESPACE) + ".dat");
			Path file4 = dir.resolve(RemoteConnections.legacyId(LegacyIds.TOMS_NAMESPACE) + ".dat");
			writeSavedData(file5, v5.save(new CompoundTag()));
			writeSavedData(file4, v4.save(new CompoundTag()));
			byte[] v4Bytes = Files.readAllBytes(file4);

			GameTestUtil.assertTrue(h, RemoteConnections.migrateLegacyFile(dir), "old file not migrated");
			GameTestUtil.assertFalse(h, Files.exists(file5), "v5 file still in place");
			GameTestUtil.assertTrue(h, Files.isRegularFile(dir.resolve(file5.getFileName() + LegacyFiles.MIGRATED_SUFFIX)), "v5 file not kept as .migrated");
			GameTestUtil.assertTrue(h, java.util.Arrays.equals(Files.readAllBytes(file4), v4Bytes), "v4 file changed");
			GameTestUtil.assertFalse(h, RemoteConnections.migrateLegacyFile(dir), "migration ran twice");
			RemoteConnections loaded = RemoteConnections.load(new DimensionDataStorage(dir.toFile(), server.getFixerUpper()));
			GameTestUtil.assertTrue(h, loaded.getChannel(channel5) != null, "v5 channel lost");
			GameTestUtil.assertTrue(h, loaded.getChannel(channel4) == null, "v4 channel read although a v5 file exists");
		} catch (IOException e) {
			throw new RuntimeException(e);
		} finally {
			delete(dir);
		}
	}

	/**
	 * Inventory Configurator settings (block filters, on a vanilla chest and on a mod block) in
	 * {@code <old namespace>_block_filters.dat}, with old item ids in the filter item, are moved to the new
	 * file and read with all their settings.
	 */
	public static void checkBlockFilterData(GameTestHelper h, BlockPos chestRel, BlockPos cabinetRel) {
		for (String ns : LegacyIds.OLD_NAMESPACES)checkBlockFilterData(h, chestRel, cabinetRel, ns);
	}

	private static void checkBlockFilterData(GameTestHelper h, BlockPos chestRel, BlockPos cabinetRel, String ns) {
		var server = h.getLevel().getServer();
		var level = h.getLevel();
		BlockPos chest = h.absolutePos(chestRel);
		BlockPos cabinet = h.absolutePos(cabinetRel);
		Path dir = null;
		try {
			dir = Files.createTempDirectory("obscura-filter-migration");
			BlockFilterData data = BlockFilterData.load(new DimensionDataStorage(dir.resolve("scratch").toFile(), server.getFixerUpper()));
			BlockFilter f = data.getFilterAt(level, chest, true);
			f.setSkip(true);
			f.filter.setItem(0, GameTestUtil.itemFilter(Content.terminal.get().asItem()));
			BlockFilter g = data.getFilterAt(level, cabinet, true);
			g.setKeepLast(true);
			g.setPriority(Priority.HIGH);
			g.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));
			CompoundTag current = data.save(new CompoundTag());
			Tag old = toLegacy(current, ns);
			assertLegacyOnly(h, old, ns);
			Path oldFile = dir.resolve(BlockFilterData.legacyId(ns) + ".dat");
			GameTestUtil.eq(BlockFilterData.legacyId(ns), ns + "_block_filters", "old file name");
			writeSavedData(oldFile, (CompoundTag) old);

			GameTestUtil.assertTrue(h, BlockFilterData.migrateLegacyFile(dir), "old file not migrated");
			GameTestUtil.assertTrue(h, Files.isRegularFile(dir.resolve(BlockFilterData.ID + ".dat")), "new file missing");
			GameTestUtil.assertTrue(h, Files.isRegularFile(dir.resolve(BlockFilterData.legacyId(ns) + ".dat" + LegacyFiles.MIGRATED_SUFFIX)), "old file not kept as .migrated");
			GameTestUtil.assertFalse(h, BlockFilterData.migrateLegacyFile(dir), "migration ran twice");

			BlockFilterData loaded = BlockFilterData.load(new DimensionDataStorage(dir.toFile(), server.getFixerUpper()));
			BlockFilter lf = loaded.getFilterAt(level, chest, false);
			GameTestUtil.assertTrue(h, lf != null && lf.skip(), "chest filter lost");
			GameTestUtil.assertTrue(h, lf.filter.getItem(0).is(Content.itemFilter.get()), "chest filter item lost");
			BlockFilter lg = loaded.getFilterAt(level, cabinet, false);
			GameTestUtil.assertTrue(h, lg != null && lg.isKeepLast() && lg.getPriority() == Priority.HIGH, "cabinet filter settings lost");
			CompoundTag again = loaded.save(new CompoundTag());
			GameTestUtil.eq(again, current, "block filter data after loading the old format");
			assertCurrentOnly(h, again, "saved block filters");
		} catch (IOException e) {
			throw new RuntimeException(e);
		} finally {
			delete(dir);
		}
	}

	public static void delete(Path dir) {
		if (dir == null)return;
		try (Stream<Path> s = Files.walk(dir)) {
			s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
		} catch (IOException e) {
			// temp dir, best effort
		}
	}
}
