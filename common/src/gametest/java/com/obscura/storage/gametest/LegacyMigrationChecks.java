package com.obscura.storage.gametest;

import com.obscura.storage.util.ValueTags;
import static com.obscura.storage.gametest.GameTestHelpers.*;

import net.minecraft.core.HolderLookup;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.DimensionDataStorage;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.components.TagFilterComponent;
import com.obscura.storage.block.InventoryCableBlock;
import com.obscura.storage.block.entity.FilingCabinetBlockEntity;
import com.obscura.storage.block.entity.PaintedBlockEntity;
import com.obscura.storage.components.WorldPos;
import com.obscura.storage.inventory.ChannelVisibility;
import com.obscura.storage.inventory.RemoteConnections;
import com.obscura.storage.migration.LegacyFiles;
import com.obscura.storage.migration.LegacyIds;

/**
 * Loader independent checks for loading data saved under an old mod id ({@code obscuras_storage} of v5.x,
 * {@code toms_storage} before v5.0.0; every check runs for both), used by the loader's MigrationGameTests.
 * Same file in both loaders' gametest sources.
 */
public final class LegacyMigrationChecks {
	private LegacyMigrationChecks() {}

	/** Every string (keys and values) of {@code tag} with {@code simple_storage_remastered:} replaced by {@code <ns>:}. */
	public static Tag toLegacy(Tag tag, String ns) {
		if (tag instanceof CompoundTag c) {
			CompoundTag out = new CompoundTag();
			for (String k : c.keySet())out.put(legacy(k, ns), toLegacy(c.get(k), ns));
			return out;
		}
		if (tag instanceof ListTag l) {
			ListTag out = new ListTag();
			for (Tag e : l)out.add(toLegacy(e, ns));
			return out;
		}
		if (tag instanceof StringTag s)return StringTag.valueOf(legacy(s.value(), ns));
		return tag.copy();
	}

	private static String legacy(String s, String ns) {
		return s.replace(StorageMod.modid + ":", ns + ":");
	}

	public static void assertLegacyOnly(GameTestHelper h, Tag tag, String ns) {
		String s = tag.toString();
		assertFalse(h, s.contains(StorageMod.modid), "test data still has a new id: " + s);
		assertTrue(h, s.contains(ns + ":"), "test data has no old id: " + s);
	}

	/**
	 * Every entry of {@code reg} in the mod's namespace is found under its id in each old namespace by
	 * every by-name lookup (and the by-name codec), while the old id is not registered itself.
	 *
	 * @param aliasIsKey what {@code containsKey(old id)} answers: true for Forge's registry aliases
	 *
	 * @return the number of entries checked
	 */
	public static <T> int checkRegistry(GameTestHelper h, Registry<T> reg) {
		return checkRegistry(h, reg, false);
	}

	public static <T> int checkRegistry(GameTestHelper h, Registry<T> reg, boolean aliasIsKey) {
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
				assertTrue(h, reg.containsKey(old) == aliasIsKey, what + ": containsKey");
				assertFalse(h, reg.keySet().contains(old), what + ": the old id must not be registered itself");
			}
			n++;
		}
		assertTrue(h, n > 0, "no entries of the mod in " + reg.key().identifier());
		// Nothing else changes: unknown old ids stay unknown, other namespaces are untouched
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			assertTrue(h, reg.getOptional(LegacyIds.old(ns, "no_such_entry_" + n)).isEmpty(), reg.key().identifier() + ": an unknown old id resolved in " + ns);
		}
		return n;
	}

	public static void checkVanillaRegistries(GameTestHelper h) {
		checkVanillaRegistries(h, false, true);
	}

	/** @param creativeTabs false where the creative tab registry has no aliases (Forge: vanilla only, tab ids are not saved) */
	public static void checkVanillaRegistries(GameTestHelper h, boolean aliasIsKey, boolean creativeTabs) {
		assertValueEqual(h, checkRegistry(h, BuiltInRegistries.BLOCK, aliasIsKey), 23, "blocks");
		assertValueEqual(h, checkRegistry(h, BuiltInRegistries.ITEM, aliasIsKey), 31, "items");
		assertValueEqual(h, checkRegistry(h, BuiltInRegistries.BLOCK_ENTITY_TYPE, aliasIsKey), 18, "block entity types");
		assertValueEqual(h, checkRegistry(h, BuiltInRegistries.DATA_COMPONENT_TYPE, aliasIsKey), 7, "data component types");
		assertValueEqual(h, checkRegistry(h, BuiltInRegistries.MENU, aliasIsKey), 14, "menu types");
		if (creativeTabs)assertValueEqual(h, checkRegistry(h, BuiltInRegistries.CREATIVE_MODE_TAB, aliasIsKey), 1, "creative tabs");
		assertTrue(h, BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("stone")) == Blocks.STONE, "vanilla lookup broken");
		assertTrue(h, BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("minecraft", "inventory_cable")).isEmpty(), "another namespace was redirected");
	}

	/** Block states as a chunk palette (BlockState.CODEC) and NbtUtils (structures, painted blocks) store them. */
	public static void checkBlockStates(GameTestHelper h) {
		BlockState st = Content.invCable.get().defaultBlockState().setValue(InventoryCableBlock.NORTH, true).setValue(InventoryCableBlock.UP, true);
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			Tag old = toLegacy(NbtUtils.writeBlockState(st), ns);
			assertLegacyOnly(h, old, ns);
			BlockState viaCodec = BlockState.CODEC.parse(NbtOps.INSTANCE, old).result().orElse(null);
			assertValueEqual(h, viaCodec, st, "palette entry (BlockState.CODEC) " + ns);
			BlockState viaNbt = NbtUtils.readBlockState(h.getLevel().holderLookup(Registries.BLOCK), (CompoundTag) old);
			assertValueEqual(h, viaNbt, st, "NbtUtils.readBlockState " + ns);
		}
	}

	/**
	 * Item stacks with the old item id and old data component ids keep all their data, also a Tag Filter
	 * holding one of the mod's own tags under the old name.
	 */
	public static void checkItemStacks(GameTestHelper h) {
		var reg = h.getLevel().registryAccess();
		ItemStack filter = GameTestUtil.itemFilter(Items.DIAMOND, Items.IRON_INGOT);
		ItemStack terminal = new ItemStack(Content.advWirelessTerminal.get());
		terminal.set(Content.boundPosComponent.get(), new WorldPos(Level.OVERWORLD, new BlockPos(10, 64, -3)));
		terminal.set(Content.restockComponent.get(), true);
		ItemStack painted = new ItemStack(Content.invCableFramed.get(), 7);
		painted.set(Content.paintComponent.get(), Content.inventoryTrim.get().defaultBlockState());
		ItemStack tags = new ItemStack(Content.tagItemFilter.get());
		tags.set(Content.tagFilterComponent.get(), new TagFilterComponent(List.of(ItemTags.LOGS,
				TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(StorageMod.modid, "trims"))), true));
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			for (ItemStack s : List.of(filter, terminal, painted, tags, GameTestUtil.conditionFilter())) {
				Tag current = ValueTags.saveStack(reg, s);
				Tag old = toLegacy(current, ns);
				assertLegacyOnly(h, old, ns);
				ItemStack parsed = ValueTags.parseStack(reg, old).orElse(ItemStack.EMPTY);
				// Compared through the saved form: some components hold lists of stacks (no equals)
				assertTrue(h, parsed.getItem() == s.getItem() && parsed.getCount() == s.getCount(), "old stack " + old + " loaded as " + parsed);
				assertValueEqual(h, ValueTags.saveStack(reg, parsed), current, "stack data after loading the old format " + ns);
			}
		}
	}

	/**
	 * A Filing Cabinet (items with components inside) and a painted block saved with old ids load as the
	 * new block entities with all their data: saving them again gives exactly the current format.
	 */
	public static void checkBlockEntities(GameTestHelper h, BlockPos cabinetPos, BlockPos paintedPos) {
		var reg = h.getLevel().registryAccess();
		h.setBlock(cabinetPos, Content.filingCabinet.get());
		FilingCabinetBlockEntity cab = blockEntity(h, cabinetPos);
		cab.getInv().setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));
		cab.getInv().setItem(1, new ItemStack(Content.wirelessTerminal.get()));
		cab.getInv().setItem(2, new ItemStack(Items.COBBLESTONE, 12));
		checkBlockEntity(h, cabinetPos, reg);

		h.setBlock(paintedPos, Content.paintedTrim.get());
		PaintedBlockEntity pbe = blockEntity(h, paintedPos);
		pbe.setPaintedBlockState(Content.invCable.get().defaultBlockState().setValue(InventoryCableBlock.EAST, true));
		checkBlockEntity(h, paintedPos, reg);
	}

	public static void checkBlockEntity(GameTestHelper h, BlockPos rel, net.minecraft.core.HolderLookup.Provider reg) {
		BlockEntity be = blockEntity(h, rel);
		CompoundTag current = be.saveWithFullMetadata(reg);
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			CompoundTag old = (CompoundTag) toLegacy(current, ns);
			assertLegacyOnly(h, old, ns);
			BlockEntity loaded = BlockEntity.loadStatic(h.absolutePos(rel), h.getBlockState(rel), old, reg);
			assertTrue(h, loaded != null, "old block entity " + old + " was not loaded");
			assertTrue(h, loaded.getType() == be.getType(), "loaded as " + loaded.getType());
			CompoundTag again = loaded.saveWithFullMetadata(reg);
			assertValueEqual(h, again, current, "block entity data after loading the old format " + ns);
		}
	}

	/** Inventory Link channels in {@code obscuras_storage_rc.dat} or {@code toms_storage_rc.dat} are moved to the new file and read. */
	public static void checkSavedData(GameTestHelper h) {
		var server = h.getLevel().getServer();
		Path dir = null;
		try {
			dir = Files.createTempDirectory("obscura-rc-migration");
			Player owner = h.makeMockPlayer(GameType.SURVIVAL);
			DimensionDataStorage scratch = new DimensionDataStorage(dir.resolve("scratch"), server.getFixerUpper(), server.registryAccess());
			RemoteConnections rc = RemoteConnections.load(scratch);
			UUID channel = rc.makeChannel("Old channel", ChannelVisibility.PUBLIC, owner);
			assertTrue(h, channel != null, "channel not created");
			// The file as an older version left it (same layout SavedData writes)
			CompoundTag root = new CompoundTag();
			root.put("data", rc.save());
			NbtUtils.addCurrentDataVersion(root);
			for (String ns : LegacyIds.OLD_NAMESPACES) {
				Path d = Files.createDirectories(dir.resolve(ns));
				Path oldFile = d.resolve(RemoteConnections.legacyId(ns) + ".dat");
				Path newFile = d.resolve(RemoteConnections.ID + ".dat");
				NbtIo.writeCompressed(root, oldFile);

				assertTrue(h, RemoteConnections.migrateLegacyFile(d), ns + ": old file not migrated");
				assertTrue(h, Files.isRegularFile(newFile), ns + ": new file missing");
				assertFalse(h, Files.exists(oldFile), ns + ": old file still in place");
				assertTrue(h, Files.isRegularFile(d.resolve(RemoteConnections.legacyId(ns) + ".dat" + LegacyFiles.MIGRATED_SUFFIX)), ns + ": old file not kept as .migrated");
				assertFalse(h, RemoteConnections.migrateLegacyFile(d), ns + ": migration ran twice");

				RemoteConnections.Channel ch = RemoteConnections.load(new DimensionDataStorage(d, server.getFixerUpper(), server.registryAccess())).getChannel(channel);
				assertTrue(h, ch != null, ns + ": channel lost");
				assertValueEqual(h, ch.displayName, "Old channel", "channel name");
				assertTrue(h, ch.visibility == ChannelVisibility.PUBLIC, "public flag lost");
				assertValueEqual(h, ch.owner, owner.getUUID(), "owner");
			}

			// Both old files (a v4 world played on v5): the v5 file is used, the v4 file stays untouched
			Path both = Files.createDirectories(dir.resolve("both"));
			NbtIo.writeCompressed(root, both.resolve(RemoteConnections.legacyId(LegacyIds.OBSCURA_NAMESPACE) + ".dat"));
			Path toms = both.resolve(RemoteConnections.legacyId(LegacyIds.TOMS_NAMESPACE) + ".dat");
			Files.write(toms, new byte[] {1, 2, 3});
			assertTrue(h, RemoteConnections.migrateLegacyFile(both), "newest old file not migrated");
			assertTrue(h, RemoteConnections.load(new DimensionDataStorage(both, server.getFixerUpper(), server.registryAccess())).getChannel(channel) != null, "v5 channel not used");
			assertTrue(h, Files.isRegularFile(toms), "v4 file touched");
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
