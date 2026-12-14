package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.eq;

import java.util.Collection;
import java.util.List;
import java.util.Set;

import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

import com.obscura.storage.StorageMod;
import com.obscura.storage.forge.inventory.ForgeBlockInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeLabelledInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeNetworkHandler;
import com.obscura.storage.oldstorage.ItemHandlers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;

import com.obscura.storage.block.entity.IInventoryConnector;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.FrameLabel;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess.IInventory;
import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.oldstorage.IProxy;
import com.obscura.storage.oldstorage.MergedStorage;
import com.obscura.storage.platform.services.IStorageHelper;
import com.obscura.storage.tidy.TidyIO;
import com.obscura.storage.tidy.TidyMember;
import com.obscura.storage.util.Priority;

/** The old engine's view of a new engine network ({@link MergedStorage#of}), on real chests. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class BridgeGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY;
	private static final BlockPos A = new BlockPos(1, 2, 1), B = new BlockPos(4, 2, 1);

	@GameTest(template = EMPTY_STRUCTURE, batch = "bridge")
	public void viewFollowsTheMembers(GameTestHelper h) {
		GameTestUtil.chest(h, A, new ItemStack(Items.STONE, 5));
		GameTestUtil.chest(h, B, new ItemStack(Items.DIRT, 7));
		IInventoryAccess a = access(h, A), b = access(h, B);
		MultiInventoryAccess net = IStorageHelper.INSTANCE.multi();
		set(net, a);
		MergedStorage view = MergedStorage.of(net);
		eq(MergedStorage.of(net), view, "one view per network");
		eq(count(view, Items.STONE), 5L, "stone");
		eq(count(view, Items.DIRT), 0L, "dirt before");
		set(net, a, b);
		eq(count(view, Items.DIRT), 7L, "added inventory");
		Object part = view.getStorages().iterator().next();
		eq(view.positionOf(part), h.absolutePos(A), "position");
		eq(view.levelOf(part), h.getLevel(), "level");
		set(net, b);
		eq(count(view, Items.STONE), 0L, "removed inventory");
		eq(count(view, Items.DIRT), 7L, "remaining inventory");
		net.clear();
		eq(view.getStorages().size(), 0, "cleared network");
		eq(count(view, Items.DIRT), 0L, "cleared view");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "bridge")
	public void insertAndExtractChangeTheChests(GameTestHelper h) {
		GameTestUtil.chest(h, A, new ItemStack(Items.STONE, 5));
		MultiInventoryAccess net = IStorageHelper.INSTANCE.multi();
		set(net, access(h, A));
		MergedStorage view = MergedStorage.of(net);
		eq(insert(view, Items.DIRT, 10), 10L, "inserted");
		eq(GameTestUtil.count(h, A, Items.DIRT), 10, "dirt in the chest");
		eq(extract(view, Items.STONE, 3), 3L, "extracted");
		eq(GameTestUtil.count(h, A, Items.STONE), 2, "stone left");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "bridge")
	public void chestReplacedInTheSameTick(GameTestHelper h) {
		GameTestUtil.chest(h, A, new ItemStack(Items.STONE, 5));
		MultiInventoryAccess net = IStorageHelper.INSTANCE.multi();
		set(net, access(h, A));
		MergedStorage view = MergedStorage.of(net);
		eq(count(view, Items.STONE), 5L, "old chest");
		h.setBlock(A, Blocks.AIR);
		GameTestUtil.chest(h, A, new ItemStack(Items.DIRT, 4));
		eq(count(view, Items.STONE), 0L, "old chest gone");
		eq(count(view, Items.DIRT), 4L, "new chest read");
		eq(insert(view, Items.APPLE, 6), 6L, "inserted");
		eq(GameTestUtil.count(h, A, Items.APPLE), 6, "new chest filled");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "bridge")
	public void doubleChestHalfReplacedInTheSameTick(GameTestHelper h) {
		BlockPos right = A.east();
		GameTestUtil.doubleChest(h, A);
		GameTestUtil.fill(h, A, new ItemStack(Items.STONE, 5));
		GameTestUtil.fill(h, right, new ItemStack(Items.DIRT, 7));
		MultiInventoryAccess net = IStorageHelper.INSTANCE.multi();
		set(net, access(h, A), access(h, right));
		MergedStorage view = MergedStorage.of(net);
		eq(view.getStorages().size(), 1, "a double chest is one member");
		eq(count(view, Items.STONE) + count(view, Items.DIRT), 12L, "both halves");
		h.setBlock(right, Blocks.BARREL);
		eq(h.getBlockState(A).getValue(ChestBlock.TYPE), ChestType.SINGLE, "the other half is single now");
		eq(count(view, Items.STONE), 5L, "the half that stayed");
		eq(count(view, Items.DIRT), 0L, "the half that left");
		eq(insert(view, Items.APPLE, 64), 64L, "inserted");
		eq(GameTestUtil.count(h, A, Items.APPLE), 64, "all of it in the half that stayed");
		eq(extract(view, Items.STONE, 64), 5L, "extracted once");
		eq(GameTestUtil.count(h, A, Items.STONE), 0, "nothing doubled");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "bridge")
	public void filterKeepLastAndLabel(GameTestHelper h) {
		GameTestUtil.chest(h, A, new ItemStack(Items.STONE, 10));
		GameTestUtil.chest(h, B);
		IInventoryAccess a = access(h, A), b = access(h, B);
		BlockFilter filter = filter(h, A, Items.STONE);
		filter.setKeepLast(true);
		IInventoryAccess labelled = labelled(b, new FrameLabel(Set.of(Items.DIRT), List.of(), s -> null));
		MultiInventoryAccess net = IStorageHelper.INSTANCE.multi();
		set(net, filter.wrap(h.getLevel(), a), labelled);
		MergedStorage view = MergedStorage.of(net);
		eq(insert(view, Items.APPLE, 3), 0L, "neither the filter nor the label takes apples");
		eq(insert(view, Items.DIRT, 3), 3L, "dirt into the labelled chest");
		eq(GameTestUtil.count(h, B, Items.DIRT), 3, "labelled chest");
		eq(extract(view, Items.STONE, 64), 9L, "keep last");
		eq(GameTestUtil.count(h, A, Items.STONE), 1, "one stays");

		// The filter is changed: a new access, and the view follows
		filter.filter.setItem(0, GameTestUtil.itemFilter(Items.APPLE));
		filter.setKeepLast(false);
		set(net, filter.wrap(h.getLevel(), a), labelled);
		eq(count(view, Items.STONE), 0L, "stone no longer shown");
		eq(insert(view, Items.APPLE, 3), 3L, "apples allowed now");
		eq(GameTestUtil.count(h, A, Items.APPLE), 3, "filtered chest");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "bridge")
	public void twoFiltersKeepOneItem(GameTestHelper h) {
		GameTestUtil.chest(h, A, new ItemStack(Items.STONE, 10));
		BlockFilter first = filter(h, A, Items.STONE, Items.DIRT), second = filter(h, A, Items.STONE);
		first.setKeepLast(true);
		second.setKeepLast(true);
		MultiInventoryAccess net = IStorageHelper.INSTANCE.multi();
		set(net, second.wrap(h.getLevel(), first.wrap(h.getLevel(), access(h, A))));
		MergedStorage view = MergedStorage.of(net);
		eq(insert(view, Items.DIRT, 1), 0L, "both filters count");
		eq(extract(view, Items.STONE, 64), 9L, "one stays, as in the network itself");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "bridge")
	public void priorityAndTidyUnwrap(GameTestHelper h) {
		GameTestUtil.chest(h, A);
		GameTestUtil.chest(h, B);
		IInventoryAccess a = access(h, A), b = access(h, B);
		BlockFilter filter = filter(h, B, Items.STONE);
		filter.setPriority(Priority.HIGH);
		IInventoryAccess filtered = filter.wrap(h.getLevel(), b);
		MultiInventoryAccess net = IStorageHelper.INSTANCE.multi();
		set(net, a, filtered);
		MergedStorage view = MergedStorage.of(net);
		insert(view, Items.STONE, 2);
		eq(GameTestUtil.count(h, B, Items.STONE), 2, "high priority first");

		Object part = view.getStorages().iterator().next();
		TidyMember.Chain chain = new TidyMember.Chain();
		eq(TidyIO.unwrap(part, chain), b.getPlatformHandler(), "Tidy finds the filtered inventory");
		eq(chain.priority, Priority.HIGH, "priority");
		filter.setPriority(Priority.LOW);
		chain = new TidyMember.Chain();
		TidyIO.unwrap(part, chain);
		eq(chain.priority, Priority.LOW, "priority changed without a new access");

		set(net, a, filter.wrap(h.getLevel(), b));
		insert(view, Items.STONE, 3);
		eq(GameTestUtil.count(h, A, Items.STONE), 3, "low priority comes second");

		set(net, labelled(a, new FrameLabel(Set.of(Items.DIRT), List.of(), s -> null)));
		eq(TidyIO.unwrap(view.getStorages().iterator().next(), null), a.getPlatformHandler(), "behind a label");
		set(net, a);
		eq(TidyIO.unwrap(view.getStorages().iterator().next(), null), a.getPlatformHandler(), "plain inventory");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "bridge")
	public void proxiesLeadToTheViewOrNowhere(GameTestHelper h) {
		GameTestUtil.chest(h, A, new ItemStack(Items.STONE, 5));
		MultiInventoryAccess net = IStorageHelper.INSTANCE.multi();
		set(net, access(h, A));
		IInventory toNet = () -> net;
		eq(IProxy.resolve(new ForgeNetworkHandler(toNet)), MergedStorage.of(net), "a network handler leads to the view");

		IInventoryAccess[] facing = new IInventoryAccess[2];
		IInventory first = () -> facing[0], second = () -> facing[1];
		facing[0] = handing(new ForgeNetworkHandler(second));
		facing[1] = handing(new ForgeNetworkHandler(first));
		eq(count(IProxy.resolve(new ForgeNetworkHandler(first)), Items.STONE), 0L, "two facing proxies are empty");
		h.succeed();
	}

	private static void set(MultiInventoryAccess net, IInventoryAccess... members) {
		net.build(new IInventoryConnector() {
			@Override
			public IInventoryAccess getMergedHandler() {
				return null;
			}

			@Override
			public Collection<IInventoryAccess> getConnectedInventories() {
				return List.of(members);
			}

			@Override
			public Collection<IInventoryConnector> getConnectedConnectors() {
				return List.of();
			}

			@Override
			public boolean hasConnectedInventories() {
				return true;
			}
		}, List.of());
	}

	private static IInventoryAccess access(GameTestHelper h, BlockPos rel) {
		BlockInventoryAccess a = IStorageHelper.INSTANCE.blockAccess(() -> {});
		a.onLoad(h.getLevel(), h.absolutePos(rel), Direction.UP, () -> true);
		return a;
	}

	private static BlockFilter filter(GameTestHelper h, BlockPos rel, Item... allowed) {
		BlockFilter f = new BlockFilter(h.absolutePos(rel), () -> {});
		f.setSide(Direction.UP);
		f.filter.setItem(0, GameTestUtil.itemFilter(allowed));
		return f;
	}

	private static IInventoryAccess labelled(IInventoryAccess a, FrameLabel label) {
		return new ForgeLabelledInventoryAccess(a, label);
	}

	/** An access whose inventory is {@code handler}, as a proxy pointing at a proxy has it. */
	private static IInventoryAccess handing(IItemHandler handler) {
		return new ForgeBlockInventoryAccess() {
			@Override
			public IItemHandler get() {
				return handler;
			}
		};
	}

	private static long count(IItemHandler h, Item item) {
		long[] n = new long[1];
		ItemHandlers.forEach(h, (stack, amount) -> {
			if (stack.is(item))n[0] += amount;
			return true;
		});
		return n[0];
	}

	private static long insert(IItemHandler h, Item item, int amount) {
		return amount - ItemHandlers.insert(h, new ItemStack(item, amount), false).getCount();
	}

	/** By slot index, as other mods take items out. */
	private static long extract(IItemHandler h, Item item, int amount) {
		int taken = 0;
		for (int i = 0; i < h.getSlots() && taken < amount; i++) {
			if (h.getStackInSlot(i).is(item))taken += h.extractItem(i, amount - taken, false).getCount();
		}
		return taken;
	}
}
