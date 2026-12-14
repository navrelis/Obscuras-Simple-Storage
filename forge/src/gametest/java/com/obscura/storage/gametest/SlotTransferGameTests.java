package com.obscura.storage.gametest;

import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.entity.EntityTypes;
import com.obscura.storage.inventory.*;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.gametest.GameTestNamespace;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.BasicInventoryHopperBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeBlockInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeInventorySlot;
import com.obscura.storage.tidy.MoveResult;
import com.obscura.storage.util.HopperMode;

/**
 * Moving items between two handlers (hopper, exporter) when a handler does not do what its simulation promised.
 * IItemHandler has no transactions: whatever neither side takes must be handed on, and the hopper drops it.
 */
@GameTestNamespace(StorageMod.modid)
public class SlotTransferGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	private static final BlockPos SOURCE = new BlockPos(2, 4, 3);
	private static final BlockPos HOPPER = new BlockPos(2, 3, 3);
	private static final BlockPos CABLE = new BlockPos(2, 2, 3);
	private static final BlockPos CONNECTOR = new BlockPos(3, 2, 3);
	private static final BlockPos TARGET = new BlockPos(4, 2, 3);
	private static final BlockPos REDSTONE = new BlockPos(1, 3, 3);

	/** The test handler a beacon (a block entity without a container of its own: Forge capabilities need one) at this position offers. */
	private static final Map<BlockPos, IItemHandler> HANDLERS = new ConcurrentHashMap<>();

	@Mod.EventBusSubscriber(modid = "simple_storage_remastered_gametest")
	public static class Registration {
		@SubscribeEvent
		public static void attach(AttachCapabilitiesEvent.BlockEntities event) {
			BlockEntity be = event.getObject();
			IItemHandler handler = be.getType() == BlockEntityTypes.BEACON ? HANDLERS.get(be.getBlockPos()) : null;
			if (handler == null)return;
			LazyOptional<IItemHandler> lazy = LazyOptional.of(() -> handler);
			event.addCapability(Identifier.fromNamespaceAndPath("simple_storage_remastered_gametest", "handler"), new ICapabilityProvider() {
				@Override
				public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
					return cap == ForgeCapabilities.ITEM_HANDLER ? lazy.cast() : LazyOptional.empty();
				}
			});
			event.addListener(lazy::invalidate);
		}
	}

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
			if (lies && !simulate && in.is(Items.DIAMOND))setStackInSlot(slot, in.transmuteCopy(Items.COBBLESTONE, in.getCount()));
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
			ItemStack rest = super.insertItem(slot, stack.copyWithCount(takes), false);
			return stack.copyWithCount(stack.getCount() - takes + rest.getCount());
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
		GameTestHelpers.assertValueEqual(h, countIn(src, Items.DIAMOND) + countIn(src, Items.COBBLESTONE) + inTarget + count(rest), 5, "items in the source + in the target + handed on");
		GameTestHelpers.assertValueEqual(h, countIn(dst, Items.COBBLESTONE), 0, "cobblestone in the target, only diamonds were asked for");
		if (exact)GameTestHelpers.assertValueEqual(h, moved, inTarget, "reported as moved");
		h.succeed();
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void transferToRefusedByBothSides(GameTestHelper h) {
		transfer(h, false, 0, false);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void transferToTargetTakesLess(GameTestHelper h) {
		transfer(h, false, 1, false);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void transferToGetsAnotherItem(GameTestHelper h) {
		transfer(h, true, 64, false);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void transferCountRefusedByBothSides(GameTestHelper h) {
		transfer(h, false, 0, true);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void transferCountTargetTakesLess(GameTestHelper h) {
		transfer(h, false, 1, true);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void transferCountGetsAnotherItem(GameTestHelper h) {
		transfer(h, true, 64, true);
	}

	// ---- The same through a real hopper: what neither side takes drops at the hopper ----

	private static void handlerBlock(GameTestHelper h, BlockPos pos, IItemHandler handler) {
		HANDLERS.put(h.absolutePos(pos), handler);
		h.setBlock(pos, Blocks.BEACON);
	}

	/**
	 * Gives the items of one test its hopper's position as their name. {@link #drops} then finds them wherever they
	 * rolled (several blocks from the hopper) and never counts those of another test.
	 */
	private static ItemStack marked(GameTestHelper h, ItemStack stack) {
		stack.set(DataComponents.CUSTOM_NAME, mark(h));
		return stack;
	}

	private static Component mark(GameTestHelper h) {
		return Component.literal("test at " + h.absolutePos(HOPPER).toShortString());
	}

	/** Every dropped item of this test, in the whole level. */
	private static List<ItemEntity> drops(GameTestHelper h) {
		List<ItemEntity> out = new ArrayList<>();
		for (Entity e : h.getLevel().getAllEntities())
			if (e instanceof ItemEntity i && i.isAlive() && mark(h).equals(i.getItem().get(DataComponents.CUSTOM_NAME)))out.add(i);
		return out;
	}

	private static int dropped(GameTestHelper h, Item item) {
		int n = 0;
		for (ItemEntity e : drops(h))
			if (e.getItem().is(item))n += e.getItem().getCount();
		return n;
	}

	/** For a failure message: what dropped, and where it is now (from the hopper). */
	private static String where(GameTestHelper h) {
		StringBuilder s = new StringBuilder();
		for (ItemEntity e : drops(h))s.append(' ').append(e.getItem()).append(" at ").append(e.position().subtract(Vec3.atCenterOf(h.absolutePos(HOPPER))));
		return s.isEmpty() ? " none" : s.toString();
	}

	private static void hopper(GameTestHelper h, boolean lies, int takes, boolean pulse) {
		Source src = new Source(lies);
		src.setStackInSlot(0, marked(h, new ItemStack(Items.DIAMOND, 5)));
		Target dst = new Target(takes);
		handlerBlock(h, TARGET, dst);
		h.setBlock(CONNECTOR, Content.connector.get());
		handlerBlock(h, SOURCE, src);
		h.setBlock(HOPPER, facing(Content.basicInvHopper.get(), Direction.DOWN));
		place(h, CABLE, Content.invCable.get());
		BasicInventoryHopperBlockEntity hopper = GameTestHelpers.blockEntity(h, HOPPER);
		hopper.setFilter(marked(h, new ItemStack(Items.DIAMOND)));
		if (pulse) {
			hopper.setMode(HopperMode.PULSE);
			hopper.setAmount(2);
		}
		h.startSequence()
		.thenIdle(40)
		.thenExecute(() -> {
			if (pulse)h.setBlock(REDSTONE, Blocks.REDSTONE_BLOCK);
		})
		.thenIdle(40)
		.thenExecute(() -> {
			Item out = lies ? Items.COBBLESTONE : Items.DIAMOND;
			GameTestHelpers.assertTrue(h, countIn(src, Items.DIAMOND) < 5, "the hopper never tried");
			GameTestHelpers.assertValueEqual(h, countIn(dst, Items.COBBLESTONE), 0, "cobblestone in the target, the filter is diamonds");
			GameTestHelpers.assertTrue(h, dropped(h, out) > 0, "nothing dropped at the hopper, dropped:" + where(h));
			int all = 0;
			for (Item i : new Item[] {Items.DIAMOND, Items.COBBLESTONE})all += countIn(src, i) + countIn(dst, i) + dropped(h, i);
			GameTestHelpers.assertValueEqual(h, all, 5, "items in the source + in the target + dropped (a hopper holds none itself), dropped:" + where(h) + ", total");
		})
		.thenSucceed();
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void hopperDropsWhatBothSidesRefuse(GameTestHelper h) {
		hopper(h, false, 0, false);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void hopperNeverMovesAnotherItem(GameTestHelper h) {
		hopper(h, true, 64, false);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void pulseDropsWhatBothSidesRefuse(GameTestHelper h) {
		hopper(h, false, 0, true);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void pulseNeverMovesAnotherItem(GameTestHelper h) {
		hopper(h, true, 64, true);
	}

	// ---- Tidy: an item it did not plan to move never reaches the destination ----

	private static void tidy(GameTestHelper h, boolean lies, boolean takesItBack) {
		ItemStackHandler src = takesItBack ? new ItemStackHandler(1) {
			@Override
			public ItemStack extractItem(int slot, int amount, boolean simulate) {
				if (lies && !simulate)setStackInSlot(slot, getStackInSlot(slot).transmuteCopy(Items.COBBLESTONE, getStackInSlot(slot).getCount()));
				return super.extractItem(slot, amount, simulate);
			}
		} : new Source(lies);
		src.setStackInSlot(0, marked(h, new ItemStack(Items.DIAMOND, 5)));
		Target dst = new Target(64);
		handlerBlock(h, SOURCE, src);
		handlerBlock(h, TARGET, dst);
		BlockInventoryAccess from = new ForgeBlockInventoryAccess(), to = new ForgeBlockInventoryAccess();
		from.onLoad(h.getLevel(), h.absolutePos(SOURCE), Direction.UP, () -> true);
		to.onLoad(h.getLevel(), h.absolutePos(TARGET), Direction.UP, () -> true);
		MoveResult r = TidyIO.move(from, from, 0, marked(h, new ItemStack(Items.DIAMOND)), 5, to, to, -1, null);
		GameTestHelpers.assertValueEqual(h, countIn(dst, Items.COBBLESTONE), 0, "cobblestone in the destination, the plan was diamonds");
		GameTestHelpers.assertValueEqual(h, countIn(dst, Items.DIAMOND), lies ? 0 : 5, "diamonds in the destination");
		GameTestHelpers.assertValueEqual(h, r.moved(), countIn(dst, Items.DIAMOND), "reported as moved");
		GameTestHelpers.assertValueEqual(h, countIn(src, Items.COBBLESTONE), lies && takesItBack ? 5 : 0, "cobblestone back in the source");
		GameTestHelpers.assertValueEqual(h, dropped(h, Items.COBBLESTONE), lies && !takesItBack ? 5 : 0, "cobblestone dropped at the source");
		h.succeed();
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void tidyMovesWhatItPlanned(GameTestHelper h) {
		tidy(h, false, true);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void tidyPutsAnotherItemBack(GameTestHelper h) {
		tidy(h, true, true);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void tidyDropsAnotherItemTheSourceRefuses(GameTestHelper h) {
		tidy(h, true, false);
	}

	// ---- Orphans: a wrong item the source does not take back drops at the terminal in the same call ----

	private static void terminalOrphans(GameTestHelper h, boolean thenFails) {
		ItemStackHandler src = new ItemStackHandler(2) {
			@Override
			public ItemStack extractItem(int slot, int amount, boolean simulate) {
				if (!simulate && slot == 1)throw new IllegalStateException("test: this slot fails");
				if (!simulate)setStackInSlot(0, getStackInSlot(0).transmuteCopy(Items.COBBLESTONE, getStackInSlot(0).getCount()));
				return super.extractItem(slot, amount, simulate);
			}

			@Override
			public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
				return stack;
			}
		};
		src.setStackInSlot(0, marked(h, new ItemStack(Items.DIAMOND, 5)));
		if (thenFails)src.setStackInSlot(1, marked(h, new ItemStack(Items.DIAMOND, 5)));
		handlerBlock(h, TARGET, src);
		h.setBlock(CONNECTOR, Content.connector.get());
		terminalAbove(h, CONNECTOR.above());
		StorageTerminalBlockEntity te = terminal(h, CONNECTOR.above());
		h.startSequence()
		.thenWaitUntil(() -> GameTestHelpers.assertValueEqual(h, terminalCount(te, Items.DIAMOND), thenFails ? 10L : 5L, "network ready"))
		.thenExecute(() -> {
			InventorySlot.takeOrphans();
			boolean failed = false;
			try {
				GameTestHelpers.assertTrue(h, te.pullStack(new StoredItemStack(marked(h, new ItemStack(Items.DIAMOND))), 64) == null, "no diamonds may come out");
			} catch (IllegalStateException e) {
				failed = true;
			}
			GameTestHelpers.assertValueEqual(h, failed, thenFails, "the inventory failed");
			GameTestHelpers.assertValueEqual(h, count(InventorySlot.takeOrphans()), 0, "orphans left for the next take, maybe of another network");
			GameTestHelpers.assertValueEqual(h, dropped(h, Items.COBBLESTONE), 5, "cobblestone dropped at the terminal");
		})
		.thenSucceed();
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void terminalDropsOrphans(GameTestHelper h) {
		terminalOrphans(h, false);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void terminalDropsOrphansAfterAnException(GameTestHelper h) {
		terminalOrphans(h, true);
	}
}
