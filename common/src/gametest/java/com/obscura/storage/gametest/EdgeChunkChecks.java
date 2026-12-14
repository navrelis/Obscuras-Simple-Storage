package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestHelpers.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;

import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.platform.services.IStorageHelper;
import com.obscura.storage.Content;
import com.obscura.storage.block.entity.IInventoryConnector;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.obscura.storage.inventory.InventorySlot;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.inventory.filter.IFilter;
import com.obscura.storage.inventory.filter.ItemPredicate;
import com.obscura.storage.util.Priority;

/**
 * Inventories at the edge of the loaded area. Above ticket level 33 a chunk can stay in memory, but the game no
 * longer marks it as unsaved when something in it changes, so a change there is lost when it unloads. Only tickets
 * set the levels here, and only the game saves, unloads and loads the chunks; the tests never mark or clear one.
 * Every item must exist exactly once after a real unload and reload, and using an access must never load a chunk.
 * Every problem of a test is reported, not only the first one. Same file in both loaders' gametest sources.
 */
public final class EdgeChunkChecks {
	private static final TicketType TICKET = new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION);
	/** The last level at which the game marks changed chunks as unsaved. */
	private static final int LAST_SAVED_LEVEL = 33;
	/** Items of each kind that are stored at the start. */
	private static final int START = 10;

	/** Three chunks in a row (A, B, C), and the tickets that hold them. */
	private static final class Edge {
		final GameTestHelper h;
		final ServerLevel level;
		final ChunkPos[] chunks = new ChunkPos[3];
		final LevelChunk[] last = new LevelChunk[3];
		final List<String> problems = new ArrayList<>();
		/** Blocks with items, and their block entities when the start state was made. */
		final Map<BlockPos, BlockEntity> containers = new LinkedHashMap<>();
		/** Items that were made, and those the test holds. */
		final Map<Item, Integer> made = new LinkedHashMap<>(), hand = new LinkedHashMap<>();
		/** The ticket of the edge state: A ticks (32), B is full (33). Without it only B is full. */
		final boolean network;
		final List<BlockInventoryAccess> accesses = new ArrayList<>();

		Edge(GameTestHelper h, int index, boolean network) {
			this.h = h;
			this.network = network;
			level = h.getLevel();
			for (int i = 0; i < 3; i++)chunks[i] = new ChunkPos(2000 + 20 * index + i, 2000);
			fullTicket(true);
			for (int i = 0; i < 3; i++)last[i] = level.getChunk(chunks[i].x(), chunks[i].z());
		}

		// ---- blocks ----

		/** The last block of B before the border to C. */
		BlockPos nearPos() {
			return chunks[1].getBlockAt(15, 100, 8);
		}

		/** The first block of C. */
		BlockPos farPos() {
			return chunks[2].getBlockAt(0, 100, 8);
		}

		void container(BlockPos pos, BlockState state, ItemStack... items) {
			level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			Container c = (Container) level.getBlockEntity(pos);
			for (int i = 0; i < items.length; i++) {
				c.setItem(i, items[i].copy());
				made.merge(items[i].getItem(), items[i].getCount(), Integer::sum);
			}
			containers.put(pos, level.getBlockEntity(pos));
		}

		/**
		 * On Fabric every lookup of a vanilla chest reads its block entity from the level, which loads its chunk and
		 * so hides a loss. A barrel is found through the block entity the access keeps.
		 */
		void single(Block block) {
			container(farPos(), block.defaultBlockState(), new ItemStack(Items.EMERALD, START));
		}

		/** Emeralds in B's half, gold in C's half; B's half has no room, so new items must go into C's half. */
		void doubleChest() {
			ItemStack[] near = new ItemStack[27];
			near[0] = new ItemStack(Items.EMERALD, START);
			for (int i = 1; i < near.length; i++)near[i] = new ItemStack(Items.COBBLESTONE, 64);
			BlockState s = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
			container(nearPos(), s.setValue(ChestBlock.TYPE, ChestType.LEFT), near);
			container(farPos(), s.setValue(ChestBlock.TYPE, ChestType.RIGHT), new ItemStack(Items.GOLD_INGOT, START));
		}

		BlockInventoryAccess access(BlockPos pos) {
			BlockInventoryAccess a = IStorageHelper.INSTANCE.blockAccess();
			a.onLoad(level, pos, Direction.UP, () -> true);
			assertTrue(h, a.exists(), "START STATE: no inventory found at " + pos);
			accesses.add(a);
			return a;
		}

		// ---- tickets and chunks ----

		/** All three chunks tick. */
		void fullTicket(boolean add) {
			ticket(add, chunks[1], 3);
		}

		/** C is in memory one level below full. */
		void edgeTicket(boolean add) {
			ticket(add, network ? chunks[0] : chunks[1], network ? 1 : 0);
		}

		private void ticket(boolean add, ChunkPos pos, int radius) {
			if (add)level.getChunkSource().addTicketWithRadius(TICKET, pos, radius);
			else level.getChunkSource().removeTicketWithRadius(TICKET, pos, radius);
		}

		/** The ticket level, or 999 when the chunk is not in memory. */
		int ticketLevel(int chunk) {
			String s = level.getChunkSource().getChunkDebugData(chunks[chunk]);
			return "null".equals(s) ? 999 : Integer.parseInt(s.substring(0, s.indexOf('\n')));
		}

		boolean hasChunk(int chunk) {
			return level.getChunkSource().hasChunk(chunks[chunk].x(), chunks[chunk].z());
		}

		boolean allFull() {
			boolean full = true;
			for (ChunkPos c : chunks)
				full &= level.getChunkSource().getChunkNow(c.x(), c.z()) != null && level.areEntitiesLoaded(c.pack()) && level.shouldTickBlocksAt(c.pack());
			return full;
		}

		boolean allUnloaded() {
			for (int i = 0; i < 3; i++)
				if (!GameTestHelpers.chunkUnloaded(level, chunks[i]) || level.areEntitiesLoaded(chunks[i].pack()))return false;
			return true;
		}

		/** Proves the state the bug needs. A failure here is no red result: the test did not test anything. */
		void assertEdgeState() {
			String s = "START STATE: levels " + ticketLevel(0) + " " + ticketLevel(1) + " " + ticketLevel(2) + ": ";
			assertTrue(h, ticketLevel(1) == LAST_SAVED_LEVEL && hasChunk(1), s + "B must be at the last saved level");
			assertTrue(h, ticketLevel(2) == LAST_SAVED_LEVEL + 1 && !hasChunk(2), s + "C must be one level below full");
			for (int i = 0; i < 3; i++)assertTrue(h, !last[i].isUnsaved(), s + "chunk " + "ABC".charAt(i) + " has unsaved changes");
			assertSameBlockEntities(s);
			if (network) {
				assertTrue(h, level.shouldTickBlocksAt(chunks[0].pack()), s + "A must tick");
				assertTrue(h, !level.shouldTickBlocksAt(chunks[1].pack()), s + "B must not tick");
			}
		}

		/** The chunks were never unloaded: the same block entities, still in the same chunk objects. */
		void assertSameBlockEntities(String s) {
			containers.forEach((p, be) -> {
				LevelChunk c = last[ChunkPos.containing(p).x() - chunks[0].x()];
				assertTrue(h, !be.isRemoved() && c.getBlockEntities().get(p) == be, s + "another block entity at " + p);
			});
		}

		// ---- checks ----

		void check(boolean ok, String problem) {
			if (!ok)problems.add(problem);
		}

		/** Call it in the same tick: a chunk that a lookup loaded is only kept for a moment. */
		void checkNotLoaded(String when) {
			check(!hasChunk(2) && ticketLevel(2) == LAST_SAVED_LEVEL + 1, when + " loaded the chunk of C (level " + ticketLevel(2) + ")");
		}

		void checkTotals() {
			made.forEach((item, n) -> {
				int held = hand.getOrDefault(item, 0), stored = 0;
				for (BlockPos p : containers.keySet())
					if (level.getBlockEntity(p) instanceof Container c)stored += GameTestUtil.count(c, item);
				check(held + stored == n, item + " after the reload: " + n + " expected, " + stored + " stored + " + held + " taken or left over = " + (held + stored));
			});
		}

		void checkListed(IInventoryChangeTracker tr, String name, Item item, int expected) {
			tr.getChangeTracker(level);
			long n = tr.streamWrappedStacks(false).filter(s -> s.getStack().is(item)).mapToLong(StoredItemStack::getQuantity).sum();
			check(n == expected, name + " lists " + n + " " + item + ", expected " + expected);
		}

		// ---- items ----

		void hold(Item item, int n) {
			hand.merge(item, n, Integer::sum);
		}

		// Scans first, like everything in the mod that moves items: on NeoForge only scanned slots are searched

		int push(IInventoryAccess a, Item item, int n) {
			a.tracker().getChangeTracker(level);
			made.merge(item, n, Integer::sum);
			int rest = a.pushStack(new ItemStack(item, n)).getCount();
			hold(item, rest);
			return n - rest;
		}

		int pull(IInventoryAccess a, Item item, int n) {
			a.tracker().getChangeTracker(level);
			int got = a.pullMatchingStack(new ItemStack(item), n).getCount();
			hold(item, got);
			return got;
		}
	}

	// ---- the steps of a test ----

	/**
	 * Everything is loaded and ticks, {@code bind} uses the inventories, then everything is saved and the tickets
	 * change: C stays in memory below full.
	 */
	private static GameTestSequence toEdge(Edge e, Runnable bind) {
		return e.h.startSequence()
				.thenWaitUntil(() -> assertTrue(e.h, e.allFull(), "START STATE: the chunks are not loaded"))
				.thenIdle(20)
				.thenExecute(bind)
				.thenIdle(5)
				.thenExecute(() -> {
					e.level.getChunkSource().save(true);
					e.edgeTicket(true);
					e.fullTicket(false);
				})
				.thenWaitUntil(() -> assertTrue(e.h, e.ticketLevel(2) == LAST_SAVED_LEVEL + 1, "START STATE: C is at level " + e.ticketLevel(2)))
				.thenIdle(5)
				.thenExecute(e::assertEdgeState);
	}

	/** Back to full without an unload: the same block entities. */
	private static GameTestSequence back(Edge e, GameTestSequence s) {
		return s.thenExecute(() -> {
			e.fullTicket(true);
			e.edgeTicket(false);
		})
				.thenWaitUntil(() -> assertTrue(e.h, e.allFull(), "the chunks did not come back"))
				.thenExecute(() -> e.assertSameBlockEntities("START STATE: after coming back: "));
	}

	/**
	 * The chunks unload (the game saves them only when they are marked) and are read again as new chunks. Every
	 * item must exist once, and the bound accesses must work with the new block entities.
	 */
	private static void finish(Edge e, GameTestSequence s) {
		s.thenExecute(() -> {
			e.edgeTicket(false);
			e.fullTicket(false);
		})
				.thenIdle(2)
				.thenWaitUntil(() -> assertTrue(e.h, e.allUnloaded(), "the chunks are still loaded"))
				.thenIdle(20)
				.thenExecute(() -> {
					for (BlockInventoryAccess a : e.accesses)e.check(!a.exists(), "an access found an inventory in an unloaded chunk");
					e.check(e.allUnloaded(), "using an access loaded an unloaded chunk");
				})
				.thenIdle(2)
				.thenWaitUntil(() -> assertTrue(e.h, e.allUnloaded(), "the chunks are still loaded"))
				.thenIdle(5)
				.thenExecute(() -> {
					e.fullTicket(true);
					for (int i = 0; i < 3; i++) {
						LevelChunk c = e.level.getChunk(e.chunks[i].x(), e.chunks[i].z());
						assertTrue(e.h, c != e.last[i], "START STATE: a chunk was never unloaded");
						e.last[i] = c;
					}
					e.checkTotals();
				})
				.thenWaitUntil(() -> assertTrue(e.h, e.allFull(), "the chunks are not loaded again"))
				.thenIdle(2)
				.thenExecute(() -> {
					for (BlockInventoryAccess a : e.accesses) {
						int before = GameTestUtil.count((Container) e.level.getBlockEntity(e.farPos()), Items.DIAMOND);
						e.check(e.push(a, Items.DIAMOND, 1) == 1, "an access does not work after the reload");
						e.check(GameTestUtil.count((Container) e.level.getBlockEntity(e.farPos()), Items.DIAMOND) == before + 1,
								"an item inserted after the reload is not in the loaded block");
					}
					e.accesses.forEach(IInventoryAccess::markInvalid);
					e.fullTicket(false);
					assertTrue(e.h, e.problems.isEmpty(), String.join("; ", e.problems));
				})
				.thenSucceed();
	}

	/** Inserts and extracts at the edge, then unloads. */
	private static void use(Edge e, GameTestSequence s, IInventoryAccess[] access, Item... stored) {
		finish(e, s.thenExecute(() -> {
			e.push(access[0], Items.DIAMOND, 8);
			e.checkNotLoaded("inserting");
			for (Item i : stored) {
				e.pull(access[0], i, 6);
				e.checkNotLoaded("taking " + i);
			}
		}));
	}

	// ---- an access that was bound earlier ----

	public static void single(GameTestHelper h, int index, Block block) {
		Edge e = new Edge(h, index, false);
		e.single(block);
		IInventoryAccess[] a = new IInventoryAccess[1];
		use(e, toEdge(e, () -> a[0] = e.access(e.farPos())), a, Items.EMERALD);
	}

	/** Bound to the half whose chunk stays full. */
	public static void doubleFromFullHalf(GameTestHelper h, int index) {
		Edge e = new Edge(h, index, false);
		e.doubleChest();
		IInventoryAccess[] a = new IInventoryAccess[1];
		use(e, toEdge(e, () -> a[0] = e.access(e.nearPos())), a, Items.EMERALD, Items.GOLD_INGOT);
	}

	/** Bound to the half whose chunk is below full. */
	public static void doubleFromEdgeHalf(GameTestHelper h, int index) {
		Edge e = new Edge(h, index, false);
		e.doubleChest();
		IInventoryAccess[] a = new IInventoryAccess[1];
		use(e, toEdge(e, () -> a[0] = e.access(e.farPos())), a, Items.EMERALD, Items.GOLD_INGOT);
	}

	private static final IFilter NO_FILTER = new IFilter() {
		private final ItemPredicate all = s -> true;

		@Override
		public ItemPredicate getItemPred() {
			return all;
		}

		@Override
		public boolean isKeepLast() {
			return false;
		}

		@Override
		public Priority getPriority() {
			return Priority.NORMAL;
		}
	};

	/** Slots found while the chunk was full and kept (as a hopper does), also behind a filter. */
	public static void keptSlots(GameTestHelper h, int index, boolean filtered) {
		Edge e = new Edge(h, index, false);
		e.single(Blocks.BARREL);
		InventorySlot[] slots = new InventorySlot[2];
		finish(e, toEdge(e, () -> {
			IInventoryAccess a = e.access(e.farPos());
			if (filtered)a = IStorageHelper.INSTANCE.filtered(a, NO_FILTER);
			IInventoryChangeTracker tr = a.tracker();
			tr.getChangeTracker(e.level);
			slots[0] = tr.findSlot(s -> s.getStack().is(Items.EMERALD), false);
			slots[1] = tr.findSlotDest(new StoredItemStack(new ItemStack(Items.DIAMOND, 8)));
			assertTrue(h, slots[0] != null && slots[1] != null, "START STATE: no slots found");
		}).thenExecute(() -> {
			e.made.merge(Items.DIAMOND, 8, Integer::sum);
			e.hold(Items.DIAMOND, slots[1].insert(new ItemStack(Items.DIAMOND, 8)).getCount());
			e.checkNotLoaded("inserting");
			e.hold(Items.EMERALD, slots[0].extract(6).getCount());
			e.checkNotLoaded("taking");
		}));
	}

	// ---- back to full without an unload ----

	private static IInventoryConnector connector(Collection<IInventoryAccess> inventories) {
		return new IInventoryConnector() {
			@Override
			public IInventoryAccess getMergedHandler() {
				return null;
			}

			@Override
			public Collection<IInventoryAccess> getConnectedInventories() {
				return inventories;
			}

			@Override
			public Collection<IInventoryConnector> getConnectedConnectors() {
				return List.of();
			}

			@Override
			public boolean hasConnectedInventories() {
				return true;
			}
		};
	}

	/**
	 * The accesses and a network that was built at the edge must work again with what the block holds now, and
	 * must not keep reporting changes.
	 *
	 * @param slots the number of slots the network offers to other mods
	 * @param size  the slots of the block
	 */
	private static void comesBack(Edge e, ToIntFunction<MultiInventoryAccess> slots, Consumer<Edge> bind, int size, Item... stored) {
		MultiInventoryAccess net = IStorageHelper.INSTANCE.multi();
		List<IInventoryAccess> members = new ArrayList<>();
		IInventoryConnector connector = connector(members);
		long[] change = new long[3];
		GameTestSequence s = toEdge(e, () -> {
			bind.accept(e);
			members.addAll(e.accesses);
			for (BlockInventoryAccess a : e.accesses) {
				for (Item i : stored)e.checkListed(a.tracker(), "START STATE: the access", i, START);
			}
			assertTrue(e.h, e.problems.isEmpty(), String.join("; ", e.problems));
		}).thenExecute(() -> {
			net.build(connector, List.of());
			e.checkNotLoaded("building the network");
			for (BlockInventoryAccess a : e.accesses) {
				for (Item i : stored)e.checkListed(a.tracker(), "at the edge, the access", i, 0);
				e.check(a.getSlotCount() == 0, "at the edge, the access has " + a.getSlotCount() + " slots");
			}
			for (Item i : stored)e.checkListed(net.tracker(), "at the edge, the network", i, 0);
			e.checkNotLoaded("reading");
			change[0] = net.tracker().getChangeTracker(e.level);
			// Another mod changes the block: after coming back, the network must not show the old contents
			((Container) e.containers.get(e.farPos())).setItem(20, new ItemStack(Items.IRON_INGOT, 3));
			e.made.merge(Items.IRON_INGOT, 3, Integer::sum);
		});
		finish(e, back(e, s).thenIdle(5)
				// As its connector does every 5 ticks
				.thenExecute(() -> net.build(connector, List.of()))
				.thenIdle(1)
				.thenExecute(() -> {
					for (BlockInventoryAccess a : e.accesses) {
						e.check(a.exists(), "the access does not come back");
						e.check(a.getSlotCount() == size, "after coming back, the access has " + a.getSlotCount() + " slots, expected " + size);
						for (Item i : stored)e.checkListed(a.tracker(), "after coming back, the access", i, START);
						e.checkListed(a.tracker(), "after coming back, the access", Items.IRON_INGOT, 3);
					}
					for (Item i : stored)e.checkListed(net.tracker(), "after coming back, the network", i, START);
					e.checkListed(net.tracker(), "after coming back, the network", Items.IRON_INGOT, 3);
					int n = slots.applyAsInt(net);
					e.check(n == size, "after coming back, the network offers " + n + " slots, expected " + size);
					change[1] = net.tracker().getChangeTracker(e.level);
					e.check(change[1] != change[0], "the network did not report the change after coming back");
					change[2] = e.accesses.get(0).tracker().getChangeTracker(e.level);
				})
				.thenIdle(1)
				.thenExecuteFor(10, () -> {
					String p = "a change is reported although nothing changed";
					if (net.tracker().getChangeTracker(e.level) != change[1] || e.accesses.get(0).tracker().getChangeTracker(e.level) != change[2])
						e.check(e.problems.contains(p), p);
				})
				.thenExecute(() -> {
					e.check(e.push(net, Items.DIAMOND, 8) == 8, "inserting does not work after coming back");
					for (Item i : stored)e.check(e.pull(net, i, 6) == 6, "taking " + i + " does not work after coming back");
					e.check(e.last[2].isUnsaved(), "the items moved after coming back would not be saved");
				}));
	}

	public static void singleComesBack(GameTestHelper h, int index, ToIntFunction<MultiInventoryAccess> slots) {
		Edge e = new Edge(h, index, false);
		e.single(Blocks.BARREL);
		comesBack(e, slots, t -> t.access(t.farPos()), 27, Items.EMERALD);
	}

	/** Both halves are bound, and the network must still count the chest once. */
	public static void doubleComesBack(GameTestHelper h, int index, ToIntFunction<MultiInventoryAccess> slots) {
		Edge e = new Edge(h, index, false);
		e.doubleChest();
		comesBack(e, slots, t -> {
			t.access(t.nearPos());
			t.access(t.farPos());
		}, 54, Items.EMERALD, Items.GOLD_INGOT);
	}

	// ---- real connectors ----

	/** Connector A ticks, B (joined by cable) is full but doesn't tick, and keeps the barrel in C. */
	private static InventoryConnectorBlockEntity placeNetwork(Edge e) {
		e.single(Blocks.BARREL);
		BlockPos a = e.chunks[0].getBlockAt(15, 100, 8);
		e.level.setBlockAndUpdate(a, Content.connector.get().defaultBlockState());
		e.level.setBlockAndUpdate(e.nearPos(), Content.connector.get().defaultBlockState());
		for (BlockPos p = a.east(); !p.equals(e.nearPos()); p = p.east())
			e.level.setBlockAndUpdate(p, Block.updateFromNeighbourShapes(Content.invCable.get().defaultBlockState(), e.level, p));
		return (InventoryConnectorBlockEntity) e.level.getBlockEntity(a);
	}

	private static void checkNetworkFound(Edge e, InventoryConnectorBlockEntity a) {
		assertTrue(e.h, a.getInventoryCount() == 1, "START STATE: A's network has " + a.getInventoryCount() + " inventories");
	}

	private static GameTestSequence networkAtEdge(Edge e, InventoryConnectorBlockEntity a) {
		return toEdge(e, () -> {
			checkNetworkFound(e, a);
			e.checkListed(a.getInventoryAccess().tracker(), "START STATE: the network", Items.EMERALD, START);
			assertTrue(e.h, e.problems.isEmpty(), String.join("; ", e.problems));
		})
				// Longer than any regular check of a connector (at most every 100 ticks)
				.thenExecuteFor(120, () -> assertTrue(e.h, !e.hasChunk(2), "START STATE: something loaded the chunk of C"))
				.thenExecute(() -> {
					e.assertEdgeState();
					checkNetworkFound(e, a);
				});
	}

	public static void network(GameTestHelper h, int index) {
		Edge e = new Edge(h, index, true);
		InventoryConnectorBlockEntity a = placeNetwork(e);
		use(e, networkAtEdge(e, a), new IInventoryAccess[] {a.getInventoryAccess()}, Items.EMERALD);
	}

	public static void networkComesBack(GameTestHelper h, int index) {
		Edge e = new Edge(h, index, true);
		InventoryConnectorBlockEntity a = placeNetwork(e);
		finish(e, back(e, networkAtEdge(e, a)).thenIdle(10).thenExecute(() -> {
			checkNetworkFound(e, a);
			e.checkListed(a.getInventoryAccess().tracker(), "after coming back, the network", Items.EMERALD, START);
			e.check(e.push(a.getInventoryAccess(), Items.DIAMOND, 8) == 8, "inserting does not work after coming back");
			e.check(e.pull(a.getInventoryAccess(), Items.EMERALD, 6) == 6, "taking does not work after coming back");
		}));
	}
}
