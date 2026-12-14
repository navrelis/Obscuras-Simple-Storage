package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.Config;
import com.obscura.storage.Content;
import com.obscura.storage.block.AbstractStorageTerminalBlock;
import com.obscura.storage.block.AbstractStorageTerminalBlock.TerminalPos;
import com.obscura.storage.block.InventoryCableConnectorBlock;
import com.obscura.storage.block.LevelEmitterBlock;
import com.obscura.storage.block.entity.InventoryCableConnectorBlockEntity;
import com.obscura.storage.block.entity.LevelEmitterBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.inventory.RemoteConnections;
import com.obscura.storage.inventory.StoredItemStack;

/**
 * Inventory Link without a beacon: cable connectors on one channel link at beacon level 0, within
 * {@code invLinkBeaconRange} blocks (see {@link InventoryCableConnectorBlockEntity#canLink}). Two
 * networks in the test area share their items; a third network on the same channel, placed
 * {@link #FAR} blocks away in a force-loaded chunk, is out of range and must stay separate.
 */
public class InventoryLinkGameTests implements FabricGameTest {
	/** Further than the default link range (4096) but a chunk away from nothing else. */
	private static final int FAR = 5000;

	// Network A: chest, connector with a terminal on top, link connector facing up (nothing in front of it)
	private static final BlockPos A_CHEST = new BlockPos(1, 2, 1);
	private static final BlockPos A_CONNECTOR = new BlockPos(2, 2, 1);
	private static final BlockPos A_TERMINAL = new BlockPos(2, 3, 1);
	private static final BlockPos A_LINK = new BlockPos(3, 2, 1);
	// Network B, four blocks south
	private static final BlockPos B_CHEST = new BlockPos(1, 2, 5);
	private static final BlockPos B_CONNECTOR = new BlockPos(2, 2, 5);
	private static final BlockPos B_TERMINAL = new BlockPos(2, 3, 5);
	private static final BlockPos B_LINK = new BlockPos(3, 2, 5);

	private static BlockState linkState() {
		return Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.UP);
	}

	private static BlockState terminalState() {
		return Content.terminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.TERMINAL_POS, TerminalPos.DOWN);
	}

	/** Network in the test area, its link connector on {@code channel}. */
	private static void buildLocal(GameTestHelper h, BlockPos chest, BlockPos connector, BlockPos terminal, BlockPos link, UUID channel, ItemStack content) {
		chest(h, chest, content);
		h.setBlock(connector, Content.connector.get());
		h.setBlock(terminal, terminalState());
		place(h, link, linkState());
		InventoryCableConnectorBlockEntity be = be(h, link);
		be.setChannel(channel);
	}

	/** The same network, built with absolute positions (outside the test area). Chest west, terminal on top, link east. */
	private static void buildFar(ServerLevel level, BlockPos connector, UUID channel, ItemStack content) {
		for (BlockPos p : BlockPos.betweenClosed(connector.offset(-2, -1, -2), connector.offset(2, 2, 2))) {
			level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
		BlockPos chest = connector.west();
		level.setBlock(chest, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
		Container c = (BaseContainerBlockEntity) level.getBlockEntity(chest);
		c.setItem(0, content.copy());
		c.setChanged();
		level.setBlock(connector, Content.connector.get().defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(connector.above(), terminalState(), Block.UPDATE_ALL);
		BlockPos link = connector.east();
		level.setBlock(link, linkState(), Block.UPDATE_ALL);
		level.setBlock(link, Block.updateFromNeighbourShapes(level.getBlockState(link), level, link), Block.UPDATE_ALL);
		((InventoryCableConnectorBlockEntity) level.getBlockEntity(link)).setChannel(channel);
	}

	private static void clearFar(ServerLevel level, BlockPos connector) {
		// Chest contents first, so nothing drops
		if (level.getBlockEntity(connector.west()) instanceof Container c)c.clearContent();
		for (BlockPos p : BlockPos.betweenClosed(connector.offset(-2, -1, -2), connector.offset(2, 2, 2))) {
			level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200)
	public void beaconlessLinkSharesWithinRange(GameTestHelper h) {
		GameTestUtil.assertTrue(h, Config.get().invLinkBeaconLvl == 0, "test expects the default invLinkBeaconLvl 0 (links without a beacon)");
		GameTestUtil.assertTrue(h, Config.get().invLinkBeaconRange < FAR, "test expects the default link range to be below " + FAR);
		ServerLevel level = h.getLevel();
		FakePlayer owner = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "link-test"));
		CompoundTag chTag = new CompoundTag();
		chTag.putString(RemoteConnections.DISPLAY_NAME, "gametest link");
		chTag.putBoolean(RemoteConnections.PUBLIC_TAG, true);
		UUID channel = RemoteConnections.get(level).makeChannel(chTag, owner);
		GameTestUtil.assertTrue(h, channel != null, "could not create a channel");

		buildLocal(h, A_CHEST, A_CONNECTOR, A_TERMINAL, A_LINK, channel, new ItemStack(Items.DIAMOND, 5));
		buildLocal(h, B_CHEST, B_CONNECTOR, B_TERMINAL, B_LINK, channel, new ItemStack(Items.EMERALD, 7));

		// Network C, same channel, out of range
		BlockPos farConnector = h.absolutePos(A_CONNECTOR).offset(FAR, 0, 0);
		int cx = farConnector.getX() >> 4, cz = farConnector.getZ() >> 4;
		level.getChunk(cx, cz); // loads (generates) it right now
		level.setChunkForced(cx, cz, true);
		buildFar(level, farConnector, channel, new ItemStack(Items.GOLD_INGOT, 9));

		StorageTerminalBlockEntity a = terminal(h, A_TERMINAL);
		StorageTerminalBlockEntity b = terminal(h, B_TERMINAL);
		StorageTerminalBlockEntity c = (StorageTerminalBlockEntity) level.getBlockEntity(farConnector.above());
		h.startSequence()
		.thenWaitUntil(() -> {
			eq(terminalCount(c, Items.GOLD_INGOT), 9L, "far network sees its own chest (it is loaded and ticking)");
			eq(terminalCount(a, Items.DIAMOND), 5L, "A sees its own chest");
			eq(terminalCount(a, Items.EMERALD), 7L, "A sees B's chest over the link");
			eq(terminalCount(b, Items.DIAMOND), 5L, "B sees A's chest over the link");
			eq(terminalCount(b, Items.EMERALD), 7L, "B sees its own chest");
		})
		// Give the far end every chance to show up (rescans every 20 ticks at the latest)
		.thenIdle(60)
		.thenExecute(() -> {
			eq(terminalCount(a, Items.GOLD_INGOT), 0L, "A must not see the out-of-range network");
			eq(terminalCount(b, Items.GOLD_INGOT), 0L, "B must not see the out-of-range network");
			eq(terminalCount(c, Items.DIAMOND), 0L, "the out-of-range network must not see A");
			eq(terminalCount(c, Items.EMERALD), 0L, "the out-of-range network must not see B");

			// Items move over the link: A pulls B's emeralds and puts them back
			StoredItemStack pulled = a.pullStack(new StoredItemStack(new ItemStack(Items.EMERALD)), 3);
			GameTestUtil.assertTrue(h, pulled != null && pulled.getQuantity() == 3, "A pulls 3 emeralds from B, got " + (pulled == null ? 0 : pulled.getQuantity()));
			eq(count(h, B_CHEST, Items.EMERALD), 4, "emeralds left in B's chest");
			GameTestUtil.assertTrue(h, a.pushStack(pulled) == null, "A pushes the emeralds back");
			eq(count(h, B_CHEST, Items.EMERALD) + count(h, A_CHEST, Items.EMERALD), 7, "emeralds after pushing back");
			// Pulling gold through A must fail: the far network is not linked
			GameTestUtil.assertTrue(h, a.pullStack(new StoredItemStack(new ItemStack(Items.GOLD_INGOT)), 9) == null, "A must not pull from the out-of-range network");
		})
		.thenExecute(() -> {
			clearFar(level, farConnector);
			level.setChunkForced(cx, cz, false);
			RemoteConnections.get(level).removeChannel(channel, owner.getUUID());
		})
		.thenSucceed();
	}

	/** Diamonds a storage shows, as a terminal facing it would read them. */
	private static long diamonds(Storage<ItemVariant> st) {
		long n = 0;
		if (st == null)return 0;
		for (StorageView<ItemVariant> v : st) {
			if (!v.isResourceBlank() && v.getResource().isOf(Items.DIAMOND))n += v.getAmount();
		}
		return n;
	}

	/**
	 * A Level Emitter (redstone output, not analog) in network B, which reaches network A (10 diamonds) only over
	 * the channel link. Checks "more than 5", "more than 15", "less than 15" and "less than 5". With
	 * {@code expectLinked} false every step expects 0: the emitter sees no diamonds.
	 */
	private static void emitterLinkCase(GameTestHelper h, BlockPos emitter, Direction emitterFacing, boolean expectLinked, Runnable buildB, Runnable extraChecks) {
		GameTestUtil.assertTrue(h, Config.get().invLinkBeaconLvl == 0, "test expects the default invLinkBeaconLvl 0 (links without a beacon)");
		ServerLevel level = h.getLevel();
		FakePlayer owner = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "emitter-link-test"));
		CompoundTag chTag = new CompoundTag();
		chTag.putString(RemoteConnections.DISPLAY_NAME, "gametest emitter link");
		chTag.putBoolean(RemoteConnections.PUBLIC_TAG, true);
		UUID channel = RemoteConnections.get(level).makeChannel(chTag, owner);
		GameTestUtil.assertTrue(h, channel != null, "could not create a channel");

		buildLocal(h, A_CHEST, A_CONNECTOR, A_TERMINAL, A_LINK, channel, new ItemStack(Items.DIAMOND, 10));
		buildB.run();
		((InventoryCableConnectorBlockEntity) be(h, B_LINK)).setChannel(channel);
		h.setBlock(emitter, facing(Content.levelEmitter.get(), emitterFacing));
		LevelEmitterBlockEntity em = be(h, emitter);
		em.setFilter(new ItemStack(Items.DIAMOND));
		em.setAnalog(false);
		int on = expectLinked ? 15 : 0;
		// threshold, less than (1) or more than (0), expected power
		int[][] steps = {{5, 0, on}, {15, 0, 0}, {15, 1, on}, {5, 1, 0}};
		var seq = h.startSequence();
		for (int[] step : steps) {
			int count = step[0];
			boolean lessThan = step[1] == 1;
			int expected = step[2];
			seq.thenExecute(() -> {
				em.setCount(count);
				em.setLessThan(lessThan);
			})
			// Rescans every 20 ticks, reads every 10: a wrong value can't slip through before the emitter caught up
			.thenIdle(45)
			.thenWaitUntil(() -> eq(h.getBlockState(emitter).getValue(LevelEmitterBlock.POWER), expected,
					"emitter " + (lessThan ? "less than " : "more than ") + count + " diamonds"));
		}
		seq.thenExecute(extraChecks)
		.thenExecute(() -> RemoteConnections.get(level).removeChannel(channel, owner.getUUID()))
		.thenSucceed();
	}

	/** (a) B has its own Inventory Connector; the emitter sits on a cable of B. B's terminal is the reference. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800)
	public void levelEmitterOnCableReadsLinkedNetwork(GameTestHelper h) {
		BlockPos cable = new BlockPos(2, 2, 6);
		emitterLinkCase(h, new BlockPos(2, 2, 7), Direction.SOUTH, true, () -> {
			h.setBlock(B_CONNECTOR, Content.connector.get());
			h.setBlock(B_TERMINAL, terminalState());
			place(h, B_LINK, linkState());
			place(h, cable, Content.invCable.get());
		}, () -> eq(terminalCount(terminal(h, B_TERMINAL), Items.DIAMOND), 10L, "B's terminal sees A's diamonds"));
	}

	/** (b) B has its own Inventory Connector; the emitter sits directly on B's Inventory Cable Connector. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800)
	public void levelEmitterOnLinkConnectorReadsLinkedNetwork(GameTestHelper h) {
		emitterLinkCase(h, new BlockPos(4, 2, 5), Direction.EAST, true, () -> {
			h.setBlock(B_CONNECTOR, Content.connector.get());
			h.setBlock(B_TERMINAL, terminalState());
			place(h, B_LINK, linkState());
		}, () -> eq(terminalCount(terminal(h, B_TERMINAL), Items.DIAMOND), 10L, "B's terminal sees A's diamonds"));
	}

	/**
	 * (c) B has NO Inventory Connector: only the Inventory Cable Connector on the channel, a cable and the emitter.
	 * Like on 1.21.1 the link connector itself serves what its channel reaches: the emitter and a terminal facing
	 * B's cable connector both see A's diamonds.
	 */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800)
	public void levelEmitterWithoutConnectorReadsLinkedNetwork(GameTestHelper h) {
		BlockPos cable = new BlockPos(3, 2, 6);
		emitterLinkCase(h, new BlockPos(3, 2, 7), Direction.SOUTH, true, () -> {
			place(h, B_LINK, linkState());
			place(h, cable, Content.invCable.get());
			refreshShape(h, B_LINK);
		}, () -> {
			InventoryCableConnectorBlockEntity link = be(h, B_LINK);
			eq(diamonds(link), 10L, "what a terminal facing B's cable connector reads");
			eq(terminalCount(terminal(h, A_TERMINAL), Items.DIAMOND), 10L, "A still sees its own diamonds, once");
		});
	}

	/** (d) The same emitter, mounted directly on B's connector-less link connector. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800)
	public void levelEmitterOnLinkConnectorWithoutConnectorReadsLinkedNetwork(GameTestHelper h) {
		emitterLinkCase(h, new BlockPos(4, 2, 5), Direction.EAST, true, () -> place(h, B_LINK, linkState()),
				() -> eq(diamonds((InventoryCableConnectorBlockEntity) be(h, B_LINK)), 10L, "what a terminal facing B's cable connector reads"));
	}

	/** A public channel owned by a fake player, for the connector-less cases. */
	private static UUID channel(GameTestHelper h, FakePlayer owner) {
		GameTestUtil.assertTrue(h, Config.get().invLinkBeaconLvl == 0, "test expects the default invLinkBeaconLvl 0 (links without a beacon)");
		CompoundTag chTag = new CompoundTag();
		chTag.putString(RemoteConnections.DISPLAY_NAME, "gametest connector-less link");
		chTag.putBoolean(RemoteConnections.PUBLIC_TAG, true);
		UUID channel = RemoteConnections.get(h.getLevel()).makeChannel(chTag, owner);
		GameTestUtil.assertTrue(h, channel != null, "could not create a channel");
		return channel;
	}

	/** A connector-less base: only a link connector on {@code channel} with a terminal on top, facing it. */
	private static void buildBare(GameTestHelper h, BlockPos link, UUID channel) {
		place(h, link, linkState());
		h.setBlock(link.above(), terminalState());
		((InventoryCableConnectorBlockEntity) be(h, link)).setChannel(channel);
	}

	/** A terminal facing B's connector-less link connector pulls from and pushes into A's chest. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800)
	public void terminalOnLinkWithoutConnectorMovesItems(GameTestHelper h) {
		FakePlayer owner = FakePlayer.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "noconn-move-test"));
		UUID channel = channel(h, owner);
		buildLocal(h, A_CHEST, A_CONNECTOR, A_TERMINAL, A_LINK, channel, new ItemStack(Items.DIAMOND, 10));
		buildBare(h, B_LINK, channel);
		StorageTerminalBlockEntity b = terminal(h, B_LINK.above());
		h.startSequence()
		.thenWaitUntil(() -> eq(terminalCount(b, Items.DIAMOND), 10L, "B's terminal sees A's diamonds"))
		.thenExecute(() -> {
			StoredItemStack pulled = b.pullStack(new StoredItemStack(new ItemStack(Items.DIAMOND)), 4);
			GameTestUtil.assertTrue(h, pulled != null && pulled.getQuantity() == 4, "B pulls 4 diamonds from A, got " + (pulled == null ? 0 : pulled.getQuantity()));
			eq(count(h, A_CHEST, Items.DIAMOND), 6, "diamonds left in A's chest");
			GameTestUtil.assertTrue(h, b.pushStack(pulled) == null, "B pushes the diamonds back");
			GameTestUtil.assertTrue(h, b.pushStack(new StoredItemStack(new ItemStack(Items.EMERALD, 3))) == null, "B inserts emeralds");
			eq(count(h, A_CHEST, Items.DIAMOND), 10, "diamonds in A's chest after pushing back");
			eq(count(h, A_CHEST, Items.EMERALD), 3, "emeralds B inserted land in A's chest");
		})
		.thenExecute(() -> RemoteConnections.get(h.getLevel()).removeChannel(channel, owner.getUUID()))
		.thenSucceed();
	}

	/** Two connector-less bases on A's channel each see A's diamonds once, and A still sees them once. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800)
	public void twoBasesWithoutConnectorDoNotDoubleCount(GameTestHelper h) {
		FakePlayer owner = FakePlayer.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "noconn-two-test"));
		UUID channel = channel(h, owner);
		BlockPos cLink = new BlockPos(3, 2, 8);
		buildLocal(h, A_CHEST, A_CONNECTOR, A_TERMINAL, A_LINK, channel, new ItemStack(Items.DIAMOND, 10));
		buildBare(h, B_LINK, channel);
		buildBare(h, cLink, channel);
		StorageTerminalBlockEntity b = terminal(h, B_LINK.above());
		StorageTerminalBlockEntity c = terminal(h, cLink.above());
		h.startSequence()
		.thenWaitUntil(() -> {
			eq(terminalCount(b, Items.DIAMOND), 10L, "B sees A's diamonds");
			eq(terminalCount(c, Items.DIAMOND), 10L, "C sees A's diamonds");
		})
		.thenIdle(45)
		// A terminal reads its network only while someone asks for its items: ask, then give it a few ticks
		.thenExecute(() -> terminal(h, A_TERMINAL).getSnapshot())
		.thenIdle(5)
		.thenExecute(() -> {
			eq(terminalCount(b, Items.DIAMOND), 10L, "B counts A's diamonds once");
			eq(terminalCount(c, Items.DIAMOND), 10L, "C counts A's diamonds once");
			eq(terminalCount(terminal(h, A_TERMINAL), Items.DIAMOND), 10L, "A counts its diamonds once");
			RemoteConnections.get(h.getLevel()).removeChannel(channel, owner.getUUID());
		})
		.thenSucceed();
	}

	/** Breaking A's link connector cuts B off: B's terminal goes back to 0. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800)
	public void breakingLinkEmptiesBaseWithoutConnector(GameTestHelper h) {
		FakePlayer owner = FakePlayer.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "noconn-break-test"));
		UUID channel = channel(h, owner);
		buildLocal(h, A_CHEST, A_CONNECTOR, A_TERMINAL, A_LINK, channel, new ItemStack(Items.DIAMOND, 10));
		buildBare(h, B_LINK, channel);
		StorageTerminalBlockEntity b = terminal(h, B_LINK.above());
		h.startSequence()
		.thenWaitUntil(() -> eq(terminalCount(b, Items.DIAMOND), 10L, "B sees A's diamonds"))
		.thenExecute(() -> h.setBlock(A_LINK, Blocks.AIR))
		.thenWaitUntil(() -> eq(terminalCount(b, Items.DIAMOND), 0L, "B sees nothing once A's link connector is gone"))
		// A's terminal was never read before: the first read only asks for a refresh, so wait for it
		.thenWaitUntil(() -> eq(terminalCount(terminal(h, A_TERMINAL), Items.DIAMOND), 10L, "A still sees its own diamonds"))
		.thenExecute(() -> {
			eq(diamonds((InventoryCableConnectorBlockEntity) be(h, B_LINK)), 0L, "what B's cable connector serves");
			RemoteConnections.get(h.getLevel()).removeChannel(channel, owner.getUUID());
		})
		.thenSucceed();
	}
}
