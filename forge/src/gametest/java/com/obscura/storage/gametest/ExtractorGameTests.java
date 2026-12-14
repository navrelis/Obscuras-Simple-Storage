package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import com.obscura.storage.Config;
import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.InventoryCableConnectorBlock;
import com.obscura.storage.block.InventoryProxyBlock;
import com.obscura.storage.block.entity.BasicInventoryHopperBlockEntity;
import com.obscura.storage.block.entity.ExtractorBlockEntity;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.util.FilterBlockStatus;

/**
 * Extractor in a real world: it sits at {@link #BLOCK} facing east, pulls from the inventory at
 * {@link #FRONT} and inserts into the block behind it ({@link #BACK}: a chest, or a cable to a
 * connector). The furnace test stacks it vertically instead.
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class ExtractorGameTests {
	private static final BlockPos BLOCK = new BlockPos(3, 3, 3);
	private static final BlockPos BACK = new BlockPos(2, 3, 3);
	private static final BlockPos FRONT = new BlockPos(4, 3, 3);
	private static final BlockPos REDSTONE = new BlockPos(3, 4, 3);
	private static final BlockPos CONNECTOR = new BlockPos(1, 3, 3);
	private static final BlockPos NET_A = new BlockPos(1, 3, 2);
	private static final BlockPos NET_B = new BlockPos(1, 3, 4);

	private static int cooldown() {
		return Math.max(1, Config.get().filterBlockCooldown);
	}

	private static ExtractorBlockEntity extractor(GameTestHelper h, BlockPos pos, Direction front, ItemStack... filter) {
		h.setBlock(pos, facing(Content.extractor.get(), front));
		ExtractorBlockEntity be = be(h, pos);
		for (int i = 0; i < filter.length; i++)be.setFilterStack(i, filter[i]);
		return be;
	}

	private static boolean nothingDropped(GameTestHelper h) {
		return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BLOCK)).inflate(3)).isEmpty();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 300)
	public void extractorTakesFurnaceOutputOnly(GameTestHelper h) {
		BlockPos chest = new BlockPos(3, 2, 3), furnace = new BlockPos(3, 4, 3);
		chest(h, chest);
		h.setBlock(furnace, Blocks.FURNACE);
		Container f = container(h, furnace);
		// Dirt does not smelt, so the coal is never burnt and every slot keeps what the test put there
		f.setItem(0, new ItemStack(Items.DIRT, 5));
		f.setItem(1, new ItemStack(Items.COAL, 3));
		f.setItem(2, new ItemStack(Items.IRON_INGOT, 4));
		f.setChanged();
		// Under the furnace, front up: the furnace's bottom face, which hands out the output only
		ExtractorBlockEntity x = extractor(h, BLOCK, Direction.UP, new ItemStack(Items.IRON_INGOT), new ItemStack(Items.COAL), new ItemStack(Items.DIRT));
		h.startSequence()
		.thenWaitUntil(() -> eq(count(h, chest, Items.IRON_INGOT), 4, "the output in the chest behind"))
		.thenIdle(6 * cooldown())
		.thenExecute(() -> {
			eq(f.getItem(0).getCount(), 5, "input slot untouched");
			GameTestUtil.assertTrue(h, f.getItem(1).is(Items.COAL) && f.getItem(1).getCount() == 3, "fuel slot untouched: " + f.getItem(1));
			GameTestUtil.assertTrue(h, f.getItem(2).isEmpty(), "output slot emptied");
			eq(count(h, chest, Items.COAL) + count(h, chest, Items.DIRT), 0, "fuel or input in the chest");
			GameTestUtil.assertTrue(h, x.isIdle(), "nothing more to take: the Extractor must be idle");
		})
		.thenSucceed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 300)
	public void extractorFilterAndEmptyFilter(GameTestHelper h) {
		int cd = cooldown();
		chest(h, BACK);
		chest(h, FRONT, new ItemStack(Items.COBBLESTONE, 20), new ItemStack(Items.STONE, 10));
		ExtractorBlockEntity x = extractor(h, BLOCK, Direction.EAST);
		h.startSequence()
		.thenIdle(5 * cd)
		.thenExecute(() -> {
			eq(count(h, FRONT, Items.COBBLESTONE), 20, "an empty filter moves nothing");
			eq(x.getStatus(), FilterBlockStatus.NO_FILTER, "status");
			x.setFilterStack(0, new ItemStack(Items.COBBLESTONE));
		})
		.thenWaitUntil(() -> eq(count(h, BACK, Items.COBBLESTONE), 20, "cobblestone pulled"))
		.thenIdle(5 * cd)
		.thenExecute(() -> {
			eq(count(h, FRONT, Items.STONE), 10, "stone does not match and must stay");
			eq(count(h, BACK, Items.STONE), 0, "stone pulled");
		})
		.thenSucceed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 300)
	public void extractorRedstoneStopsIt(GameTestHelper h) {
		int cd = cooldown();
		chest(h, BACK);
		chest(h, FRONT, new ItemStack(Items.COBBLESTONE, 10));
		ExtractorBlockEntity x = extractor(h, BLOCK, Direction.EAST, new ItemStack(Items.COBBLESTONE));
		h.setBlock(REDSTONE, Blocks.REDSTONE_BLOCK);
		h.startSequence()
		.thenIdle(5 * cd)
		.thenExecute(() -> {
			eq(count(h, FRONT, Items.COBBLESTONE), 10, "a powered Extractor must not move anything");
			eq(x.getStatus(), FilterBlockStatus.STOPPED_BY_REDSTONE, "status");
			h.setBlock(REDSTONE, Blocks.AIR);
		})
		.thenWaitUntil(() -> eq(count(h, BACK, Items.COBBLESTONE), 10, "cobblestone moved after the signal is gone"))
		.thenSucceed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 400)
	public void extractorFullNetworkLosesNothing(GameTestHelper h) {
		int cd = cooldown();
		chest(h, BACK);
		Container dest = container(h, BACK);
		for (int i = 0; i < dest.getContainerSize(); i++)dest.setItem(i, new ItemStack(Items.DIRT, 64));
		dest.setChanged();
		chest(h, FRONT, new ItemStack(Items.COBBLESTONE, 30));
		ExtractorBlockEntity x = extractor(h, BLOCK, Direction.EAST, new ItemStack(Items.COBBLESTONE));
		int[] added = new int[1];
		h.onEachTick(() -> eq(count(h, FRONT, Items.COBBLESTONE) + count(dest, Items.COBBLESTONE), 30 + added[0], "conservation: cobblestone"));
		h.startSequence()
		.thenIdle(6 * cd)
		.thenExecute(() -> {
			eq(count(h, FRONT, Items.COBBLESTONE), 30, "a full network: the items stay in front");
			GameTestUtil.assertTrue(h, x.isIdle(), "full network: the Extractor must be idle");
			GameTestUtil.assertTrue(h, nothingDropped(h), "nothing may be dropped");
			// Room for exactly 5
			dest.setItem(13, new ItemStack(Items.COBBLESTONE, 59));
			added[0] = 59;
			dest.setChanged();
		})
		.thenWaitUntil(() -> eq(dest.getItem(13).getCount(), 64, "the partial stack is filled up"))
		.thenIdle(6 * cd)
		.thenExecute(() -> {
			eq(count(h, FRONT, Items.COBBLESTONE), 25, "only what fits moves");
			GameTestUtil.assertTrue(h, x.isIdle(), "full network again: the Extractor must be idle");
			GameTestUtil.assertTrue(h, nothingDropped(h), "nothing may be dropped");
		})
		.thenSucceed();
	}

	/**
	 * The chest in front is also network storage (a cable connector on top of it, cabled to the
	 * Extractor's back). Its own slots are never destinations: with no other room nothing moves at all,
	 * with room elsewhere the items go there.
	 */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 600)
	public void extractorFrontOnNetworkIsNotCycled(GameTestHelper h) {
		int cd = cooldown();
		chest(h, NET_A);
		chest(h, NET_B);
		Container a = container(h, NET_A), b = container(h, NET_B);
		for (Container c : new Container[] {a, b}) {
			for (int i = 0; i < c.getContainerSize(); i++)c.setItem(i, new ItemStack(Items.DIRT, 64));
			c.setChanged();
		}
		h.setBlock(CONNECTOR, Content.connector.get());
		// Room in the front chest itself, the place the items must never be moved to
		ItemStack named = new ItemStack(Items.COBBLESTONE, 10);
		named.setHoverName(Component.literal("already here"));
		chest(h, FRONT, new ItemStack(Items.COBBLESTONE, 40), ItemStack.EMPTY, named);
		Container front = container(h, FRONT);
		ExtractorBlockEntity x = extractor(h, BLOCK, Direction.EAST, new ItemStack(Items.COBBLESTONE));
		BlockPos cc = FRONT.above();
		h.setBlock(cc, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.DOWN));
		place(h, BACK, Content.invCable.get());
		place(h, BACK.above(), Content.invCable.get());
		place(h, BLOCK.above(), Content.invCable.get());
		refreshShape(h, cc);
		refreshShape(h, BACK.above());
		refreshShape(h, BACK);
		InventoryConnectorBlockEntity c = be(h, CONNECTOR);
		h.onEachTick(() -> eq(count(front, Items.COBBLESTONE) + count(a, Items.COBBLESTONE) + count(b, Items.COBBLESTONE), 50, "conservation: cobblestone"));
		String[] before = new String[1];
		h.startSequence()
		.thenWaitUntil(() -> eq(c.getInventoryCount(), 3, "inventories on the network (two chests at the connector + the front chest)"))
		.thenExecute(() -> before[0] = slots(front))
		.thenIdle(8 * cd)
		.thenExecute(() -> {
			eq(slots(front), before[0], "no room outside the front chest: nothing may move inside it");
			GameTestUtil.assertTrue(h, x.isIdle(), "the Extractor must be idle");
			// Room elsewhere on the network
			a.setItem(0, ItemStack.EMPTY);
			a.setChanged();
		})
		.thenWaitUntil(() -> GameTestUtil.assertTrue(h, !a.getItem(0).isEmpty(), "the free slot of the network chest is used"))
		.thenIdle(6 * cd)
		.thenExecute(() -> {
			GameTestUtil.assertTrue(h, a.getItem(0).is(Items.COBBLESTONE), "cobblestone in the network chest: " + a.getItem(0));
			GameTestUtil.assertTrue(h, x.isIdle(), "the Extractor must settle");
			GameTestUtil.assertTrue(h, nothingDropped(h), "nothing may be dropped");
		})
		.thenSucceed();
	}

	private static String slots(Container c) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < c.getContainerSize(); i++) {
			ItemStack s = c.getItem(i);
			if (!s.isEmpty())sb.append(i).append(':').append(Registry.ITEM.getKey(s.getItem()).getPath()).append('x').append(s.getCount()).append(' ');
		}
		return sb.toString();
	}

	/**
	 * The network holds only a chest and a furnace an Inventory Proxy faces. The furnace is a network
	 * member (for terminals), but a machine: the Extractor never inserts into it, even where its fuel slot
	 * holds the same item with room left.
	 *
	 * <p>Unlike 1.21.1, the 1.20.1 connector scan skips Inventory Proxies, so the proxy joins the network
	 * through a Cable Connector facing it (on the Extractor's back cable) instead of standing next to the connector.
	 */
	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 400)
	public void extractorNeverInsertsIntoProxiedFurnace(GameTestHelper h) {
		BlockPos cc = BACK.south(), proxy = cc.south(), furnace = proxy.south();
		chest(h, NET_A);
		h.setBlock(furnace, Blocks.FURNACE);
		Container f = container(h, furnace);
		f.setItem(1, new ItemStack(Items.COAL, 10));
		f.setChanged();
		h.setBlock(proxy, Content.invProxy.get().defaultBlockState().setValue(InventoryProxyBlock.FACING, Direction.SOUTH));
		h.setBlock(CONNECTOR, Content.connector.get());
		chest(h, FRONT, new ItemStack(Items.COAL, 20));
		ExtractorBlockEntity x = extractor(h, BLOCK, Direction.EAST, new ItemStack(Items.COAL));
		place(h, BACK, Content.invCable.get());
		h.setBlock(cc, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.SOUTH));
		refreshShape(h, cc);
		refreshShape(h, BACK);
		InventoryConnectorBlockEntity c = be(h, CONNECTOR);
		h.onEachTick(() -> GameTestUtil.assertTrue(h, f.getItem(1).is(Items.COAL) && f.getItem(1).getCount() == 10, "the Extractor inserted into the proxied furnace: " + f.getItem(1)));
		h.startSequence()
		.thenWaitUntil(() -> eq(c.getInventoryCount(), 2, "inventories on the network (the chest + the proxied furnace)"))
		.thenWaitUntil(() -> eq(count(h, NET_A, Items.COAL), 20, "coal in the network chest"))
		.thenIdle(4 * cooldown())
		.thenExecute(() -> {
			eq(count(h, FRONT, Items.COAL), 0, "coal left in front");
			GameTestUtil.assertTrue(h, x.isIdle(), "nothing left to do: the Extractor must be idle");
		})
		.thenSucceed();
	}

	// ---- Basic Inventory Hopper: no recipe any more, but it still loads and works ----

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 300)
	public void basicInventoryHopperPlacedByCommandStillWorks(GameTestHelper h) {
		MinecraftServer server = h.getLevel().getServer();
		GameTestUtil.assertTrue(h, server.getRecipeManager().byKey(new ResourceLocation("simple_storage_remastered", "basic_inventory_hopper")).isEmpty(), "the Basic Inventory Hopper must have no recipe");
		GameTestUtil.assertTrue(h, server.getRecipeManager().byKey(new ResourceLocation("simple_storage_remastered", "extractor")).isPresent(), "the Extractor must have a recipe");
		BlockPos source = new BlockPos(2, 4, 3), hopper = new BlockPos(2, 3, 3), cable = new BlockPos(2, 2, 3), net = new BlockPos(4, 2, 3);
		chest(h, net);
		h.setBlock(new BlockPos(3, 2, 3), Content.connector.get());
		chest(h, source, new ItemStack(Items.COBBLESTONE, 5));
		BlockPos abs = h.absolutePos(hopper);
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput().withLevel(h.getLevel()),
				"setblock " + abs.getX() + " " + abs.getY() + " " + abs.getZ() + " simple_storage_remastered:basic_inventory_hopper[facing=down]");
		GameTestUtil.assertTrue(h, h.getBlockEntity(hopper) instanceof BasicInventoryHopperBlockEntity, "the block entity of the Basic Inventory Hopper");
		place(h, cable, Content.invCable.get());
		h.startSequence()
		.thenWaitUntil(() -> eq(count(h, net, Items.COBBLESTONE), 5, "the hopper moved the cobblestone into the network"))
		.thenSucceed();
	}
}
