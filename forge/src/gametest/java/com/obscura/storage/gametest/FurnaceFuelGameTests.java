package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.Arrays;

import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

import com.obscura.storage.Config;
import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.InventoryCableConnectorBlock;
import com.obscura.storage.block.InventoryProxyBlock;
import com.obscura.storage.block.entity.EjectorBlockEntity;
import com.obscura.storage.block.entity.ExporterBlockEntity;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;

/**
 * Owner report (Fabric 1.21.1 pack, checked on 1.20.1 too): a blast furnace fuelled by an Exporter shows its coal going down
 * and up all the time. An Exporter at {@link #BLOCK} facing east feeds the furnace at {@link #FRONT}
 * from the west (a side face: the fuel slot). The fuel slot starts full (64 coal) with ore to smelt.
 * The fuel count is read at the end of every tick for 200 ticks: in that time a lit blast furnace
 * burns at most one coal (800 ticks per coal), so it may go down once (and be topped up once); any
 * other change is the flicker.
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class FurnaceFuelGameTests {
	private static final BlockPos BLOCK = new BlockPos(3, 3, 3);
	private static final BlockPos BACK = new BlockPos(2, 3, 3);
	private static final BlockPos FRONT = new BlockPos(4, 3, 3);
	private static final BlockPos CONNECTOR = new BlockPos(1, 3, 3);
	private static final BlockPos NET_A = new BlockPos(1, 3, 2);
	private static final BlockPos NET_B = new BlockPos(1, 3, 4);
	private static final int WATCH_TICKS = 200;
	private static final int FUEL = 1;

	private static ExporterBlockEntity exporter(GameTestHelper h, BlockPos at) {
		h.setBlock(at, facing(Content.exporter.get(), Direction.EAST));
		ExporterBlockEntity x = be(h, at);
		x.setFilterStack(0, new ItemStack(Items.COAL));
		return x;
	}

	private static Container furnace(GameTestHelper h, BlockPos at, Block furnace) {
		h.setBlock(at, furnace);
		Container f = container(h, at);
		f.setItem(0, new ItemStack(Items.RAW_IRON, 64));
		f.setItem(FUEL, new ItemStack(Items.COAL, 64));
		f.setChanged();
		return f;
	}

	/** Source: a cable at the back leading to a connector with a coal chest north and an empty chest south. */
	private static void networkSource(GameTestHelper h, int coal) {
		chest(h, NET_A, coal > 0 ? new ItemStack(Items.COAL, coal) : ItemStack.EMPTY);
		chest(h, NET_B);
		h.setBlock(CONNECTOR, Content.connector.get());
		place(h, BACK, Content.invCable.get());
	}

	/** The connector scanned: at least {@code min} inventories (the furnaces count only while they are network storage). */
	private static Runnable networkFormed(GameTestHelper h, int min) {
		return () -> {
			int n = ((InventoryConnectorBlockEntity) h.getBlockEntity(CONNECTOR)).getInventoryCount();
			GameTestUtil.assertTrue(h, n >= min, "inventories on the network: " + n + ", expected at least " + min);
		};
	}

	/**
	 * Watches the fuel slots of the furnaces at {@code at} for {@link #WATCH_TICKS} ticks, logs every
	 * change, and fails when one went down more often than burning explains.
	 */
	private static void watch(GameTestHelper h, String name, Runnable setupCheck, Runnable endCheck, BlockPos... at) {
		int k = at.length;
		int[] last = new int[k], down = new int[k], up = new int[k], tick = {0};
		Arrays.fill(last, 64);
		StringBuilder log = new StringBuilder();
		h.onEachTick(() -> {
			for (int i = 0; i < k; i++) {
				ItemStack fuel = container(h, at[i]).getItem(FUEL);
				int n = fuel.is(Items.COAL) ? fuel.getCount() : 0;
				if (n == last[i])continue;
				if (n < last[i])down[i]++;
				else up[i]++;
				String line = "t=" + tick[0] + " furnace " + i + " fuel " + last[i] + "->" + n + " lit=" + h.getBlockState(at[i]).getValue(BlockStateProperties.LIT);
				if (log.length() < 2000)log.append(line).append('\n');
				if (down[i] + up[i] <= 12)StorageMod.LOGGER.info("[FUR {}] {}", name, line);
				last[i] = n;
			}
			tick[0]++;
		});
		h.startSequence()
		.thenWaitUntil(setupCheck)
		.thenIdle(WATCH_TICKS)
		.thenExecute(() -> {
			for (int i = 0; i < k; i++) {
				StorageMod.LOGGER.info("[FUR {}] furnace {} fuel went down {}x, up {}x in {} ticks", name, i, down[i], up[i], tick[0]);
				GameTestUtil.assertTrue(h, down[i] <= 1, "fuel flicker: furnace " + i + " fuel slot went down " + down[i] + "x and up " + up[i] + "x in " + tick[0] + " ticks (burning explains at most 1):\n" + log);
				GameTestUtil.assertTrue(h, h.getBlockState(at[i]).getValue(BlockStateProperties.LIT), "furnace " + i + " must be burning");
			}
			endCheck.run();
		})
		.thenSucceed();
	}

	// ---- (c) plain chest source, full fuel slot ----

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 400)
	public void blastFurnaceFullFuelFromChest(GameTestHelper h) {
		chest(h, BACK, new ItemStack(Items.COAL, 64), new ItemStack(Items.COAL, 64));
		exporter(h, BLOCK);
		furnace(h, FRONT, Blocks.BLAST_FURNACE);
		watch(h, "chest", () -> {}, () -> {}, FRONT);
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 400)
	public void furnaceFullFuelFromChest(GameTestHelper h) {
		chest(h, BACK, new ItemStack(Items.COAL, 64), new ItemStack(Items.COAL, 64));
		exporter(h, BLOCK);
		furnace(h, FRONT, Blocks.FURNACE);
		watch(h, "furnace-chest", () -> {}, () -> {}, FRONT);
	}

	// ---- network source, furnace not on the network ----

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 400)
	public void blastFurnaceFullFuelFromNetwork(GameTestHelper h) {
		networkSource(h, 64);
		exporter(h, BLOCK);
		furnace(h, FRONT, Blocks.BLAST_FURNACE);
		watch(h, "network", networkFormed(h, 2), () -> {}, FRONT);
	}

	// ---- (a) the furnace is also a member of the source network, reached by the connector's scan ----

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 400)
	public void blastFurnaceOnSourceNetworkByScan(GameTestHelper h) {
		networkSource(h, 64);
		// A chain of chests from the coal chest to the furnace's north side (a side face: the fuel slot)
		chest(h, new BlockPos(2, 3, 2));
		chest(h, new BlockPos(3, 3, 2));
		chest(h, new BlockPos(4, 3, 2));
		exporter(h, BLOCK);
		furnace(h, FRONT, Blocks.BLAST_FURNACE);
		watch(h, "scan", networkFormed(h, 5), () -> {}, FRONT);
	}

	// ---- (b) the furnace's side is on the source network through a cable connector ----

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 400)
	public void blastFurnaceOnSourceNetworkByCableConnector(GameTestHelper h) {
		networkSource(h, 64);
		exporter(h, BLOCK);
		furnace(h, FRONT, Blocks.BLAST_FURNACE);
		// Cable connector north of the furnace facing it (fuel slot), cabled to the Exporter's back cable
		BlockPos cc = FRONT.north();
		h.setBlock(cc, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.SOUTH));
		place(h, BACK.north(), Content.invCable.get());
		place(h, BLOCK.north(), Content.invCable.get());
		refreshShape(h, cc);
		refreshShape(h, BACK);
		refreshShape(h, BACK.north());
		watch(h, "cable", networkFormed(h, 2), () -> {}, FRONT);
	}

	// ---- two furnaces, each fed by its own Exporter from one source network: the owner's flicker ----

	private static final BlockPos BLOCK_2 = new BlockPos(3, 3, 5), FRONT_2 = new BlockPos(4, 3, 5);

	/**
	 * A second Exporter at {@link #BLOCK_2} (its back cable joined to the first one's) feeds a second
	 * blast furnace at {@link #FRONT_2}; {@code link} then builds what may put the furnaces on the network.
	 * Neither furnace has spare coal on the network, so the fuel can only go down (burning) unless coal
	 * moves between the furnaces.
	 *
	 * <p>The owner's flicker: while a furnace is network storage (its side face is the fuel slot, which
	 * vanilla lets be extracted from), an Exporter that excluded only its own target took coal out of
	 * the OTHER furnace, so the two pass coal back and forth for ever. Logged on Fabric before NS as
	 * {@code t=9 furnace 0 fuel 63->62} / {@code furnace 1 fuel 63->64}, both Exporters never idle.
	 */
	private static void twoFurnaces(GameTestHelper h, String name, int minInventories, Runnable link) {
		networkSource(h, 0);
		exporter(h, BLOCK);
		exporter(h, BLOCK_2);
		furnace(h, FRONT, Blocks.BLAST_FURNACE);
		furnace(h, FRONT_2, Blocks.BLAST_FURNACE);
		place(h, BACK.south(), Content.invCable.get());
		place(h, BACK.south(2), Content.invCable.get());
		link.run();
		refreshShape(h, BACK);
		refreshShape(h, BACK.south());
		watch(h, name, networkFormed(h, minInventories), () -> {}, FRONT, FRONT_2);
	}

	/** Connector scan: chests from the network chest to furnace 0's north side, and one between the furnaces. */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 400)
	public void twoBlastFurnacesNextToNetworkChests(GameTestHelper h) {
		// Fixed by NS (#simple_storage_remastered:not_storage): the scan no longer makes the furnaces storage
		twoFurnaces(h, "two-scan", 5, () -> {
			chest(h, new BlockPos(2, 3, 2));
			chest(h, new BlockPos(3, 3, 2));
			chest(h, new BlockPos(4, 3, 2));
			chest(h, new BlockPos(4, 3, 4));
		});
	}

	/**
	 * Each furnace's side faced by an Inventory Cable Connector cabled to the source network.
	 * A cable connector facing a not_storage block still connects it (on purpose, for terminals), but
	 * filter blocks never take from it ({@code TargetExclusion.forFilterBlock}).
	 */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 400)
	public void twoBlastFurnacesByCableConnectors(GameTestHelper h) {
		twoFurnaces(h, "two-cable", 2, () -> {
			BlockPos cc0 = FRONT.north(), cc1 = FRONT_2.south();
			h.setBlock(cc0, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.SOUTH));
			h.setBlock(cc1, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.NORTH));
			for (BlockPos p : new BlockPos[] {BACK.north(), BLOCK.north(), BACK.south(3), BLOCK_2.south()})place(h, p, Content.invCable.get());
			refreshShape(h, cc0);
			refreshShape(h, cc1);
			refreshShape(h, BACK.north());
			refreshShape(h, BACK.south(2));
		});
	}

	/**
	 * Each furnace's north side faced by an Inventory Proxy that a Cable Connector on the source network faces.
	 * The furnace behind a proxy is still a network member (on purpose, for terminals), but filter blocks
	 * never take from it ({@code TargetExclusion.forFilterBlock}).
	 *
	 * <p>Unlike 1.21.1, the 1.20.1 connector scan skips Inventory Proxies, so they join through Cable
	 * Connectors here instead of being reached by the scan through chests.
	 */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 400)
	public void twoBlastFurnacesByInventoryProxies(GameTestHelper h) {
		twoFurnaces(h, "two-proxy", 4, () -> {
			BlockPos p0 = FRONT.north(), p1 = FRONT_2.north(), cc0 = p0.north(), cc1 = p1.west();
			h.setBlock(p0, Content.invProxy.get().defaultBlockState().setValue(InventoryProxyBlock.FACING, Direction.SOUTH));
			h.setBlock(p1, Content.invProxy.get().defaultBlockState().setValue(InventoryProxyBlock.FACING, Direction.SOUTH));
			h.setBlock(cc0, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.SOUTH));
			h.setBlock(cc1, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.EAST));
			// Cables from the Exporter's back cable to cc0; cc1 sits next to the cable at BACK.south()
			for (BlockPos p : new BlockPos[] {BACK.north(), BACK.north(2), BLOCK.north(2)})place(h, p, Content.invCable.get());
			refreshShape(h, cc0);
			refreshShape(h, cc1);
			refreshShape(h, BACK.north());
			refreshShape(h, BACK.north(2));
			refreshShape(h, BLOCK.north(2));
		});
	}

	// ---- a furnace an Inventory Proxy puts on the network: terminals see it, filter blocks leave it ----

	private static final BlockPos PROXY = new BlockPos(2, 3, 1), PROXIED = new BlockPos(2, 3, 0);

	/**
	 * Network source with 5 coal in {@link #NET_B}, a cable at {@link #BACK} and a Cable Connector at
	 * (2,3,2) facing an Inventory Proxy that faces a furnace holding 64 coal as fuel (nothing to smelt,
	 * so the fuel stays).
	 *
	 * <p>Unlike 1.21.1 (a chest at (2,3,2) the connector scan passes through), the 1.20.1 connector scan
	 * skips Inventory Proxies, so the proxy joins through the Cable Connector.
	 */
	private static void proxiedFurnace(GameTestHelper h) {
		chest(h, NET_A);
		chest(h, NET_B, new ItemStack(Items.COAL, 5));
		h.setBlock(CONNECTOR, Content.connector.get());
		h.setBlock(PROXIED, Blocks.FURNACE);
		Container f = container(h, PROXIED);
		f.setItem(FUEL, new ItemStack(Items.COAL, 64));
		f.setChanged();
		h.setBlock(PROXY, Content.invProxy.get().defaultBlockState().setValue(InventoryProxyBlock.FACING, Direction.NORTH));
		BlockPos cc = PROXY.south();
		place(h, BACK, Content.invCable.get());
		h.setBlock(cc, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.NORTH));
		refreshShape(h, cc);
		refreshShape(h, BACK);
	}

	private static int coalAt(GameTestHelper h, BlockPos at) {
		ItemStack fuel = container(h, at).getItem(FUEL);
		return fuel.is(Items.COAL) ? fuel.getCount() : 0;
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 400)
	public void ejectorLeavesProxiedFurnaceFuel(GameTestHelper h) {
		proxiedFurnace(h);
		h.setBlock(BLOCK, facing(Content.ejector.get(), Direction.EAST));
		EjectorBlockEntity e = be(h, BLOCK);
		e.setFilterStack(0, new ItemStack(Items.COAL));
		place(h, BACK, Content.invCable.get());
		// A glass cell in front keeps the dropped coal where it can be counted
		for (BlockPos p : new BlockPos[] {FRONT.east(), FRONT.north(), FRONT.south(), FRONT.above(), FRONT.below()})h.setBlock(p, Blocks.GLASS);
		h.setBlock(BLOCK.above(), Blocks.REDSTONE_BLOCK);
		AABB around = new AABB(h.absolutePos(FRONT)).inflate(1.5);
		int cd = Math.max(1, Config.get().filterBlockCooldown);
		h.onEachTick(() -> eq(coalAt(h, PROXIED), 64, "the Ejector took coal out of the proxied furnace"));
		h.startSequence()
		.thenWaitUntil(networkFormed(h, 3))
		.thenWaitUntil(() -> eq(count(h, NET_B, Items.COAL), 0, "coal left in the network chest"))
		.thenIdle(6 * cd)
		.thenExecute(() -> {
			int dropped = 0;
			for (ItemEntity it : h.getLevel().getEntitiesOfClass(ItemEntity.class, around)) {
				if (it.getItem().is(Items.COAL))dropped += it.getItem().getCount();
			}
			eq(dropped, 5, "coal dropped: only the network chest's");
			eq(coalAt(h, PROXIED), 64, "fuel in the proxied furnace");
		})
		.thenSucceed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 200)
	public void terminalListsProxiedFurnace(GameTestHelper h) {
		proxiedFurnace(h);
		terminalAbove(h, CONNECTOR.above());
		StorageTerminalBlockEntity te = terminal(h, CONNECTOR.above());
		h.startSequence()
		.thenWaitUntil(() -> eq(terminalCount(te, Items.COAL), 69L, "coal the terminal lists (64 in the proxied furnace + 5 in a chest)"))
		.thenSucceed();
	}
}
