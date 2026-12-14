package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.mojang.authlib.GameProfile;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;

import com.obscura.storage.Config;
import com.obscura.storage.Content;
import com.obscura.storage.block.InventoryCableConnectorBlock;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.components.WorldPos;
import com.obscura.storage.doctor.DoctorScan;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.item.BoundTerminal;
import com.obscura.storage.menu.StorageTerminalMenu;
import com.obscura.storage.network.LocateResultPacket;
import com.obscura.storage.util.HighlightNetwork;
import com.obscura.storage.util.ItemLocator;

/**
 * Highlight Connected Inventories: every inventory of a network (empty ones too, a double chest once, chests behind
 * cable connectors, never the Ejector, Disposal and Exporter), the key's server side (reach, cable and terminal resolve
 * to the same network, the wireless terminal in hand) and the reply packet's size limits.
 * Loader independent except for the fake player (see the bottom).
 */
public final class HighlightNetworkChecks {
	private HighlightNetworkChecks() {}

	// Connector with the terminal on top, a chest north of it and a double chest south of it. Cables run east to a
	// cable connector facing a chest, a second cable connector on the middle cable faces an empty chest.
	// Ejector, Exporter and Disposal hang on the cables: leaves of the network that hold no inventory.
	static final BlockPos CONNECTOR = new BlockPos(1, 2, 3);

	static final BlockPos TERMINAL = new BlockPos(1, 3, 3);

	static final BlockPos LOCAL_CHEST = new BlockPos(1, 2, 2);

	static final BlockPos DOUBLE_LEFT = new BlockPos(1, 2, 4);

	static final BlockPos DOUBLE_RIGHT = new BlockPos(2, 2, 4);

	static final BlockPos MID_CABLE = new BlockPos(3, 2, 3);

	static final BlockPos CABLE_CONNECTOR = new BlockPos(5, 2, 3);

	static final BlockPos REMOTE_CHEST = new BlockPos(6, 2, 3);

	static final BlockPos SIDE_CABLE_CONNECTOR = new BlockPos(3, 2, 2);

	static final BlockPos EMPTY_CHEST = new BlockPos(3, 2, 1);

	static final BlockPos EJECTOR = new BlockPos(2, 2, 2);

	static final BlockPos EXPORTER = new BlockPos(4, 2, 2);

	static final BlockPos DISPOSAL = new BlockPos(4, 2, 4);

	// A terminal of its own for the wireless range checks, on the top layer of the template. The GameTest framework builds
	// a working beacon (3x3 iron base) below the corner of every test as its status light, and a terminal looks for
	// beacons within 8 blocks: TERMINAL finds that beacon on its next look (every 40 ticks), and from then on the Advanced
	// Wireless Terminal has no range limit there. All status beacons stand on one level, 10 blocks below this terminal.
	static final BlockPos RANGE_TERMINAL = new BlockPos(6, 8, 6);

	static void buildNetwork(GameTestHelper h) {
		chest(h, LOCAL_CHEST, new ItemStack(Items.GOLD_INGOT, 7));
		doubleChest(h, DOUBLE_LEFT);
		fill(h, DOUBLE_LEFT, new ItemStack(Items.IRON_INGOT, 20));
		fill(h, DOUBLE_RIGHT, new ItemStack(Items.IRON_INGOT, 30));
		chest(h, REMOTE_CHEST, new ItemStack(Items.DIAMOND, 11));
		chest(h, EMPTY_CHEST);
		h.setBlock(CONNECTOR, Content.connector.get());
		terminalAbove(h, TERMINAL);
		h.setBlock(CABLE_CONNECTOR, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.EAST));
		h.setBlock(SIDE_CABLE_CONNECTOR, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.NORTH));
		for (int x = 2; x <= 4; x++)place(h, new BlockPos(x, 2, 3), Content.invCable.get());
		refreshShape(h, CABLE_CONNECTOR);
		refreshShape(h, SIDE_CABLE_CONNECTOR);
		// Source behind, front into the air: none of them has anything to do (the Ejector is unpowered, the Disposal paused)
		h.setBlock(EJECTOR, facing(Content.ejector.get(), Direction.NORTH));
		h.setBlock(EXPORTER, facing(Content.exporter.get(), Direction.NORTH));
		h.setBlock(DISPOSAL, facing(Content.disposal.get(), Direction.SOUTH));
	}

	/** The block positions of a search result. */
	static Set<BlockPos> positions(ItemLocator.SearchResult res) {
		Set<BlockPos> out = new HashSet<>();
		for (ItemLocator.Location l : res.located())out.add(l.pos());
		return out;
	}

	/** The network is built and the connector counts the 4 inventories (a double chest is one). */
	static void assertNetworkReady(GameTestHelper h, StorageTerminalBlockEntity te) {
		assertValueEqual(h, positions(ItemLocator.searchAll(te, h.getLevel())).size(), 4, "inventories found so far");
		assertValueEqual(h, terminalCount(te, Items.DIAMOND), 11L, "remote chest visible through the cables");
		assertTrue(h, DoctorScan.find(h.getLevel(), h.absolutePos(EJECTOR)) != null, "the Ejector is not on the network yet");
	}

	/** One of the two halves of the double chest, whichever the network remembered. */
	static void expectNetwork(GameTestHelper h, Set<BlockPos> got, String what) {
		boolean left = got.contains(h.absolutePos(DOUBLE_LEFT)), right = got.contains(h.absolutePos(DOUBLE_RIGHT));
		assertTrue(h, left ^ right, what + ": the double chest must be listed exactly once: " + got);
		Set<BlockPos> rest = new HashSet<>(got);
		rest.remove(h.absolutePos(left ? DOUBLE_LEFT : DOUBLE_RIGHT));
		assertValueEqual(h, rest, Set.of(h.absolutePos(LOCAL_CHEST), h.absolutePos(REMOTE_CHEST), h.absolutePos(EMPTY_CHEST)), what + " (without the double chest)");
	}

	/** A survival player with an empty inventory, standing at x/y/z. */
	static ServerPlayer player(GameTestHelper h, double x, double y, double z) {
		ServerPlayer p = fakePlayer(h);
		p.snapTo(x, y, z, 0, 0);
		p.getInventory().clearContent();
		return p;
	}

	/** A player whose eyes are {@code dist} blocks east of the middle of {@code rel}'s block. */
	static ServerPlayer playerAt(GameTestHelper h, BlockPos rel, double dist) {
		BlockPos abs = h.absolutePos(rel);
		return player(h, abs.getX() + 0.5 + dist, abs.getY() + 0.5 - 1.62, abs.getZ() + 0.5);
	}

	public static void locateAllFindsEveryInventory(GameTestHelper h) {
		buildNetwork(h);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		h.startSequence()
		.thenWaitUntil(() -> assertNetworkReady(h, te))
		.thenExecute(() -> {
			ServerLevel level = h.getLevel();
			ItemLocator.SearchResult all = ItemLocator.searchAll(te, level);
			assertValueEqual(h, all.unknown(), 0, "inventories without a position");
			assertValueEqual(h, all.located().size(), 4, "located inventories (4 chests, double chest once, empty chest included)");
			expectNetwork(h, positions(all), "terminal");
			for (ItemLocator.Location l : all.located())assertValueEqual(h, l.dimension(), level.dimension(), "dimension of " + l.pos());
			// The Ejector, Exporter and Disposal are on the network but are not inventories
			for (BlockPos rel : List.of(EJECTOR, EXPORTER, DISPOSAL))
				assertFalse(h, positions(all).contains(h.absolutePos(rel)), rel + " must not be listed");

			// Same set from the connector the terminal sits on
			InventoryConnectorBlockEntity connector = blockEntity(h, CONNECTOR);
			expectNetwork(h, positions(ItemLocator.searchAll(connector)), "connector");

			// What the client is sent: all four, nearest to the terminal first, none cut off
			ItemLocator.Selection sel = ItemLocator.select(all.located(), level.dimension(), h.absolutePos(TERMINAL), ItemLocator.MAX_ALL_POSITIONS);
			assertValueEqual(h, sel.positions().size(), 4, "positions sent");
			assertValueEqual(h, sel.inDimension(), 4, "in dimension");
			assertValueEqual(h, sel.otherDimensions(), 0, "other dimensions");
			double prev = -1;
			for (BlockPos p : sel.positions()) {
				double d = p.distSqr(h.absolutePos(TERMINAL));
				assertTrue(h, d >= prev, "positions must be nearest first: " + sel.positions());
				prev = d;
			}

			// The item locate is unchanged: only inventories that hold the item
			assertValueEqual(h, locate(h, Items.GOLD_INGOT), Set.of(h.absolutePos(LOCAL_CHEST)), "gold locations");
			assertValueEqual(h, locate(h, Items.DIAMOND), Set.of(h.absolutePos(REMOTE_CHEST)), "diamond locations");
			Set<BlockPos> iron = locate(h, Items.IRON_INGOT);
			assertValueEqual(h, iron.size(), 1, "iron locations (double chest once): " + iron);
			assertValueEqual(h, locate(h, Items.EMERALD).size(), 0, "emerald locations");
		})
		.thenSucceed();
	}

	/** Where the item locate finds {@code item} on the network of {@link #CONNECTOR}. */
	static Set<BlockPos> locate(GameTestHelper h, Item item) {
		InventoryConnectorBlockEntity connector = blockEntity(h, CONNECTOR);
		StoredItemStack key = new StoredItemStack(new ItemStack(item), 1);
		return positions(ItemLocator.collect(connector.getMergedHandler(), key, h.getLevel(), ItemLocator::locateBlock));
	}

	/** A block that holds only fluid (a water cauldron, no inventory) on the network is highlighted too, like in the Fluids tab. */
	public static void locateAllIncludesFluidOnlyStorage(GameTestHelper h) {
		BlockPos conn = new BlockPos(2, 2, 2), tank = conn.east(2);
		h.setBlock(conn, Content.connector.get());
		terminalAbove(h, conn.above());
		h.setBlock(conn.east(), Content.fluidConnector.get());
		h.setBlock(tank, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
		chest(h, conn.north(), new ItemStack(Items.GOLD_INGOT, 7));
		StorageTerminalBlockEntity te = terminal(h, conn.above());
		InventoryConnectorBlockEntity connector = blockEntity(h, conn);
		h.startSequence()
		.thenWaitUntil(() -> {
			var n = te.fluids.network(h.getLevel(), te.getBlockPos());
			assertTrue(h, n != null && n.tankCount() == 1, "the terminal sees the cauldron");
			assertTrue(h, positions(ItemLocator.searchAll(te, h.getLevel())).contains(h.absolutePos(conn.north())), "the chest is found");
		})
		.thenExecute(() -> {
			Set<BlockPos> fromTerminal = positions(ItemLocator.searchAll(te, h.getLevel()));
			assertTrue(h, fromTerminal.contains(h.absolutePos(tank)), "cauldron highlighted from the terminal: " + fromTerminal);
			assertTrue(h, fromTerminal.contains(h.absolutePos(conn.north())), "chest still highlighted: " + fromTerminal);
			assertTrue(h, fromTerminal.size() == 2, "chest and cauldron once each: " + fromTerminal);
			Set<BlockPos> fromConnector = positions(ItemLocator.searchAll(connector));
			assertTrue(h, fromConnector.equals(fromTerminal), "same set from the connector: " + fromConnector);
		})
		.thenSucceed();
	}

	public static void locateAllWithoutInventories(GameTestHelper h) {
		// A terminal with nothing behind it, and a connector network that has no inventory
		BlockPos aloneTerminal = new BlockPos(6, 3, 6);
		terminalAbove(h, aloneTerminal);
		BlockPos emptyConnector = new BlockPos(2, 2, 2);
		BlockPos emptyTerminal = new BlockPos(2, 3, 2);
		h.setBlock(emptyConnector, Content.connector.get());
		terminalAbove(h, emptyTerminal);
		StorageTerminalBlockEntity alone = terminal(h, aloneTerminal);
		StorageTerminalBlockEntity onEmpty = terminal(h, emptyTerminal);
		h.startSequence()
		.thenWaitUntil(() -> assertTrue(h, DoctorScan.find(h.getLevel(), h.absolutePos(emptyConnector)) != null, "the connector has not ticked yet"))
		.thenIdle(10)
		.thenExecute(() -> {
			ItemLocator.SearchResult r = ItemLocator.searchAll(alone, h.getLevel());
			assertValueEqual(h, r.located().size() + r.unknown(), 0, "terminal without storage");
			r = ItemLocator.searchAll(onEmpty, h.getLevel());
			assertValueEqual(h, r.located().size() + r.unknown(), 0, "terminal on a network without inventories");
			InventoryConnectorBlockEntity c = blockEntity(h, emptyConnector);
			r = ItemLocator.searchAll(c);
			assertValueEqual(h, r.located().size() + r.unknown(), 0, "connector without inventories");
			ItemLocator.Selection sel = ItemLocator.select(r.located(), h.getLevel().dimension(), h.absolutePos(emptyTerminal), ItemLocator.MAX_ALL_POSITIONS);
			assertValueEqual(h, sel.positions().size() + sel.inDimension() + sel.otherDimensions(), 0, "selection of nothing");
		})
		.thenSucceed();
	}

	public static void highlightRequestResolvesNetwork(GameTestHelper h) {
		buildNetwork(h);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		h.startSequence()
		.thenWaitUntil(() -> assertNetworkReady(h, te))
		.thenExecute(() -> {
			ServerLevel level = h.getLevel();
			ServerPlayer p = playerAt(h, TERMINAL, 3);

			// A terminal is its own source, a cable, connector, cable connectors and the filter blocks lead to the connector
			BlockEntity viaTerminal = HighlightNetwork.resolve(p, h.absolutePos(TERMINAL));
			assertTrue(h, viaTerminal == te, "the terminal must resolve to itself, got " + viaTerminal);
			Set<BlockPos> expected = positions(ItemLocator.searchAll(te, level));
			expectNetwork(h, expected, "terminal network");
			for (BlockPos rel : List.of(MID_CABLE, CONNECTOR, CABLE_CONNECTOR, SIDE_CABLE_CONNECTOR, EJECTOR, EXPORTER, DISPOSAL)) {
				BlockEntity src = HighlightNetwork.resolve(p, h.absolutePos(rel));
				assertTrue(h, src instanceof InventoryConnectorBlockEntity, rel + " must resolve to the connector, got " + src);
				assertTrue(h, src.getBlockPos().equals(h.absolutePos(CONNECTOR)), rel + " resolved to " + src.getBlockPos());
				assertValueEqual(h, positions(ItemLocator.searchAll((InventoryConnectorBlockEntity) src)), expected, "network via " + rel);
			}

			// Inventories and empty air are not network blocks
			assertTrue(h, HighlightNetwork.resolve(p, h.absolutePos(LOCAL_CHEST)) == null, "a chest must not resolve");
			assertTrue(h, HighlightNetwork.resolve(p, h.absolutePos(new BlockPos(6, 5, 6))) == null, "air must not resolve");
		})
		.thenSucceed();
	}

	public static void highlightRequestChecksReach(GameTestHelper h) {
		buildNetwork(h);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		h.startSequence()
		.thenWaitUntil(() -> assertNetworkReady(h, te))
		.thenExecute(() -> {
			BlockPos terminalAbs = h.absolutePos(TERMINAL), cableAbs = h.absolutePos(MID_CABLE);
			// Eyes 7 blocks from the block's middle: within the 8 blocks
			ServerPlayer near = playerAt(h, TERMINAL, 7);
			assertTrue(h, HighlightNetwork.resolve(near, terminalAbs) == te, "7 blocks away: the terminal must resolve");
			// 9.5 blocks: too far, for a terminal and for a cable alike
			ServerPlayer far = playerAt(h, TERMINAL, 9.5);
			assertTrue(h, HighlightNetwork.resolve(far, terminalAbs) == null, "9.5 blocks away: the terminal must not resolve");
			assertTrue(h, HighlightNetwork.resolve(far, h.absolutePos(CONNECTOR)) == null, "9.5 blocks away: the connector must not resolve");
			ServerPlayer farCable = playerAt(h, MID_CABLE, 9.5);
			assertTrue(h, HighlightNetwork.resolve(farCable, cableAbs) == null, "9.5 blocks away: a cable must not resolve");
			assertTrue(h, HighlightNetwork.resolve(playerAt(h, MID_CABLE, 3), cableAbs) instanceof InventoryConnectorBlockEntity, "3 blocks away: the cable must resolve");
			// Far above the network: nothing, even though the position is a real terminal
			ServerPlayer high = player(h, terminalAbs.getX() + 0.5, terminalAbs.getY() + 40, terminalAbs.getZ() + 0.5);
			assertTrue(h, HighlightNetwork.resolve(high, terminalAbs) == null, "40 blocks above: the terminal must not resolve");
		})
		.thenSucceed();
	}

	public static void highlightRequestUsesWirelessTerminal(GameTestHelper h) {
		buildNetwork(h);
		terminalAbove(h, RANGE_TERMINAL);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		StorageTerminalBlockEntity rangeTe = terminal(h, RANGE_TERMINAL);
		h.startSequence()
		.thenWaitUntil(() -> assertNetworkReady(h, te))
		// A terminal looks for beacons once in 40 ticks. After a full round the range checks see what it found,
		// not the "no beacon" a terminal starts with, however the test's start falls into that round.
		.thenIdle(40)
		.thenExecute(() -> {
			BlockPos terminalAbs = h.absolutePos(TERMINAL);
			ServerPlayer p = playerAt(h, TERMINAL, 3);
			assertTrue(h, HighlightNetwork.resolve(p, null) == null, "no wireless terminal in hand: nothing");

			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Content.wirelessTerminal.get()));
			assertTrue(h, HighlightNetwork.resolve(p, null) == null, "an unbound wireless terminal: nothing");

			p.setItemInHand(InteractionHand.MAIN_HAND, bound(h, Content.wirelessTerminal.get(), terminalAbs));
			assertTrue(h, HighlightNetwork.resolve(p, null) == te, "a bound wireless terminal in range leads to its terminal");

			// The off hand counts too
			p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			p.setItemInHand(InteractionHand.OFF_HAND, bound(h, Content.advWirelessTerminal.get(), terminalAbs));
			assertTrue(h, HighlightNetwork.resolve(p, null) == te, "a bound advanced wireless terminal in the off hand leads to its terminal");

			// Out of the item's range: the same rules as opening it. Asked of the terminal no beacon reaches (see
			// RANGE_TERMINAL), a beacon near the terminal lifts the limit and "out of range" would not apply.
			BlockPos rangeAbs = h.absolutePos(RANGE_TERMINAL);
			assertNoBeaconInReach(h, rangeAbs);
			// Control: in range it resolves, so the "nothing" below is the range and not a terminal nobody can reach
			ServerPlayer nearRange = playerAt(h, RANGE_TERMINAL, 3);
			nearRange.setItemInHand(InteractionHand.MAIN_HAND, bound(h, Content.advWirelessTerminal.get(), rangeAbs));
			assertTrue(h, HighlightNetwork.resolve(nearRange, null) == rangeTe, "in range: the advanced wireless terminal leads to the terminal of the range checks");

			ServerPlayer far = player(h, rangeAbs.getX() + 0.5, rangeAbs.getY() + Config.get().advWirelessRange + 20, rangeAbs.getZ() + 0.5);
			far.setItemInHand(InteractionHand.MAIN_HAND, bound(h, Content.advWirelessTerminal.get(), rangeAbs));
			assertValueEqual(h, BoundTerminal.resolve(far, far.getMainHandItem()).status(), BoundTerminal.Status.OUT_OF_RANGE, "advanced wireless terminal 20 blocks beyond its range, no beacon");
			assertTrue(h, HighlightNetwork.resolve(far, null) == null, "out of range: nothing");
			ServerPlayer farBasic = player(h, rangeAbs.getX() + 0.5, rangeAbs.getY() + Config.get().wirelessRange + 20, rangeAbs.getZ() + 0.5);
			farBasic.setItemInHand(InteractionHand.MAIN_HAND, bound(h, Content.wirelessTerminal.get(), rangeAbs));
			assertValueEqual(h, BoundTerminal.resolve(farBasic, farBasic.getMainHandItem()).status(), BoundTerminal.Status.OUT_OF_RANGE, "basic wireless terminal 20 blocks beyond its range");
			assertTrue(h, HighlightNetwork.resolve(farBasic, null) == null, "basic wireless terminal out of range: nothing");
		})
		.thenSucceed();
	}

	/**
	 * Test setup of the range checks: no beacon block in the box a terminal searches for beacons (8 blocks to every
	 * side). Fails with the beacon's position instead of leaving the range checks to the timing of the terminal's search.
	 */
	static void assertNoBeaconInReach(GameTestHelper h, BlockPos terminalAbs) {
		for (BlockPos pos : BlockPos.betweenClosed(terminalAbs.offset(-8, -8, -8), terminalAbs.offset(8, 8, 8))) {
			if (h.getLevel().getBlockState(pos).is(Blocks.BEACON))failTest(h, "test setup: the beacon at " + pos.toShortString() + " reaches the terminal at " + terminalAbs.toShortString() + " and lifts its wireless range limit");
		}
	}

	static ItemStack bound(GameTestHelper h, Item item, BlockPos terminalAbs) {
		ItemStack term = new ItemStack(item);
		term.set(Content.boundPosComponent.get(), new WorldPos(h.getLevel().dimension(), terminalAbs));
		return term;
	}

	public static void highlightRequestGuards(GameTestHelper h) {
		buildNetwork(h);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		h.startSequence()
		.thenWaitUntil(() -> assertNetworkReady(h, te))
		.thenExecute(() -> {
			BlockPos terminalAbs = h.absolutePos(TERMINAL);

			// A request is answered and starts the shared cooldown
			ServerPlayer p = playerAt(h, TERMINAL, 3);
			HighlightNetwork.request(p, terminalAbs);
			assertTrue(h, !ItemLocator.tryStartRequest(p), "a request must start the cooldown it shares with the item locate");

			// The config switch turns the key off without costing the player its cooldown
			ServerPlayer off = playerAt(h, TERMINAL, 3);
			boolean was = Config.get().itemLocatorEnabled;
			Config.get().itemLocatorEnabled = false;
			try {
				HighlightNetwork.request(off, terminalAbs);
			} finally {
				Config.get().itemLocatorEnabled = was;
			}
			assertTrue(h, ItemLocator.tryStartRequest(off), "with the switch off the request must be ignored before the cooldown");

			// A dead player is ignored
			ServerPlayer dead = playerAt(h, TERMINAL, 3);
			dead.setHealth(0);
			HighlightNetwork.request(dead, terminalAbs);
			assertTrue(h, ItemLocator.tryStartRequest(dead), "a dead player must be ignored before the cooldown");
		})
		.thenSucceed();
	}

	public static void terminalMessageHighlightsNetwork(GameTestHelper h) {
		buildNetwork(h);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		h.startSequence()
		.thenWaitUntil(() -> assertNetworkReady(h, te))
		.thenExecute(() -> {
			ServerPlayer p = playerAt(h, TERMINAL, 3);
			StorageTerminalMenu menu = new StorageTerminalMenu(0, p.getInventory(), te);
			p.containerMenu = menu;
			CompoundTag msg = new CompoundTag();
			msg.putBoolean("locate_all", true);
			menu.receive(msg);
			assertTrue(h, !ItemLocator.tryStartRequest(p), "the highlight message must be answered (it starts the cooldown)");

			// A menu the player does not have open is ignored
			ServerPlayer other = playerAt(h, TERMINAL, 3);
			StorageTerminalMenu stray = new StorageTerminalMenu(0, other.getInventory(), te);
			stray.receive(msg);
			assertTrue(h, ItemLocator.tryStartRequest(other), "a menu that is not the player's open menu must be ignored");
			menu.removed(p);
		})
		.thenSucceed();
	}

	public static void locateResultPacketLimits(GameTestHelper h) {
		BlockPos base = h.absolutePos(new BlockPos(2, 2, 2));
		// "All connected inventories" is an empty item and may carry 256 positions
		LocateResultPacket all = new LocateResultPacket(ItemStack.EMPTY, positionsList(base, ItemLocator.MAX_ALL_POSITIONS), 300, 4, 2);
		LocateResultPacket back = roundTrip(h, all);
		assertTrue(h, back.isAll(), "an empty item must stay empty");
		assertValueEqual(h, back.positions(), all.positions(), "256 positions");
		assertValueEqual(h, back.inDimension(), 300, "in dimension");
		assertValueEqual(h, back.otherDimensions(), 4, "other dimensions");
		assertValueEqual(h, back.unknown(), 2, "unknown");
		expectEncodeRejected(h, new LocateResultPacket(ItemStack.EMPTY, positionsList(base, ItemLocator.MAX_ALL_POSITIONS + 1), 257, 0, 0), "257 positions for all");
		expectDecodeRejected(h, ItemStack.EMPTY, ItemLocator.MAX_ALL_POSITIONS + 1, "257 positions for all");

		// An item locate keeps its 64
		LocateResultPacket item = new LocateResultPacket(new ItemStack(Items.IRON_INGOT), positionsList(base, ItemLocator.MAX_POSITIONS), 64, 0, 0);
		LocateResultPacket itemBack = roundTrip(h, item);
		assertTrue(h, !itemBack.isAll() && itemBack.item().is(Items.IRON_INGOT), "the item must survive: " + itemBack.item());
		assertValueEqual(h, itemBack.positions().size(), 64, "64 positions for an item");
		expectEncodeRejected(h, new LocateResultPacket(new ItemStack(Items.IRON_INGOT), positionsList(base, ItemLocator.MAX_POSITIONS + 1), 65, 0, 0), "65 positions for an item");
		expectDecodeRejected(h, new ItemStack(Items.IRON_INGOT), ItemLocator.MAX_POSITIONS + 1, "65 positions for an item");
		h.succeed();
	}

	static List<BlockPos> positionsList(BlockPos base, int count) {
		List<BlockPos> out = new ArrayList<>();
		for (int i = 0; i < count; i++)out.add(base.offset(i, 0, 0));
		return out;
	}

	/** A buffer without a connection (NeoForge deprecates the decorator without a connection type). */
	@SuppressWarnings("deprecation")
	static RegistryFriendlyByteBuf buffer(GameTestHelper h) {
		return RegistryFriendlyByteBuf.decorator(h.getLevel().registryAccess()).apply(Unpooled.buffer());
	}

	static LocateResultPacket roundTrip(GameTestHelper h, LocateResultPacket p) {
		RegistryFriendlyByteBuf buf = buffer(h);
		LocateResultPacket.STREAM_CODEC.encode(buf, p);
		return LocateResultPacket.STREAM_CODEC.decode(buf);
	}

	static void expectEncodeRejected(GameTestHelper h, LocateResultPacket p, String what) {
		try {
			LocateResultPacket.STREAM_CODEC.encode(buffer(h), p);
		} catch (EncoderException e) {
			return;
		}
		failTest(h, what + " must be rejected when encoding");
	}

	/** A reply as a misbehaving server could send it: the count and the positions are written by hand. */
	static void expectDecodeRejected(GameTestHelper h, ItemStack item, int count, String what) {
		RegistryFriendlyByteBuf buf = buffer(h);
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, item);
		ByteBufCodecs.VAR_INT.encode(buf, count);
		for (BlockPos p : positionsList(BlockPos.ZERO, count))buf.writeBlockPos(p);
		for (int i = 0; i < 3; i++)ByteBufCodecs.VAR_INT.encode(buf, 0);
		try {
			LocateResultPacket.STREAM_CODEC.decode(buf);
		} catch (DecoderException e) {
			return;
		}
		failTest(h, what + " must be rejected when decoding");
	}

	// ---- loader specific ----

	static ServerPlayer fakePlayer(GameTestHelper h) {
		return GameTestUtil.fakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "highlight-test"));
	}
}
