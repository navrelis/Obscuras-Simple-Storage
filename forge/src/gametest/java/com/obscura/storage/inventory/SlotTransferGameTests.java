package com.obscura.storage.inventory;

import static com.obscura.storage.gametest.GameTestUtil.eq;
import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import com.obscura.storage.StorageMod;
import com.obscura.storage.gametest.GameTestUtil;
import com.obscura.storage.forge.inventory.ForgeInventorySlot;

/**
 * Moving items between two handlers (hopper, exporter) when a handler does not do what its simulation promised.
 * IItemHandler has no transactions: whatever neither side takes must be handed on, and the hopper drops it.
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class SlotTransferGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY;
	/** Own batch: these must not run beside InventoryLinkGameTests. */
	private static final String BATCH = "new_engine";

	private static final BlockPos CABLE = new BlockPos(2, 2, 3);
	private static final BlockPos REDSTONE = new BlockPos(1, 3, 3);

	/**
	 * Gives what it holds, or (with {@code lies}) turns diamonds into cobblestone when really extracted from, and
	 * never takes anything back.
	 */
	private static final class Source extends ItemStackHandler {
		private final boolean lies;

		Source(boolean lies) {
			super(1);
			this.lies = lies;
			setStackInSlot(0, new ItemStack(Items.DIAMOND, 5));
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			ItemStack in = getStackInSlot(slot);
			if (lies && !simulate && in.is(Items.DIAMOND))setStackInSlot(slot, new ItemStack(Items.COBBLESTONE, in.getCount()));
			return super.extractItem(slot, amount, simulate);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			return stack;
		}
	}

	/** Its simulation takes everything; really it takes at most {@code takes} items per insertion. */
	private static final class Target extends ItemStackHandler {
		private final int takes;

		Target(int takes) {
			super(1);
			this.takes = takes;
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (simulate || stack.getCount() <= takes)return super.insertItem(slot, stack, simulate);
			if (takes == 0)return stack;
			ItemStack rest = super.insertItem(slot, ItemHandlerHelper.copyStackWithSize(stack, takes), false);
			return ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - takes + rest.getCount());
		}
	}

	private static int countIn(IItemHandler h, Item item) {
		int n = 0;
		for (int i = 0; i < h.getSlots(); i++)if (h.getStackInSlot(i).is(item))n += h.getStackInSlot(i).getCount();
		return n;
	}

	private static int count(List<ItemStack> l) {
		int n = 0;
		for (ItemStack s : l)n += s.getCount();
		return n;
	}

	private static InventorySlot slot(IItemHandler h, ItemStack expected) {
		return new ForgeInventorySlot(h, s -> {}, 0, expected);
	}

	/** Moves 5 items and checks that all 5 are in the source, in the target or handed on. */
	private static void transfer(GameTestHelper h, boolean lies, int takes, boolean exact) {
		Source src = new Source(lies);
		Target dst = new Target(takes);
		InventorySlot.takeOrphans();
		List<ItemStack> rest = new ArrayList<>();
		InventorySlot from = slot(src, new ItemStack(Items.DIAMOND)), to = slot(dst, null);
		int moved = -1;
		if (exact)moved = from.transferCount(5, to, rest::add);
		else from.transferTo(5, to);
		rest.addAll(InventorySlot.takeOrphans());
		int inTarget = countIn(dst, Items.DIAMOND) + countIn(dst, Items.COBBLESTONE);
		eq(countIn(src, Items.DIAMOND) + countIn(src, Items.COBBLESTONE) + inTarget + count(rest), 5, "items in the source + in the target + handed on");
		eq(countIn(dst, Items.COBBLESTONE), 0, "cobblestone in the target, only diamonds were asked for");
		if (exact)eq(moved, inTarget, "reported as moved");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 40)
	public void transferToRefusedByBothSides(GameTestHelper h) {
		transfer(h, false, 0, false);
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 40)
	public void transferToTargetTakesLess(GameTestHelper h) {
		transfer(h, false, 1, false);
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 40)
	public void transferToGetsAnotherItem(GameTestHelper h) {
		transfer(h, true, 64, false);
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 40)
	public void transferCountRefusedByBothSides(GameTestHelper h) {
		transfer(h, false, 0, true);
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 40)
	public void transferCountTargetTakesLess(GameTestHelper h) {
		transfer(h, false, 1, true);
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 40)
	public void transferCountGetsAnotherItem(GameTestHelper h) {
		transfer(h, true, 64, true);
	}

}
