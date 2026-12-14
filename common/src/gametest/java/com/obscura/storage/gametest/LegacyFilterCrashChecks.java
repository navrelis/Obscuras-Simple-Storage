package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestHelpers.*;

import com.google.common.base.Suppliers;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.PlatformInventoryAccess;
import com.obscura.storage.migration.LegacyBlockFilters;
import com.obscura.storage.migration.LegacyFiles;

/**
 * Filters of a world upgraded from 1.20.1 ({@link LegacyBlockFilters}) exist exactly once, whatever is on
 * disk after a crash. Uses the game's own chunk loading: a chunk of its own far away is loaded, unloaded
 * (saved) and loaded again, or only read as a neighbour. A crash is {@code load} without {@code save}; a
 * chunk save that never reached the disk is the chunk's older NBT written back. Each test needs its own
 * batch, the filters that wait are kept in one place. Same file in both loaders' gametest sources.
 */
public final class LegacyFilterCrashChecks {
	private static final String ITEM = Legacy1201Checks.itemFilter("minecraft:diamond");

	private final GameTestHelper h;
	private final ServerLevel level;
	private final ChunkPos chunkPos;
	/** Two chests and a position without a block, all in the chunk. */
	private final BlockPos chest, chest2, empty;
	private final Path dir, file;
	/** The chunk as it was saved before any filter was applied. */
	private CompoundTag before;
	private LevelChunk last;
	/** Filter items a player took off. */
	private int taken;

	private LegacyFilterCrashChecks(GameTestHelper h, int index) {
		this.h = h;
		level = h.getLevel();
		ChunkPos origin = ChunkPos.containing(h.absolutePos(BlockPos.ZERO));
		chunkPos = new ChunkPos(origin.x() + 200 + 20 * index, origin.z() + 200);
		chest = chunkPos.getBlockAt(4, 100, 4);
		chest2 = chunkPos.getBlockAt(8, 100, 8);
		empty = chunkPos.getBlockAt(12, 100, 12);
		try {
			dir = Files.createTempDirectory("obscura-filters-crash");
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
		file = dir.resolve(LegacyBlockFilters.FILE_NAME);
		last = level.getChunk(chunkPos.x(), chunkPos.z());
		level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
		level.setBlockAndUpdate(chest2, Blocks.CHEST.defaultBlockState());
		last.markUnsaved();
	}

	// ---- steps ----

	/** Writes the 1.20.1 file with one filter holding {@code item} at each position. */
	private void writeFile(String item, BlockPos... positions) {
		ListTag list = new ListTag();
		for (BlockPos p : positions)
			list.add(Legacy1201Checks.nbt("{dim:\"" + level.dimension().identifier() + "\",x:" + p.getX() + ",y:" + p.getY() + ",z:" + p.getZ()
					+ ",data:{connected:[{x:0,y:0,z:0}],skip:0b,side:\"down\",filter:" + item + ",priority:1,keepLast:1b}}"));
		CompoundTag data = new CompoundTag();
		data.put("filters", list);
		CompoundTag root = new CompoundTag();
		root.put("data", data);
		root.putInt("DataVersion", 3465);
		try {
			NbtIo.writeCompressed(root, file);
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	/** A server start; without {@link LegacyBlockFilters#save} before it, the last run crashed. */
	private void start(int waiting) {
		assertValueEqual(h, LegacyBlockFilters.load(dir), waiting, "filters read from the file");
	}

	/** Loads the chunk completely, always as a new chunk object read from its saved NBT. */
	private void open() {
		LevelChunk c = level.getChunk(chunkPos.x(), chunkPos.z());
		assertTrue(h, c != last, "the chunk was never unloaded");
		last = c;
	}

	/** Loads the chunk next to it: ours is only read as a neighbour. */
	private void readOnly() {
		level.getChunk(chunkPos.x() + 1, chunkPos.z());
		assertTrue(h, level.getChunk(chunkPos.x(), chunkPos.z(), ChunkStatus.EMPTY, false) instanceof ImposterProtoChunk, "the chunk was not read as a neighbour");
		assertTrue(h, level.getChunkSource().getChunkNow(chunkPos.x(), chunkPos.z()) == null, "the chunk is full, not only read");
	}

	/** Waits until the chunk is unloaded, and saved if it had to be. */
	private GameTestSequence unload(GameTestSequence s) {
		return s.thenIdle(2)
				.thenWaitUntil(() -> assertTrue(h, GameTestHelpers.chunkUnloaded(level, chunkPos), "the chunk is still loaded"))
				.thenIdle(20);
	}

	private CompoundTag readNbt() {
		return level.getChunkSource().chunkMap.read(chunkPos).join().orElseThrow();
	}

	/** The last chunk save never reached the disk. */
	private void loseChunkSave() {
		level.getChunkSource().chunkMap.write(chunkPos, Suppliers.ofInstance(before.copy())).join();
	}

	private int on(BlockPos pos) {
		BlockFilter f = BlockFilter.getFilterAt(level, pos);
		return f == null ? 0 : f.filter.getItem(0).getCount();
	}

	/** A player takes the filter item and removes the configuration of the block. */
	private void takeOff(BlockPos pos) {
		BlockFilter f = BlockFilter.getFilterAt(level, pos);
		assertTrue(h, f != null, "no filter to take off at " + pos);
		ItemStack item = f.filter.removeItem(0, 64);
		Legacy1201Checks.assertItemFilter(h, item, Items.DIAMOND);
		taken += item.getCount();
		PlatformInventoryAccess.removeBlockFilterAt(level, pos);
		last.markUnsaved();
	}

	private void assertFilters(int onChest, int onChest2, int total, String when) {
		assertValueEqual(h, on(chest), onChest, "filter items on the first chest " + when);
		assertValueEqual(h, on(chest2), onChest2, "filter items on the second chest " + when);
		assertValueEqual(h, taken + on(chest) + on(chest2) + on(empty), total, "filter items in total " + when);
	}

	private GameTestSequence begin() {
		return unload(h.startSequence()).thenExecute(() -> before = readNbt());
	}

	private void end(GameTestSequence s) {
		s.thenExecute(() -> {
			LegacyBlockFilters.clear();
			LegacyMigrationChecks.delete(dir);
		}).thenSucceed();
	}

	// ---- X10: no filter is lost ----

	/** The chunk is only read as a neighbour, then loaded in the same run. */
	public static void onlyRead(GameTestHelper h, int index) {
		LegacyFilterCrashChecks t = new LegacyFilterCrashChecks(h, index);
		t.writeFile(ITEM, t.chest);
		GameTestSequence s = t.begin().thenExecute(() -> {
			t.start(1);
			t.readOnly();
		});
		t.end(t.unload(s).thenExecute(() -> {
			t.open();
			t.assertFilters(1, 0, 1, "after the chunk was only read before");
		}));
	}

	/** The chunk is only read as a neighbour, then the server stops normally and starts again. */
	public static void onlyReadThenRestart(GameTestHelper h, int index) {
		LegacyFilterCrashChecks t = new LegacyFilterCrashChecks(h, index);
		t.writeFile(ITEM, t.chest);
		GameTestSequence s = t.begin().thenExecute(() -> {
			t.start(1);
			t.readOnly();
		});
		t.end(t.unload(s).thenExecute(() -> {
			LegacyBlockFilters.save();
			t.start(1);
			t.open();
			t.assertFilters(1, 0, 1, "after a restart, the chunk was only read before");
		}));
	}

	/** A normal stop, but the save of the chunk failed: the file must not be newer than the chunk. */
	public static void chunkSaveFailed(GameTestHelper h, int index) {
		LegacyFilterCrashChecks t = new LegacyFilterCrashChecks(h, index);
		t.writeFile(ITEM, t.chest);
		GameTestSequence s = t.begin().thenExecute(() -> {
			t.start(1);
			t.open();
			t.assertFilters(1, 0, 1, "after the first load");
		});
		t.end(t.unload(s).thenExecute(() -> {
			t.loseChunkSave();
			LegacyBlockFilters.save();
			t.start(1);
			t.open();
			t.assertFilters(1, 0, 1, "after a stop without the chunk save");
		}));
	}

	/**
	 * The chunk was saved and loaded again in the same run, but that save never reached the disk (the second
	 * load can get it from memory): the filter must still be in the file after a normal stop.
	 */
	public static void savedOnlyInMemory(GameTestHelper h, int index) {
		LegacyFilterCrashChecks t = new LegacyFilterCrashChecks(h, index);
		t.writeFile(ITEM, t.chest);
		GameTestSequence s = t.begin().thenExecute(() -> {
			t.start(1);
			t.open();
			t.assertFilters(1, 0, 1, "after the first load");
		});
		s = t.unload(s).thenExecute(() -> {
			t.open();
			t.assertFilters(1, 0, 1, "after the second load");
		});
		t.end(t.unload(s).thenExecute(() -> {
			t.loseChunkSave();
			LegacyBlockFilters.save();
			t.start(1);
			t.open();
			t.assertFilters(1, 0, 1, "after a stop without the chunk saves");
		}));
	}

	/** A crash before the chunk was saved. */
	public static void crashBeforeChunkSave(GameTestHelper h, int index) {
		LegacyFilterCrashChecks t = new LegacyFilterCrashChecks(h, index);
		t.writeFile(ITEM, t.chest);
		GameTestSequence s = t.begin().thenExecute(() -> {
			t.start(1);
			t.open();
			t.assertFilters(1, 0, 1, "after the first load");
		});
		t.end(t.unload(s).thenExecute(() -> {
			t.loseChunkSave();
			t.start(1);
			t.open();
			t.assertFilters(1, 0, 1, "after a crash before the chunk save");
		}));
	}

	/** The block entity can't be created (its mod is missing): the filter waits until there is one. */
	public static void blockEntityMissing(GameTestHelper h, int index) {
		LegacyFilterCrashChecks t = new LegacyFilterCrashChecks(h, index);
		t.writeFile(ITEM, t.chest);
		GameTestSequence s = t.begin().thenExecute(() -> {
			Legacy1201Checks.blockEntityTag(t.before, t.chest).putString("id", "missing_mod:chest");
			t.loseChunkSave();
			t.start(1);
			t.open();
			assertTrue(h, t.last.getBlockEntity(t.chest) == null, "the block entity exists");
			// Vanilla creates a new one as soon as something asks for it
			assertTrue(h, h.getLevel().getBlockEntity(t.chest) != null, "no new block entity");
			t.last.markUnsaved();
		});
		t.end(t.unload(s).thenExecute(() -> {
			LegacyBlockFilters.save();
			t.start(1);
			t.open();
			t.assertFilters(1, 0, 1, "once the block entity exists");
		}));
	}

	/** A filter item that can't be read stays in the file. */
	public static void itemUnreadable(GameTestHelper h, int index) {
		LegacyFilterCrashChecks t = new LegacyFilterCrashChecks(h, index);
		t.writeFile("{id:\"missing_mod:filter\",Count:1b}", t.chest);
		GameTestSequence s = t.begin().thenExecute(() -> {
			t.start(1);
			t.open();
			assertTrue(h, BlockFilter.getFilterAt(h.getLevel(), t.chest) == null, "a filter without its item was applied");
		});
		t.end(t.unload(s).thenExecute(() -> {
			LegacyBlockFilters.save();
			t.start(1);
		}));
	}

	// ---- X11: no filter twice ----

	/** Filter taken off, chunk saved, crash; then the same again, so the second save keeps what the first one wrote. */
	public static void crashAfterChunkSave(GameTestHelper h, int index) {
		LegacyFilterCrashChecks t = new LegacyFilterCrashChecks(h, index);
		t.writeFile(ITEM, t.chest);
		GameTestSequence s = t.begin().thenExecute(() -> {
			t.start(1);
			t.open();
			t.assertFilters(1, 0, 1, "after the first load");
			t.takeOff(t.chest);
		});
		s = t.unload(s).thenExecute(() -> {
			t.start(1);
			t.open();
			t.assertFilters(0, 0, 1, "after a crash");
			t.last.markUnsaved();
		});
		t.end(t.unload(s).thenExecute(() -> {
			t.start(1);
			t.open();
			t.assertFilters(0, 0, 1, "after a second crash");
		}));
	}

	/** Two filters in one chunk, one is taken off; a third one gets its block only after the crash. */
	public static void twoFiltersInOneChunk(GameTestHelper h, int index) {
		LegacyFilterCrashChecks t = new LegacyFilterCrashChecks(h, index);
		t.writeFile(ITEM, t.chest, t.chest2, t.empty);
		GameTestSequence s = t.begin().thenExecute(() -> {
			t.start(3);
			t.open();
			t.assertFilters(1, 1, 2, "after the first load");
			t.takeOff(t.chest);
		});
		s = t.unload(s).thenExecute(() -> {
			t.start(3);
			t.open();
			t.assertFilters(0, 1, 2, "after a crash");
			h.getLevel().setBlockAndUpdate(t.empty, Blocks.BARREL.defaultBlockState());
			t.last.markUnsaved();
		});
		s = t.unload(s).thenExecute(() -> {
			t.open();
			t.assertFilters(0, 1, 3, "once the third block exists");
			t.takeOff(t.empty);
		});
		t.end(t.unload(s).thenExecute(() -> {
			t.start(3);
			t.open();
			t.assertFilters(0, 1, 3, "after a second crash");
		}));
	}

	/**
	 * The file can't be read for one run (half written), and the chunk is saved in that run. The file stays
	 * as it is, and when it can be read again, nothing is applied twice. A half-written temp file is ignored.
	 */
	public static void fileUnreadable(GameTestHelper h, int index) {
		LegacyFilterCrashChecks t = new LegacyFilterCrashChecks(h, index);
		t.writeFile(ITEM, t.chest, t.chest2);
		byte[][] good = new byte[1][];
		GameTestSequence s = t.begin().thenExecute(() -> {
			t.start(2);
			t.open();
			t.takeOff(t.chest);
		});
		s = t.unload(s).thenExecute(() -> {
			try {
				good[0] = Files.readAllBytes(t.file);
				byte[] half = Arrays.copyOf(good[0], good[0].length / 2);
				Files.write(t.file, half);
				t.start(0);
				t.open();
				t.assertFilters(0, 1, 2, "while the file can't be read");
				t.last.markUnsaved();
				LegacyBlockFilters.save();
				assertTrue(h, Arrays.equals(Files.readAllBytes(t.file), half), "the unreadable file was changed");
				Files.write(t.dir.resolve(LegacyBlockFilters.FILE_NAME + ".tmp"), half);
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
		});
		t.end(t.unload(s).thenExecute(() -> {
			try {
				Files.write(t.file, good[0]);
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
			t.start(2);
			t.open();
			t.assertFilters(0, 1, 2, "once the file can be read again");
		}));
	}

	/** Loaded a second and a third time in the same run. */
	public static void secondLoad(GameTestHelper h, int index) {
		LegacyFilterCrashChecks t = new LegacyFilterCrashChecks(h, index);
		t.writeFile(ITEM, t.chest, t.chest2);
		GameTestSequence s = t.begin().thenExecute(() -> {
			t.start(2);
			t.open();
			t.takeOff(t.chest);
		});
		s = t.unload(s).thenExecute(() -> {
			t.open();
			t.assertFilters(0, 1, 2, "after the second load");
			t.last.markUnsaved();
		});
		t.end(t.unload(s).thenExecute(() -> {
			t.open();
			t.assertFilters(0, 1, 2, "after the third load");
		}));
	}

	/** Normal stops and starts: exactly one filter at any time, in the end the file is kept as .migrated. */
	public static void cleanRestarts(GameTestHelper h, int index) {
		LegacyFilterCrashChecks t = new LegacyFilterCrashChecks(h, index);
		t.writeFile(ITEM, t.chest, t.chest2);
		GameTestSequence s = t.begin().thenExecute(() -> {
			t.start(2);
			t.open();
			t.takeOff(t.chest);
		});
		for (int i = 1; i <= 2; i++) {
			String when = "after restart " + i;
			s = t.unload(s).thenExecute(() -> {
				LegacyBlockFilters.save();
				LegacyBlockFilters.load(t.dir);
				t.open();
				t.assertFilters(0, 1, 2, when);
				t.last.markUnsaved();
			});
		}
		t.end(t.unload(s).thenExecute(() -> {
			LegacyBlockFilters.save();
			assertFalse(h, Files.exists(t.file), "the 1.20.1 file is still active");
			assertTrue(h, Files.isRegularFile(t.dir.resolve(LegacyBlockFilters.FILE_NAME + LegacyFiles.MIGRATED_SUFFIX)), "the 1.20.1 file was not kept as .migrated");
			t.start(0);
			t.open();
			t.assertFilters(0, 1, 2, "after the file was retired");
		}));
	}
}
