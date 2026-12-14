package com.obscura.storage.migration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;

import com.google.common.collect.MapMaker;

import com.obscura.storage.StorageMod;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.PlatformInventoryAccess;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;

/**
 * The Inventory Configurator settings of a world upgraded from Minecraft 1.20.1.
 *
 * <p>The 1.20.1 builds keep every block's filter in one saved data file,
 * {@code <world>/data/simple_storage_remastered_block_filters.dat} (v5.x {@code obscuras_storage_block_filters.dat}, before v5.0.0
 * {@code toms_storage_block_filters.dat}): a list of {@code {dim, x, y, z, data}} where {@code data} is the
 * BlockFilter NBT (connected blocks, side, skip, priority, keep last and the filter item as a 1.20.1 item
 * stack). This build keeps the same BlockFilter NBT on the block entity itself (Fabric: a Cardinal Components
 * block component, NeoForge: a data attachment) and never reads that file, so without this every filter,
 * and the filter item in it, would be gone.
 *
 * <p>The file is read once when the server starts ({@link #load}), before any chunk is loaded. Once a chunk
 * is completely loaded ({@link #onChunkLoaded}), its filters are put on their block entities. Not when its
 * NBT is read: a chunk that is only read as a neighbour is never saved, and its block entities are never
 * created. The filter item is upgraded when the filter is read (BlockFilter#deserializeNBT,
 * {@link LegacyData}).
 *
 * <p>The chunk file and this file can't be written together, so after a crash either can be the newer one.
 * That is why the chunk itself knows which filters it got: their positions ({@link #USED_TAG}) are saved in
 * the same NBT as its block entities, and every later save writes them again ({@link #onChunkRead},
 * {@link #onChunkWrite}), even when the file is gone or can't be read. A filter is applied if, and only if,
 * its position is not in there. The file may never be newer than the chunk: an entry leaves it only when
 * the server stopped ({@link #save}) and the first read of its chunk in this run already had the position,
 * so it was on disk before. Once no filter waits, the file is renamed to {@code <name>.migrated}. Filters
 * that can't be applied (no block entity, an item that can't be read) stay in the file and are logged.
 */
public final class LegacyBlockFilters {
	/** The 1.20.1 file (BlockFilterData.ID of the 1.20.1 builds). */
	public static final String FILE_NAME = StorageMod.modid + "_block_filters.dat";
	/** The same file as an old mod id ({@link LegacyIds#OLD_NAMESPACES}) named it. */
	public static String legacyFileName(String namespace) {
		return namespace + "_block_filters.dat";
	}
	/** In the chunk NBT: positions (long array) whose 1.20.1 filter is used. The same on both loaders. */
	public static final String USED_TAG = StorageMod.modid + ":used_1201_filters";
	/** {@link #USED_TAG} without the namespace, to read the entry an old mod id wrote, see {@link #readUsed}. */
	private static final String USED_PATH = ":used_1201_filters";

	private static final Logger LOGGER = LogManager.getLogger(StorageMod.modid);
	private static final String LIST_TAG = "filters";

	private static final class Entry {
		final BlockPos pos;
		final CompoundTag raw;
		/** Whether its chunk was read in this run. */
		boolean read;
		/** Whether the first read had its position in {@link #USED_TAG}: it is on disk. */
		boolean confirmed;

		Entry(BlockPos pos, CompoundTag raw) {
			this.pos = pos;
			this.raw = raw;
		}
	}

	private static final class State {
		final Path file;
		/** Not changed after {@link #load}. */
		final Map<ResourceKey<Level>, Long2ObjectMap<List<Entry>>> entries = new HashMap<>();
		/** Entries without a valid dimension or data; kept when the file is written. */
		final List<CompoundTag> broken = new ArrayList<>();

		State(Path file) {
			this.file = file;
		}

		List<Entry> at(ResourceKey<Level> dim, ChunkPos pos) {
			Long2ObjectMap<List<Entry>> byChunk = entries.get(dim);
			List<Entry> list = byChunk == null ? null : byChunk.get(pos.toLong());
			return list == null ? List.of() : list;
		}
	}

	/** Null while there is no 1.20.1 file (the usual case). */
	private static volatile State state;

	/**
	 * The {@link #USED_TAG} of each chunk object (weak, by identity). It belongs to the object, not to the
	 * position: a chunk that is generated again because it could not be read has none. The arrays are never
	 * changed, a chunk may be saved on another thread.
	 */
	private static final Map<ChunkAccess, long[]> USED = new MapMaker().weakKeys().makeMap();

	private LegacyBlockFilters() {}

	/**
	 * Reads the 1.20.1 file from {@code dataDir} ({@code <world>/data}). Call when a server starts, before its
	 * worlds load.
	 *
	 * @return the number of filters in the file
	 */
	public static int load(Path dataDir) {
		synchronized (LegacyBlockFilters.class) {
			state = null;
			Path file = dataDir.resolve(FILE_NAME);
			for (String ns : LegacyIds.OLD_NAMESPACES) {
				if (!Files.isRegularFile(file))file = dataDir.resolve(legacyFileName(ns));
			}
			if (!Files.isRegularFile(file))return 0;
			CompoundTag root;
			try {
				root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
			} catch (IOException | RuntimeException e) {
				LOGGER.error("Could not read the 1.20.1 block filters in {}, they are not applied", file, e);
				return 0;
			}
			State s = new State(file);
			ListTag list = root.getCompoundOrEmpty("data").getListOrEmpty(LIST_TAG);
			int count = 0;
			for (int i = 0; i < list.size(); i++) {
				CompoundTag t = list.getCompoundOrEmpty(i);
				Identifier dimId = Identifier.tryParse(t.getStringOr("dim", ""));
				if (dimId == null || !t.getCompound("data").isPresent()) {
					LOGGER.warn("Skipping a broken 1.20.1 block filter entry: {}", t);
					s.broken.add(t);
					continue;
				}
				ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, dimId);
				BlockPos pos = new BlockPos(t.getIntOr("x", 0), t.getIntOr("y", 0), t.getIntOr("z", 0));
				s.entries.computeIfAbsent(dim, d -> new Long2ObjectOpenHashMap<>())
				.computeIfAbsent(ChunkPos.asLong(pos), c -> new ArrayList<>()).add(new Entry(pos, t));
				count++;
			}
			if (count == 0) {
				markMigrated(file);
				return 0;
			}
			LOGGER.info("Found {} Inventory Configurator filters of Minecraft 1.20.1 in {}, those not moved yet are moved to their blocks as the chunks load", count, file);
			state = s;
			return count;
		}
	}

	/**
	 * The positions in {@link #USED_TAG} and in the same entry under an old mod id (a chunk saved by v5.x
	 * has {@code obscuras_storage:used_1201_filters}). Missing the old entry would put filters on their
	 * blocks a second time, over settings changed since. The next save writes them all under the new key.
	 */
	public static long[] readUsed(CompoundTag tag) {
		long[] used = tag.getLongArray(USED_TAG).orElse(new long[0]);
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			long[] old = tag.getLongArray(ns + USED_PATH).orElse(new long[0]);
			if (old.length == 0)continue;
			LongSet set = new LongOpenHashSet(used);
			set.addAll(LongArrayList.wrap(old));
			used = set.toLongArray();
		}
		return used;
	}

	/** The chunk NBT {@code tag} was read from disk and {@code chunk} made from it. Any thread. */
	public static void onChunkRead(ResourceKey<Level> dim, ChunkAccess chunk, CompoundTag tag) {
		long[] used = readUsed(tag);
		if (used.length > 0)USED.put(unwrap(chunk), used);
		if (state == null)return;
		synchronized (LegacyBlockFilters.class) {
			State s = state;
			if (s == null)return;
			List<Entry> entries = s.at(dim, chunk.getPos());
			if (entries.isEmpty())return;
			LongSet set = new LongOpenHashSet(used);
			for (Entry e : entries) {
				// A later read can be a save of this run that is not on disk yet
				if (!e.read && set.contains(e.pos.asLong()))e.confirmed = true;
				e.read = true;
			}
		}
	}

	/**
	 * {@code chunk} is completely loaded with its block entities, on the server thread, before it can be
	 * saved: puts the filters it did not get yet on their blocks.
	 */
	public static void onChunkLoaded(Level level, LevelChunk chunk) {
		State s = state;
		if (s == null)return;
		List<Entry> entries = s.at(level.dimension(), chunk.getPos());
		if (entries.isEmpty())return;
		long[] before = USED.get(chunk);
		LongSet used = before == null ? new LongOpenHashSet() : new LongOpenHashSet(before);
		boolean changed = false;
		for (Entry e : entries) {
			if (!used.contains(e.pos.asLong()) && apply(level, chunk, e, s.file)) {
				used.add(e.pos.asLong());
				changed = true;
			}
		}
		if (changed) {
			USED.put(chunk, used.toLongArray());
			chunk.markUnsaved();
		}
	}

	/** {@code tag} is about to be written to disk as the NBT of {@code chunk}. Any thread. */
	public static void onChunkWrite(ChunkAccess chunk, CompoundTag tag) {
		long[] used = USED.get(unwrap(chunk));
		if (used != null)tag.putLongArray(USED_TAG, used);
	}

	/** Puts the filter of {@code e} on its block; returns whether the entry is used now. */
	private static boolean apply(Level level, LevelChunk chunk, Entry e, Path file) {
		CompoundTag data = e.raw.getCompoundOrEmpty("data");
		try {
			// Not level.getBlockEntity, which would wait for this chunk: it is still being loaded
			BlockEntity be = chunk.getBlockEntity(e.pos);
			if (be == null) {
				LOGGER.warn("1.20.1 block filter at {} in {}: no block entity there, kept in {}", e.pos, level.dimension().identifier(), file.getFileName());
				return false;
			}
			if (PlatformInventoryAccess.getBlockFilter(be, false) != null) {
				// Saved with this very filter by v5.1.2 or older (crash before the file was updated), or configured anew
				LOGGER.info("1.20.1 block filter at {} in {}: the block already has a filter, the old one is not applied: {}", e.pos, level.dimension().identifier(), data);
				return true;
			}
			// Read it completely before the block is changed
			BlockFilter read = new BlockFilter(e.pos);
			read.deserializeNBT(level.registryAccess(), data);
			if (read.filter.getItem(0).isEmpty() && !LegacyData.isEmptyStack(data.getCompoundOrEmpty("filter"))) {
				LOGGER.error("1.20.1 block filter at {} in {}: its filter item can't be read, kept in {}: {}", e.pos, level.dimension().identifier(), file.getFileName(), data);
				return false;
			}
			BlockFilter filter = PlatformInventoryAccess.getBlockFilter(be, true);
			if (filter == null)return false;
			filter.deserializeNBT(level.registryAccess(), data);
			return true;
		} catch (RuntimeException ex) {
			LOGGER.error("1.20.1 block filter at {} in {} could not be applied, kept in {}: {}", e.pos, level.dimension().identifier(), file.getFileName(), data, ex);
			return false;
		}
	}

	/**
	 * Updates the file after the server stopped and every region file was closed (which syncs it): entries
	 * that were on disk in their chunk before this run are removed, a file without other entries is renamed
	 * to {@code <name>.migrated}. Forgets the state.
	 */
	public static void save() {
		synchronized (LegacyBlockFilters.class) {
			State s = state;
			state = null;
			if (s == null)return;
			ListTag list = new ListTag();
			boolean changed = false;
			for (Long2ObjectMap<List<Entry>> byChunk : s.entries.values())
				for (List<Entry> entries : byChunk.values())
					for (Entry e : entries) {
						if (e.confirmed)changed = true;
						else list.add(e.raw);
					}
			if (!changed)return;
			if (list.isEmpty()) {
				markMigrated(s.file);
				return;
			}
			int remaining = list.size();
			list.addAll(s.broken);
			CompoundTag data = new CompoundTag();
			data.put(LIST_TAG, list);
			CompoundTag root = new CompoundTag();
			root.put("data", data);
			root.putInt("DataVersion", LegacyData.DATA_VERSION_1_20_1);
			try {
				Path tmp = s.file.resolveSibling(s.file.getFileName() + ".tmp");
				NbtIo.writeCompressed(root, tmp);// Synced to disk before the move
				Files.move(tmp, s.file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
				LOGGER.info("{} Inventory Configurator filters of Minecraft 1.20.1 are still in {}", remaining, s.file);
			} catch (IOException | RuntimeException e) {
				// The old file stays as it was, the chunks know which of its filters they got
				LOGGER.error("Could not update {}", s.file, e);
			}
		}
	}

	/** Forgets the state without touching the file. */
	public static void clear() {
		synchronized (LegacyBlockFilters.class) {
			state = null;
		}
	}

	/** The chunk that is saved later, for a full chunk that was only read so far. */
	private static ChunkAccess unwrap(ChunkAccess chunk) {
		return chunk instanceof ImposterProtoChunk p ? p.getWrapped() : chunk;
	}

	private static void markMigrated(Path file) {
		try {
			Files.move(file, file.resolveSibling(file.getFileName() + LegacyFiles.MIGRATED_SUFFIX), StandardCopyOption.REPLACE_EXISTING);
			LOGGER.info("All Inventory Configurator filters of Minecraft 1.20.1 were moved to their blocks, {} renamed to {}", file.getFileName(), file.getFileName() + LegacyFiles.MIGRATED_SUFFIX);
		} catch (IOException | RuntimeException e) {
			LOGGER.warn("Could not rename {}", file, e);
		}
	}
}
