package com.obscura.storage.gametest;

import java.lang.reflect.Method;
import net.minecraft.util.thread.ReentrantBlockableEventLoop;
import net.minecraft.server.TickTask;
import net.minecraft.server.MinecraftServer;
import static com.obscura.storage.gametest.GameTestHelpers.*;

import com.google.common.base.Suppliers;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import net.minecraft.network.HashedStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import com.obscura.storage.Content;
import com.obscura.storage.components.ConditionFilterComponent;
import com.obscura.storage.components.ConfiguratorComponent;
import com.obscura.storage.components.SimpleItemFilterComponent;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.menu.ConditionFilterMenu;
import com.obscura.storage.menu.InventoryConfiguratorMenu;
import com.obscura.storage.menu.ItemFilterMenu;
import com.obscura.storage.util.Priority;

/**
 * What a player changes with the Inventory Configurator is saved, and nothing else: the filter of a double
 * chest across a chunk border is stored in one half ({@code main}) and opened through either half. A real
 * player sends real packets. Before that, the chunks are read from disk and saved by the game, and they are
 * never marked or cleared by the test. Then the player
 * leaves, the chunks are unloaded (saved only if they are marked) and read again, and every filter item must
 * exist exactly once: in the blocks, in the player's saved file or on the ground. Every problem of both
 * runs is reported, not only the first one. Same file in both loaders' gametest sources.
 */
public final class ConfiguratorSaveChecks {
	/** How a run ends. */
	private enum End {
		/** The player closes the menu and leaves. */
		CLOSE,
		/** The player leaves with the menu open. */
		DISCONNECT,
		/** The server saves everything with the menu open, as when it stops; nothing after that is on disk. */
		STOP
	}

	/** The filter slot, and the first hotbar slot in the menus of the Configurator and the Item Filter. */
	private static final int FILTER = 0, HOTBAR = 28, ITEM_FILTER_HOTBAR = 36;

	private static final class Run {
		final GameTestHelper h;
		final ServerLevel level;
		final String name;
		/** The half with the filter, the other half in the next chunk, a barrel in a third chunk. */
		final BlockPos main, other, third;
		/** The half the player clicks. */
		final BlockPos clicked;
		final ChunkPos[] chunks;
		final LevelChunk[] last = new LevelChunk[3];
		final List<String> problems = new ArrayList<>();
		/** Filter items that were made. */
		int itemFilters, conditionFilters;
		ServerPlayer player;
		CompoundTag[] stopped;

		Run(GameTestHelper h, int index, boolean clickMain) {
			this.h = h;
			level = h.getLevel();
			name = clickMain ? "main half clicked" : "other half clicked";
			ChunkPos first = new ChunkPos(1000 + 40 * index + (clickMain ? 0 : 20), 1000);
			main = first.getBlockAt(15, 100, 0);
			other = main.east();
			third = main.north(2);
			clicked = clickMain ? main : other;
			chunks = new ChunkPos[] {first, ChunkPos.containing(other), ChunkPos.containing(third)};
			for (int i = 0; i < chunks.length; i++) {
				last[i] = level.getChunk(chunks[i].x(), chunks[i].z());
				last[i].markUnsaved();// Only for the start state, which is read from disk before the test
			}
			BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
			level.setBlockAndUpdate(main, chest.setValue(ChestBlock.TYPE, ChestType.LEFT));
			level.setBlockAndUpdate(other, chest.setValue(ChestBlock.TYPE, ChestType.RIGHT));
			level.setBlockAndUpdate(third, Blocks.BARREL.defaultBlockState());
		}

		// ---- checks ----

		void check(boolean ok, String problem) {
			if (!ok)problems.add(name + ": " + problem);
		}

		/** Runs a part of the test; what goes wrong is reported at the end. */
		void attempt(Runnable r) {
			try {
				r.run();
			} catch (RuntimeException e) {
				problems.add(name + ": " + e);
			}
		}

		/** The chunks that would be saved now, as "main other third". */
		void expectMarked(String expected, String when) {
			StringBuilder b = new StringBuilder();
			String[] names = {"main", "other", "third"};
			for (int i = 0; i < chunks.length; i++)
				if (last[i].isUnsaved())b.append(b.isEmpty() ? "" : " ").append(names[i]);
			check(expected.contentEquals(b), "chunks to save " + when + " should be [" + expected + "] but are [" + b + "]");
		}

		BlockFilter filter(BlockPos pos) {
			return BlockFilter.getFilterAt(level, pos);
		}

		ItemStack filterItem() {
			BlockFilter f = filter(main);
			return f == null ? ItemStack.EMPTY : f.filter.getItem(0);
		}

		private int inWorld(Item item) {
			int n = 0;
			for (BlockPos p : new BlockPos[] {main, other, third}) {
				BlockFilter f = filter(p);
				if (f != null && f.filter.getItem(0).is(item))n += f.filter.getItem(0).getCount();
			}
			for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(main).inflate(16, 400, 16)))
				if (e.getItem().is(item))n += e.getItem().getCount();
			return n;
		}

		private int onPlayer(Item item) {
			int n = player.containerMenu.getCarried().is(item) ? player.containerMenu.getCarried().getCount() : 0;
			return n + player.getInventory().countItem(item);
		}

		private int inPlayerFile(Item item) {
			String id = BuiltInRegistries.ITEM.getKey(item).toString();
			int n = 0;
			try {
				CompoundTag file = NbtIo.readCompressed(level.getServer().getWorldPath(LevelResource.PLAYER_DATA_DIR)
						.resolve(player.getStringUUID() + ".dat"), NbtAccounter.unlimitedHeap());
				ListTag list = file.getListOrEmpty("Inventory");
				// Since 1.21.5 the offhand and armor are saved apart from the inventory list
				CompoundTag equipment = file.getCompoundOrEmpty("equipment");
				for (String slot : equipment.keySet())list.add(equipment.getCompoundOrEmpty(slot));
				for (int i = 0; i < list.size(); i++)
					if (list.getCompoundOrEmpty(i).getStringOr("id", "").equals(id))n += list.getCompoundOrEmpty(i).getIntOr("count", 0);
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
			return n;
		}

		void checkTotals(String when, boolean saved) {
			Item[] items = {Content.itemFilter.get(), Content.conditionFilter.get()};
			int[] expected = {itemFilters, conditionFilters};
			for (int i = 0; i < items.length; i++) {
				int world = inWorld(items[i]), pl = saved ? inPlayerFile(items[i]) : onPlayer(items[i]);
				check(world + pl == expected[i], items[i] + " " + when + ": " + expected[i] + " expected, " + world + " in the world, " + pl + " on the player");
			}
		}

		// ---- what the player does ----

		ItemStack newItemFilter() {
			itemFilters++;
			return GameTestUtil.itemFilter(Items.DIAMOND);
		}

		ItemStack newConditionFilter() {
			conditionFilters++;
			return GameTestUtil.conditionFilter();
		}

		/** A player who holds the Configurator in hotbar slot 0 and stands on the chest. */
		void join() {
			CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "save-test"), false);
			player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {
				/** Only the packets count here (a tick could close the menu). */
				@Override
				public void tick() {}
			};
			Connection connection = new Connection(PacketFlow.SERVERBOUND);
			new EmbeddedChannel(connection);
			// Inside a server task: since 1.21.8 placeNewPlayer waits for the entities around the spawn point, and that
			// wait only runs while the server has time left in the tick, which a late GameTest tick has not
			MinecraftServer server = level.getServer();
			runNow(server, new TickTask(server.getTickCount(),
					() -> server.getPlayerList().placeNewPlayer(connection, player, cookie)));
			player.setGameMode(GameType.SURVIVAL);
			player.getInventory().clearContent();
			player.getInventory().setSelectedSlot(0);
			player.getInventory().setItem(0, new ItemStack(Content.invConfig.get()));
			comeBack();
		}

		/** {@code doRunTask} is protected since 26.3. */
		private void runNow(MinecraftServer server, TickTask task) {
			try {
				Method run = ReentrantBlockableEventLoop.class.getDeclaredMethod("doRunTask", Runnable.class);
				run.setAccessible(true);
				run.invoke(server, task);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		}

		void comeBack() {
			player.snapTo(main.getX() + 0.5, main.getY() + 1, main.getZ() + 0.5, 0, 0);
		}

		void give(int hotbar, ItemStack stack) {
			player.getInventory().setItem(hotbar, stack);
		}

		/** Forgets the time of the last action, the Configurator ignores clicks within 3 ticks. */
		private void noDelay() {
			ItemStack s = player.getMainHandItem();
			ConfiguratorComponent c = s.get(Content.configuratorComponent.get());
			s.set(Content.configuratorComponent.get(), new ConfiguratorComponent(c.bound(), c.isBound(), c.selecting(), c.showInvBox(),
					c.massSelect(), c.boxStart(), c.selection(), 0L));
		}

		void rightClick(BlockPos pos) {
			noDelay();
			player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
		}

		void leftClick(BlockPos pos) {
			noDelay();
			player.gameMode.handleBlockBreakAction(pos, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.UP, level.getMaxY() + 1, 0);
		}

		void openMenu() {
			rightClick(clicked);
			assertTrue(h, player.containerMenu instanceof InventoryConfiguratorMenu, "the menu is not open: " + player.containerMenu);
		}

		void click(int slot, int button, ContainerInput type) {
			AbstractContainerMenu m = player.containerMenu;
			player.connection.handleContainerClick(new ServerboundContainerClickPacket(m.containerId, m.getStateId(), (short) slot, (byte) button, type,
					Int2ObjectMaps.emptyMap(), HashedStack.EMPTY));
		}

		void pickup(int slot) {
			click(slot, 0, ContainerInput.PICKUP);
		}

		void button(int mode, int arg) {
			player.connection.handleContainerButtonClick(new ServerboundContainerButtonClickPacket(player.containerMenu.containerId, mode | arg << 3));
		}

		void close() {
			player.connection.handleContainerClose(new ServerboundContainerClosePacket(player.containerMenu.containerId));
		}

		void end(End end) {
			if (end == End.CLOSE)close();
			if (end == End.STOP) {
				// The order of MinecraftServer.stopServer; the menu is still open
				level.getServer().getPlayerList().saveAll();
				level.getChunkSource().save(true);
				stopped = new CompoundTag[chunks.length];
				for (int i = 0; i < chunks.length; i++)
					stopped[i] = level.getChunkSource().chunkMap.read(chunks[i]).join().orElseThrow();
			}
			player.connection.onDisconnect(new DisconnectionDetails(Component.literal("test")));
		}

		// ---- chunks ----

		boolean unloaded() {
			for (ChunkPos c : chunks)
				if (!GameTestHelpers.chunkUnloaded(level, c) || level.areEntitiesLoaded(c.pack()))return false;
			return true;
		}

		/** Loads the chunks, always as new chunk objects read from their saved NBT. */
		void load() {
			for (int i = 0; i < chunks.length; i++) {
				LevelChunk c = level.getChunk(chunks[i].x(), chunks[i].z());
				assertTrue(h, c != last[i], "a chunk was never unloaded");
				last[i] = c;
			}
		}

		void assertSaved() {
			for (int i = 0; i < chunks.length; i++) {
				assertTrue(h, level.getChunk(chunks[i].x(), chunks[i].z()) == last[i], "a chunk was loaded again");
				assertTrue(h, !last[i].isUnsaved(), "chunk " + chunks[i] + " is still marked after everything was saved");
			}
		}

		/** What was saved after the server stopped never happened. */
		void restoreStopped() {
			if (stopped == null)return;
			for (int i = 0; i < chunks.length; i++)
				level.getChunkSource().chunkMap.write(chunks[i], Suppliers.ofInstance(stopped[i])).join();
		}

		/** Keeps the chunks loaded; false until their entities are loaded too. */
		boolean entitiesLoaded() {
			boolean loaded = true;
			for (ChunkPos c : chunks) {
				level.getChunk(c.x(), c.z());
				loaded &= level.areEntitiesLoaded(c.pack());
			}
			return loaded;
		}
	}

	private static List<Run> runs(GameTestHelper h, int index, Consumer<Run> setup) {
		List<Run> runs = List.of(new Run(h, index, true), new Run(h, index, false));
		runs.forEach(setup);
		return runs;
	}

	private static GameTestSequence unload(GameTestHelper h, GameTestSequence s, List<Run> runs) {
		return s.thenIdle(2)
				.thenWaitUntil(() -> runs.forEach(t -> assertTrue(h, t.unloaded(), "the chunks are still loaded")))
				.thenIdle(20);
	}

	/**
	 * Loads the chunks and saves everything, as the server does soon after: vanilla marks each chunk when it
	 * is loaded (its light), and only a save clears that.
	 */
	private static GameTestSequence loadAndSave(GameTestHelper h, GameTestSequence s, List<Run> runs) {
		return unload(h, s, runs).thenExecute(() -> runs.forEach(Run::load))
				.thenExecuteFor(20, () -> runs.forEach(Run::entitiesLoaded))
				.thenExecute(() -> {
					h.getLevel().getChunkSource().save(true);
					runs.forEach(Run::assertSaved);
				});
	}

	/** Reloads the chunks, counts the items and calls {@code check} for both runs. */
	private static void finish(GameTestHelper h, GameTestSequence s, List<Run> runs, Consumer<Run> check) {
		unload(h, s, runs).thenExecute(() -> runs.forEach(t -> {
			t.restoreStopped();
			t.load();
		})).thenWaitUntil(() -> runs.forEach(t -> assertTrue(h, t.entitiesLoaded(), "the entities are not loaded")))
		.thenExecute(() -> {
			List<String> problems = new ArrayList<>();
			for (Run t : runs) {
				t.attempt(() -> t.checkTotals("after the reload", true));
				t.attempt(() -> check.accept(t));
				problems.addAll(t.problems);
			}
			assertTrue(h, problems.isEmpty(), String.join("; ", problems));
		}).thenSucceed();
	}

	/**
	 * @param setup  makes the start state, which is saved and read again
	 * @param action what the player does, with checks of the marked chunks
	 * @param check  the state after the reload
	 */
	private static void run(GameTestHelper h, int index, End end, Consumer<Run> setup, Consumer<Run> action, Consumer<Run> check) {
		List<Run> runs = runs(h, index, setup);
		GameTestSequence s = loadAndSave(h, h.startSequence(), runs).thenExecute(() -> {
			for (Run t : runs) {
				t.assertSaved();
				t.join();
				t.attempt(() -> {
					action.accept(t);
					t.checkTotals("before the player left", false);
				});
				t.attempt(() -> t.end(end));
			}
		});
		finish(h, s, runs, check);
	}

	private static void makeFilter(Run t, BlockPos pos, ItemStack item) {
		BlockFilter.getOrCreateFilterAt(t.level, pos).filter.setItem(0, item);
	}

	private static void emptyFilter(Run t) {
		makeFilter(t, t.main, ItemStack.EMPTY);
	}

	private static void fullFilter(Run t) {
		makeFilter(t, t.main, t.newItemFilter());
	}

	/** Changes in the filter slot only concern the block that stores the filter. */
	private static void slot(GameTestHelper h, int index, End end, boolean full, Consumer<Run> clicks, Item after) {
		run(h, index, end, full ? ConfiguratorSaveChecks::fullFilter : ConfiguratorSaveChecks::emptyFilter, t -> {
			t.openMenu();
			t.expectMarked("", "after opening the menu");
			clicks.accept(t);
			t.expectMarked("main", "after the clicks");
		}, t -> t.check(t.filterItem().is(after), "filter item after the reload: " + t.filterItem()));
	}

	// ---- filter slot ----

	private static void putInClicks(Run t) {
		t.give(1, t.newItemFilter());
		t.pickup(HOTBAR + 1);
		t.pickup(FILTER);
	}

	private static void takeOutClicks(Run t) {
		t.pickup(FILTER);
		t.pickup(HOTBAR + 1);
	}

	public static void putIn(GameTestHelper h, int index) {
		slot(h, index, End.CLOSE, false, ConfiguratorSaveChecks::putInClicks, Content.itemFilter.get());
	}

	public static void putInThenStop(GameTestHelper h, int index) {
		slot(h, index, End.STOP, false, ConfiguratorSaveChecks::putInClicks, Content.itemFilter.get());
	}

	public static void putInWithKey(GameTestHelper h, int index) {
		slot(h, index, End.DISCONNECT, false, t -> {
			t.give(1, t.newItemFilter());
			t.click(FILTER, 1, ContainerInput.SWAP);
		}, Content.itemFilter.get());
	}

	public static void putInByDragging(GameTestHelper h, int index) {
		slot(h, index, End.DISCONNECT, false, t -> {
			t.give(1, t.newItemFilter());
			t.pickup(HOTBAR + 1);
			t.click(AbstractContainerMenu.SLOT_CLICKED_OUTSIDE, AbstractContainerMenu.getQuickcraftMask(0, 0), ContainerInput.QUICK_CRAFT);
			t.click(FILTER, AbstractContainerMenu.getQuickcraftMask(1, 0), ContainerInput.QUICK_CRAFT);
			t.click(AbstractContainerMenu.SLOT_CLICKED_OUTSIDE, AbstractContainerMenu.getQuickcraftMask(2, 0), ContainerInput.QUICK_CRAFT);
		}, Content.itemFilter.get());
	}

	public static void takeOut(GameTestHelper h, int index) {
		slot(h, index, End.CLOSE, true, ConfiguratorSaveChecks::takeOutClicks, Items.AIR);
	}

	/** The item is still on the cursor when the player leaves: it drops. */
	public static void takeOutThenDisconnect(GameTestHelper h, int index) {
		slot(h, index, End.DISCONNECT, true, t -> t.pickup(FILTER), Items.AIR);
	}

	public static void takeOutThenStop(GameTestHelper h, int index) {
		slot(h, index, End.STOP, true, ConfiguratorSaveChecks::takeOutClicks, Items.AIR);
	}

	/** Into the off hand. */
	public static void takeOutWithKey(GameTestHelper h, int index) {
		slot(h, index, End.DISCONNECT, true, t -> t.click(FILTER, 40, ContainerInput.SWAP), Items.AIR);
	}

	public static void dropWithQ(GameTestHelper h, int index) {
		slot(h, index, End.DISCONNECT, true, t -> t.click(FILTER, 0, ContainerInput.THROW), Items.AIR);
	}

	public static void swap(GameTestHelper h, int index) {
		slot(h, index, End.CLOSE, true, t -> {
			t.give(1, t.newConditionFilter());
			t.pickup(HOTBAR + 1);
			t.pickup(FILTER);
			t.pickup(HOTBAR + 2);
		}, Content.conditionFilter.get());
	}

	public static void swapWithKeyThenStop(GameTestHelper h, int index) {
		slot(h, index, End.STOP, true, t -> {
			t.give(1, t.newConditionFilter());
			t.click(FILTER, 1, ContainerInput.SWAP);
		}, Content.conditionFilter.get());
	}

	// ---- buttons ----

	private static void setting(GameTestHelper h, int index, End end, int mode, int arg, Consumer<Run> check) {
		run(h, index, end, ConfiguratorSaveChecks::fullFilter, t -> {
			t.openMenu();
			t.expectMarked("", "after opening the menu");
			t.button(mode, arg);
			t.expectMarked("main", "after the button");
		}, t -> {
			t.check(t.filterItem().is(Content.itemFilter.get()), "filter item after the reload: " + t.filterItem());
			check.accept(t);
		});
	}

	public static void priority(GameTestHelper h, int index) {
		setting(h, index, End.CLOSE, 0, Priority.HIGH.ordinal(), t -> t.check(t.filter(t.main).getPriority() == Priority.HIGH, "the priority was not saved"));
	}

	public static void priorityThenStop(GameTestHelper h, int index) {
		setting(h, index, End.STOP, 0, Priority.HIGH.ordinal(), t -> t.check(t.filter(t.main).getPriority() == Priority.HIGH, "the priority was not saved"));
	}

	public static void clearConnected(GameTestHelper h, int index) {
		setting(h, index, End.DISCONNECT, 2, 0, t -> t.check(t.filter(t.main).getConnectedBlocks().size() == 1, "still connected: " + t.filter(t.main).getConnectedBlocks()));
	}

	public static void side(GameTestHelper h, int index) {
		setting(h, index, End.DISCONNECT, 3, Direction.UP.get3DDataValue(), t -> t.check(t.filter(t.main).getSide() == Direction.UP, "the side was not saved"));
	}

	public static void skip(GameTestHelper h, int index) {
		setting(h, index, End.DISCONNECT, 4, 1, t -> t.check(t.filter(t.main).skip(), "'skip' was not saved"));
	}

	public static void keepLast(GameTestHelper h, int index) {
		setting(h, index, End.DISCONNECT, 5, 1, t -> t.check(t.filter(t.main).isKeepLast(), "'keep last' was not saved"));
	}

	private static void remove(GameTestHelper h, int index, Consumer<Run> setup) {
		run(h, index, End.DISCONNECT, setup, t -> {
			t.openMenu();
			t.expectMarked("", "after opening the menu");
			t.button(7, 0);
			t.expectMarked("main", "after removing the filter");
		}, t -> t.check(t.filter(t.main) == null, "the removed filter is back"));
	}

	public static void removeFilter(GameTestHelper h, int index) {
		remove(h, index, ConfiguratorSaveChecks::fullFilter);
	}

	public static void removeFilterWithoutItem(GameTestHelper h, int index) {
		remove(h, index, ConfiguratorSaveChecks::emptyFilter);
	}

	// ---- the filter item's own menu ----

	/** The Item Filter's menu writes its settings when it closes. */
	public static void itemFilterMenu(GameTestHelper h, int index) {
		run(h, index, End.DISCONNECT, ConfiguratorSaveChecks::fullFilter, t -> {
			t.give(1, new ItemStack(Items.EMERALD));
			t.openMenu();
			t.button(6, FILTER);
			assertTrue(h, t.player.containerMenu instanceof ItemFilterMenu, "not the Item Filter's menu");
			t.expectMarked("", "after opening both menus");
			t.click(ITEM_FILTER_HOTBAR + 1, 0, ContainerInput.QUICK_MOVE);
			t.close();
			t.expectMarked("main", "after closing the Item Filter's menu");
		}, t -> {
			SimpleItemFilterComponent c = t.filterItem().get(Content.simpleItemFilterComponent.get());
			t.check(c != null && c.stacks().stream().anyMatch(s -> s.is(Items.EMERALD)), "the Item Filter's new entry was not saved");
		});
	}

	/** The Condition Filter's menu writes each click. */
	public static void conditionFilterMenuThenStop(GameTestHelper h, int index) {
		run(h, index, End.STOP, t -> makeFilter(t, t.main, t.newConditionFilter()), t -> {
			t.openMenu();
			t.button(6, FILTER);
			assertTrue(h, t.player.containerMenu instanceof ConditionFilterMenu, "not the Condition Filter's menu");
			t.expectMarked("", "after opening both menus");
			t.button(1, 0);// The first condition, first state
			t.expectMarked("main", "after a click in the Condition Filter's menu");
		}, t -> {
			ConditionFilterComponent c = t.filterItem().get(Content.conditionFilterComponent.get());
			t.check(c != null && !c.isEmpty(), "the new condition was not saved");
		});
	}

	// ---- connected blocks ----

	/** Connects a block that has its own filter, which is removed and drops its item. */
	public static void connectBlock(GameTestHelper h, int index) {
		run(h, index, End.DISCONNECT, t -> {
			emptyFilter(t);
			makeFilter(t, t.third, t.newItemFilter());
		}, t -> {
			t.rightClick(t.main);
			t.button(1, 0);
			t.expectMarked("", "after starting the selection");
			t.rightClick(t.third);
			t.expectMarked("main third", "after connecting the block");
		}, t -> {
			t.check(t.filter(t.third) == null, "the removed filter is back");
			t.check(t.filter(t.main).getConnectedBlocks().contains(t.third), "the block is not connected");
		});
	}

	public static void disconnectBlock(GameTestHelper h, int index) {
		run(h, index, End.DISCONNECT, t -> {
			fullFilter(t);
			t.filter(t.main).addConnected(t.level, t.third);
		}, t -> {
			t.rightClick(t.main);
			t.button(1, 0);
			t.rightClick(t.third);
			t.expectMarked("main", "after disconnecting the block");
		}, t -> t.check(!t.filter(t.main).getConnectedBlocks().contains(t.third), "the block is still connected"));
	}

	/** Left clicks on two corners. */
	public static void connectBox(GameTestHelper h, int index) {
		run(h, index, End.DISCONNECT, t -> {
			emptyFilter(t);
			makeFilter(t, t.third, t.newItemFilter());
		}, t -> {
			t.rightClick(t.main);
			t.button(1, 0);
			t.leftClick(t.third);
			t.expectMarked("", "after the first corner");
			t.leftClick(t.main);
			t.expectMarked("main third", "after the second corner");
		}, t -> {
			t.check(t.filter(t.third) == null, "the removed filter is back");
			t.check(t.filter(t.main).getConnectedBlocks().contains(t.third), "the block is not connected");
		});
	}

	/** Opening the menu removes filters that connected blocks still have. */
	public static void openRemovesConnectedFilter(GameTestHelper h, int index) {
		run(h, index, End.DISCONNECT, t -> {
			emptyFilter(t);
			t.filter(t.main).addConnected(t.level, t.third);
			makeFilter(t, t.third, t.newItemFilter());
		}, t -> {
			t.openMenu();
			t.expectMarked("third", "after opening the menu");
		}, t -> t.check(t.filter(t.third) == null, "the removed filter is back"));
	}

	/**
	 * A selection that starts at the half without the filter makes a new filter there, the old one is removed
	 * and drops its item. At the half with the filter, it only connects the block.
	 */
	public static void selectFromClickedHalf(GameTestHelper h, int index) {
		run(h, index, End.DISCONNECT, ConfiguratorSaveChecks::fullFilter, t -> {
			t.openMenu();
			t.button(1, 0);
			t.rightClick(t.third);
			t.expectMarked(t.clicked.equals(t.main) ? "main" : "main other", "after connecting the block");
		}, t -> {
			BlockFilter f = t.filter(t.clicked);
			t.check(f != null && f.getConnectedBlocks().contains(t.third), "the filter with the connected block was not saved");
			if (!t.clicked.equals(t.main))t.check(t.filter(t.main) == null, "the removed filter is back");
		});
	}

	// ---- a new filter, no change, the main block ----

	/** The first click makes the filter, in the half that was clicked. */
	public static void newFilterThenStop(GameTestHelper h, int index) {
		run(h, index, End.STOP, t -> {}, t -> {
			t.openMenu();
			t.expectMarked(t.clicked.equals(t.main) ? "main" : "other", "after the filter was made");
		}, t -> t.check(t.filter(t.clicked) != null && t.filter(t.clicked).getConnectedBlocks().size() == 2, "the new filter was not saved"));
	}

	/** Opens the menu and the Item Filter's menu, clicks without a change and closes them. */
	public static void noChange(GameTestHelper h, int index) {
		run(h, index, End.CLOSE, ConfiguratorSaveChecks::fullFilter, t -> {
			t.openMenu();
			t.click(FILTER, 0, ContainerInput.QUICK_MOVE);
			t.click(FILTER, 0, ContainerInput.PICKUP_ALL);
			t.pickup(HOTBAR + 5);
			BlockFilter f = t.filter(t.main);
			t.button(0, f.getPriority().ordinal());
			t.button(3, f.getSide().get3DDataValue());
			t.button(4, 0);
			t.button(5, 0);
			t.expectMarked("", "after clicks without a change");
			t.close();
			t.expectMarked("", "after closing the menu");
			t.openMenu();
			t.button(6, FILTER);
			t.close();
			t.expectMarked("", "after closing the Item Filter's menu");
		}, t -> t.check(t.filterItem().is(Content.itemFilter.get()), "filter item after the reload: " + t.filterItem()));
	}

	/** Clicks on the empty filter slot with nothing on the cursor. */
	public static void noChangeEmptySlot(GameTestHelper h, int index) {
		run(h, index, End.CLOSE, ConfiguratorSaveChecks::emptyFilter, t -> {
			t.openMenu();
			t.pickup(FILTER);
			t.click(FILTER, 5, ContainerInput.SWAP);
			t.click(FILTER, 0, ContainerInput.THROW);
			t.expectMarked("", "after clicks without a change");
			t.close();
			t.expectMarked("", "after closing the menu");
		}, t -> t.check(t.filterItem().isEmpty(), "filter item after the reload: " + t.filterItem()));
	}

	/** The block with the filter is broken while the menu is open: the item drops once, later clicks do nothing. */
	public static void mainBroken(GameTestHelper h, int index) {
		run(h, index, End.DISCONNECT, ConfiguratorSaveChecks::fullFilter, t -> {
			t.openMenu();
			t.player.getInventory().setSelectedSlot(5);
			assertTrue(h, t.player.gameMode.destroyBlock(t.main), "the chest was not broken");
			t.pickup(FILTER);
			t.button(7, 0);
			t.check(t.player.containerMenu.getCarried().isEmpty(), "an item was taken out of the removed filter");
		}, t -> t.check(t.filter(t.main) == null, "the removed filter is back"));
	}

	/** The block with the filter is replaced before the player puts an item in. */
	public static void mainReplaced(GameTestHelper h, int index) {
		run(h, index, End.DISCONNECT, ConfiguratorSaveChecks::emptyFilter, t -> {
			t.give(1, t.newItemFilter());
			t.openMenu();
			t.pickup(HOTBAR + 1);
			t.level.setBlockAndUpdate(t.main, Blocks.BARREL.defaultBlockState());
			t.pickup(FILTER);
			t.check(t.player.containerMenu.getCarried().is(Content.itemFilter.get()), "the item was put into the removed filter");
		}, t -> t.check(t.filter(t.main) == null, "the removed filter is back"));
	}

	/** The chunks are unloaded and loaded again while the menu is open: the old filter takes and gives nothing. */
	public static void mainUnloaded(GameTestHelper h, int index) {
		List<Run> runs = runs(h, index, ConfiguratorSaveChecks::fullFilter);
		GameTestSequence s = loadAndSave(h, h.startSequence(), runs).thenExecute(() -> {
			for (Run t : runs) {
				t.join();
				t.give(1, t.newConditionFilter());
				t.openMenu();
				t.player.snapTo(0.5, 100, 0.5);
			}
		});
		s = unload(h, s, runs).thenExecute(() -> {
			for (Run t : runs) {
				t.comeBack();
				t.attempt(() -> {
					assertTrue(h, t.player.containerMenu instanceof InventoryConfiguratorMenu, "the menu is not open");
					t.click(FILTER, 1, ContainerInput.SWAP);
					t.button(7, 0);
					t.button(0, Priority.HIGH.ordinal());
					t.load();
					t.check(t.player.getInventory().getItem(1).is(Content.conditionFilter.get()), "the old filter was changed");
					t.checkTotals("before the player left", false);
				});
				t.attempt(() -> t.end(End.DISCONNECT));
			}
		});
		finish(h, s, runs, t -> t.check(t.filterItem().is(Content.itemFilter.get()) && t.filter(t.main).getPriority() != Priority.HIGH,
				"filter after the reload: " + t.filterItem()));
	}

	private ConfiguratorSaveChecks() {}
}
