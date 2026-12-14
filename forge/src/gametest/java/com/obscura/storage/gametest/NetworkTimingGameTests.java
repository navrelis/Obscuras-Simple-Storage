package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.inventory.StoredItemStack;

/**
 * Times one big network: what the connector and an open terminal cost per tick, and what moving a stack costs.
 * Fails only on wrong contents; the times are printed ("[network timing]") to compare versions.
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class NetworkTimingGameTests {
	private static final BlockPos CONNECTOR = new BlockPos(4, 4, 4);
	private static final BlockPos TERMINAL = new BlockPos(4, 5, 4);
	private static final Item[] ITEMS = {Items.IRON_INGOT, Items.COBBLESTONE, Items.DIRT, Items.OAK_LOG, Items.SAND, Items.GRAVEL, Items.REDSTONE, Items.COAL, Items.STRING};
	private static final int ROUNDS = 200;

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 600, batch = "timing")
	public void bigNetworkTiming(GameTestHelper h) {
		int chests = 0;
		for (BlockPos p : BlockPos.betweenClosed(2, 2, 2, 6, 6, 6)) {
			BlockPos pos = p.immutable();
			if (pos.equals(CONNECTOR) || pos.equals(TERMINAL))continue;
			ItemStack[] content = new ItemStack[26];
			for (int i = 0; i < content.length; i++)content[i] = new ItemStack(ITEMS[(i + chests) % ITEMS.length], 32);
			chest(h, pos, content);
			chests++;
		}
		int inventories = chests;
		h.setBlock(CONNECTOR, Content.connector.get());
		terminalAbove(h, TERMINAL);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		InventoryConnectorBlockEntity connector = be(h, CONNECTOR);
		long total = inventories * 26L * 32L;
		long[] before = new long[1];
		h.startSequence()
		.thenWaitUntil(() -> {
			long sum = 0;
			for (Item i : ITEMS)sum += terminalCount(te, i);
			eq(sum, total, "items listed by the terminal");
			eq(connector.getInventoryCount(), inventories, "inventories in the network");
		})
		.thenExecute(() -> connector.getDoctorStats().reset())
		// An open terminal reads the network every tick
		.thenExecuteFor(200, () -> before[0] = terminalCount(te, Items.COBBLESTONE))
		.thenExecute(() -> {
			double perTick = connector.getDoctorStats().avgNanosPerTick(h.getLevel().getGameTime());
			StoredItemStack cobble = new StoredItemStack(new ItemStack(Items.COBBLESTONE));
			long t0 = System.nanoTime();
			for (int i = 0; i < ROUNDS; i++) {
				StoredItemStack held = te.pullStack(cobble, 64);
				GameTestUtil.assertTrue(h, held != null && held.getQuantity() == 64, "pull of 64 cobblestone");
				GameTestUtil.assertTrue(h, te.pushStack(held) == null, "push back left a remainder");
			}
			double perMove = (System.nanoTime() - t0) / (double) ROUNDS;
			StorageMod.LOGGER.info("[network timing] {} chests: {} us per tick, {} us per pull and push of a stack",
					inventories, Math.round(perTick / 1000), Math.round(perMove / 1000));
		})
		.thenIdle(10)
		.thenWaitUntil(() -> eq(terminalCount(te, Items.COBBLESTONE), before[0], "cobblestone after moving it"))
		.thenSucceed();
	}
}
