package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntConsumer;

import com.mojang.authlib.GameProfile;

import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.AbstractStorageTerminalBlock;
import com.obscura.storage.block.AbstractStorageTerminalBlock.TerminalPos;
import com.obscura.storage.block.entity.CraftingTerminalBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.menu.CraftingTerminalMenu;
import com.obscura.storage.menu.StorageTerminalMenu;
import com.obscura.storage.util.TerminalSyncManager;
import com.obscura.storage.util.TerminalSyncManager.SlotAction;

/**
 * The terminal's item list while the network keeps changing (G7): rebuilt at most every
 * {@link TerminalSyncManager#SYNC_INTERVAL} ticks, at once after a player's action or when a menu opens, and
 * nothing a player takes, inserts or crafts depends on how old the list is. "A farm" adds one cobblestone to the
 * chest every tick; a viewer is a menu whose broadcastChanges runs every tick, as for a real player.
 * Loader independent except for the fake player (see the bottom).
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class TerminalSyncGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;
	private static final BlockPos CHEST = new BlockPos(1, 2, 2);
	/** An empty second chest south of the connector; the one-inventory case removes it again. */
	private static final BlockPos SECOND_CHEST = new BlockPos(1, 2, 4);
	private static final BlockPos CONNECTOR = new BlockPos(1, 2, 3);
	private static final BlockPos TERMINAL = new BlockPos(1, 3, 3);
	/** A second terminal on the same connector, from the east. */
	private static final BlockPos TERMINAL_B = new BlockPos(2, 2, 3);
	private static final int INTERVAL = TerminalSyncManager.SYNC_INTERVAL;
	/** The farm's first slot in the chest. */
	private static final int FEED_SLOT = 18;

	/** Chest north of a connector, a terminal (or crafting terminal) on top, optionally a second terminal east. */
	private static void network(GameTestHelper h, boolean crafting, boolean second, ItemStack... stacks) {
		chest(h, CHEST, stacks);
		chest(h, SECOND_CHEST);
		h.setBlock(CONNECTOR, Content.connector.get());
		if (crafting)h.setBlock(TERMINAL, Content.craftingTerminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.TERMINAL_POS, TerminalPos.DOWN));
		else terminalAbove(h, TERMINAL);
		if (second)h.setBlock(TERMINAL_B, Content.terminal.get().defaultBlockState()
				.setValue(AbstractStorageTerminalBlock.FACING, Direction.WEST).setValue(AbstractStorageTerminalBlock.TERMINAL_POS, TerminalPos.CENTER));
	}

	private static void network(GameTestHelper h) {
		network(h, false, false, new ItemStack(Items.DIAMOND, 10), new ItemStack(Items.EMERALD, 3));
	}

	/** The farm: one more cobblestone in the chest. */
	private static void feed(GameTestHelper h) {
		Container c = container(h, CHEST);
		for (int i = FEED_SLOT; i < c.getContainerSize(); i++) {
			ItemStack s = c.getItem(i);
			if (s.getCount() < 64) {
				c.setItem(i, new ItemStack(Items.COBBLESTONE, s.getCount() + 1));
				c.setChanged();
				return;
			}
		}
		throw new IllegalStateException("farm slots full");
	}

	/** Runs {@code body} on each of the next {@code n} ticks, with i = 0..n-1. */
	private static void everyTick(GameTestHelper h, int n, IntConsumer body) {
		long t = h.getTick();
		for (int i = 0; i < n; i++) {
			int k = i;
			h.runAtTickTime(t + 1 + i, () -> body.accept(k));
		}
	}

	private static StorageTerminalMenu open(ServerPlayer p, StorageTerminalBlockEntity te) {
		StorageTerminalMenu m = te instanceof CraftingTerminalBlockEntity c ? new CraftingTerminalMenu(0, p.getInventory(), c) : new StorageTerminalMenu(0, p.getInventory(), te);
		p.containerMenu = m;
		return m;
	}

	private static StoredItemStack key(Item item) {
		return new StoredItemStack(new ItemStack(item));
	}

	/** The entry the terminal's list holds for {@code item}, as a client would send it back with a click. */
	private static StoredItemStack listed(StorageTerminalBlockEntity te, Item item) {
		StoredItemStack s = te.getStacks().get(key(item));
		return s == null ? null : new StoredItemStack(s);
	}

	/** Ground truth: the items of {@code item} in the network's two chests. */
	private static int inNetwork(GameTestHelper h, Item item) {
		return count(h, CHEST, item) + count(h, SECOND_CHEST, item);
	}

	private static int countIn(Container c, Item item) {
		return count(c, item);
	}

	private static void ready(GameTestHelper h, StorageTerminalBlockEntity te) {
		h.assertValueEqual(terminalCount(te, Items.DIAMOND), 10L, "network ready");
	}

	/**
	 * With the farm running and {@code viewer} open: on the first tick (after a short warm-up) on which the terminal
	 * has just rebuilt its list, so that the next rebuild is {@link #INTERVAL} ticks away, runs {@code atRebuild}; on
	 * the tick after it {@code nextTick}. The farm stops after that. Returns the tick of atRebuild (-1 until then).
	 */
	private static long[] afterRebuild(GameTestHelper h, StorageTerminalBlockEntity te, StorageTerminalMenu viewer, Runnable atRebuild, Runnable nextTick) {
		int[] last = {te.getChangeCount()};
		long[] at = {-1};
		everyTick(h, 30, i -> {
			viewer.broadcastChanges();
			if (at[0] < 0) {
				boolean rebuilt = te.getChangeCount() != last[0];
				last[0] = te.getChangeCount();
				if (i >= 3 && rebuilt) {
					at[0] = h.getTick();
					atRebuild.run();
				}
			} else if (h.getTick() == at[0] + 1) {
				nextTick.run();
			}
			if (at[0] < 0 || h.getTick() <= at[0])feed(h);
		});
		return at;
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void constantChangesRebuildAtMostEveryInterval(GameTestHelper h) {
		network(h);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		List<Long> rebuilds = new ArrayList<>();
		h.startSequence()
		.thenWaitUntil(() -> ready(h, te))
		.thenExecute(() -> {
			StorageTerminalMenu m = open(player(h), te);
			int[] last = {te.getChangeCount()};
			everyTick(h, 50, i -> {
				m.broadcastChanges();
				if (te.getChangeCount() != last[0]) {
					last[0] = te.getChangeCount();
					rebuilds.add(h.getTick());
				}
				long real = inNetwork(h, Items.COBBLESTONE), shown = terminalCount(te, Items.COBBLESTONE);
				h.assertTrue(real - shown >= 0 && real - shown < INTERVAL, "tick " + i + ": the list is " + (real - shown) + " ticks behind the farm (real " + real + ", shown " + shown + ")");
				feed(h);
			});
		})
		.thenIdle(52)
		.thenExecute(() -> {
			h.assertTrue(rebuilds.size() >= 50 / INTERVAL - 1, "too few rebuilds while the network kept changing: " + rebuilds);
			for (int i = 1; i < rebuilds.size(); i++)
				h.assertTrue(rebuilds.get(i) - rebuilds.get(i - 1) >= INTERVAL, "rebuilt less than " + INTERVAL + " ticks apart: " + rebuilds);
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void singleChangeShownWithinInterval(GameTestHelper h) {
		singleChange(h, false);
	}

	/** S-b: a network of one inventory is quiet too (it used to report a change on every scan). */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void singleChangeShownWithinIntervalOneInventory(GameTestHelper h) {
		singleChange(h, true);
	}

	private void singleChange(GameTestHelper h, boolean oneInventory) {
		network(h);
		if (oneInventory)h.setBlock(SECOND_CHEST, Blocks.AIR);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		long[] changed = {-1, -1}, shown = {-1, -1};
		List<Long> rebuilds = new ArrayList<>();
		h.startSequence()
		.thenWaitUntil(() -> ready(h, te))
		.thenExecute(() -> {
			StorageTerminalMenu m = open(player(h), te);
			Container c = container(h, CHEST);
			int[] last = {te.getChangeCount()};
			everyTick(h, 70, i -> {
				m.broadcastChanges();
				if (te.getChangeCount() != last[0]) {
					last[0] = te.getChangeCount();
					rebuilds.add(h.getTick());
				}
				long d = terminalCount(te, Items.DIAMOND);
				if (d == 11 && shown[0] < 0)shown[0] = h.getTick();
				if (d == 12 && shown[1] < 0)shown[1] = h.getTick();
				if (i == 50) {
					// After a quiet spell, long enough for the new network to settle (its connector's first checks)
					c.setItem(0, new ItemStack(Items.DIAMOND, 11));
					c.setChanged();
					changed[0] = h.getTick();
				} else if (shown[0] >= 0 && changed[1] < 0) {
					// Right after the rebuild that showed the first change, then quiet
					c.setItem(0, new ItemStack(Items.DIAMOND, 12));
					c.setChanged();
					changed[1] = h.getTick();
				}
			});
		})
		.thenIdle(72)
		.thenExecute(() -> {
			h.assertTrue(shown[0] >= 0 && shown[0] - changed[0] <= 1, "the first change after a quiet spell must show on the next tick: changed " + changed[0] + ", shown " + shown[0] + ", rebuilds " + rebuilds);
			h.assertTrue(shown[1] >= 0 && shown[1] - changed[1] <= INTERVAL, "a single change must show within " + INTERVAL + " ticks: changed " + changed[1] + ", shown " + shown[1] + ", rebuilds " + rebuilds);
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void actionShowsNextTickOtherTerminalWithinInterval(GameTestHelper h) {
		network(h, false, true, new ItemStack(Items.DIAMOND, 10));
		StorageTerminalBlockEntity a = terminal(h, TERMINAL), b = terminal(h, TERMINAL_B);
		long[] acted = {-1}, bShown = {-1};
		StorageTerminalMenu[] ma = new StorageTerminalMenu[1];
		h.startSequence()
		.thenWaitUntil(() -> {
			ready(h, a);
			ready(h, b);
		})
		.thenExecute(() -> {
			// Two viewers on terminal A, one on terminal B; the farm runs all the time
			ma[0] = open(player(h), a);
			StorageTerminalMenu ma2 = open(player(h), a), mb = open(player(h), b);
			int[] lastA = {a.getChangeCount()};
			everyTick(h, 40, i -> {
				ma[0].broadcastChanges();
				ma2.broadcastChanges();
				mb.broadcastChanges();
				long real = inNetwork(h, Items.COBBLESTONE);
				// Each terminal keeps its own interval: a viewer or an action at A never holds B back
				h.assertTrue(real - terminalCount(a, Items.COBBLESTONE) < INTERVAL, "tick " + i + ": terminal A fell behind");
				h.assertTrue(real - terminalCount(b, Items.COBBLESTONE) < INTERVAL, "tick " + i + ": terminal B fell behind");
				boolean rebuiltA = a.getChangeCount() != lastA[0];
				lastA[0] = a.getChangeCount();
				if (acted[0] < 0 && i >= 12 && rebuiltA) {
					// Right after A's rebuild, so its next scheduled one is INTERVAL ticks away
					ma[0].onInteract(listed(a, Items.DIAMOND), SlotAction.PULL_OR_PUSH_STACK, false);
					h.assertValueEqual(ma[0].getCarried().getCount(), 10, "diamonds taken");
					h.assertValueEqual(inNetwork(h, Items.DIAMOND), 0, "diamonds left in the chest");
					acted[0] = h.getTick();
				} else if (acted[0] >= 0 && h.getTick() == acted[0] + 1) {
					h.assertValueEqual(terminalCount(a, Items.DIAMOND), 0L, "both viewers of the acting terminal see the take on the next tick");
				}
				if (acted[0] >= 0 && bShown[0] < 0 && terminalCount(b, Items.DIAMOND) == 0)bShown[0] = h.getTick();
				feed(h);
			});
		})
		.thenIdle(42)
		.thenExecute(() -> {
			h.assertTrue(acted[0] >= 0, "terminal A never rebuilt");
			h.assertTrue(bShown[0] >= 0 && bShown[0] - acted[0] <= INTERVAL, "terminal B must show the take within " + INTERVAL + " ticks: taken " + acted[0] + ", shown " + bShown[0]);
			// Put them back: nothing lost, nothing made
			ma[0].onInteract(null, SlotAction.PULL_OR_PUSH_STACK, false);
			h.assertTrue(ma[0].getCarried().isEmpty(), "carried after putting back: " + ma[0].getCarried());
			h.assertValueEqual(inNetwork(h, Items.DIAMOND), 10, "diamonds back in the chest");
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void openingDuringChangesSendsTheFullList(GameTestHelper h) {
		network(h);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		boolean[] checked = {false};
		h.startSequence()
		.thenWaitUntil(() -> ready(h, te))
		.thenExecute(() -> {
			StorageTerminalMenu first = open(player(h), te);
			TerminalSyncManager client = new TerminalSyncManager(h.getLevel().registryAccess());
			StorageTerminalMenu[] second = {null};
			// Right after a rebuild a second player opens the terminal; the farm adds one more on that tick, which the
			// interval alone would keep from the list for INTERVAL ticks.
			afterRebuild(h, te, first, () -> second[0] = open(player(h), te), () -> {
				// What the new viewer's client holds after its first sync, done like broadcastChanges
				second[0].sync.updateTo(te.getChangeCount(), te.getStacks(), null, t -> client.receiveUpdate(h.getLevel().registryAccess(), t));
				h.assertValueEqual(client.getAmount(key(Items.COBBLESTONE)), (long) inNetwork(h, Items.COBBLESTONE), "cobblestone the new viewer sees");
				h.assertValueEqual(client.getAmount(key(Items.DIAMOND)), 10L, "diamonds the new viewer sees");
				h.assertValueEqual(client.getAmount(key(Items.EMERALD)), 3L, "emeralds the new viewer sees");
				h.assertValueEqual(client.getAsList().size(), 3, "item types the new viewer sees");
				checked[0] = true;
			});
		})
		.thenIdle(32)
		.thenExecute(() -> h.assertTrue(checked[0], "the terminal never rebuilt while the farm ran"))
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void outdatedListTakeAndInsertKeepItems(GameTestHelper h) {
		network(h);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		ServerPlayer p = player(h);
		long[][] at = {null};
		h.startSequence()
		.thenWaitUntil(() -> ready(h, te))
		.thenExecute(() -> {
			StorageTerminalMenu m = open(p, te);
			Container c = container(h, CHEST);
			at[0] = afterRebuild(h, te, m, () -> {
				// Items leave the chest without the terminal: its list still shows 10 diamonds and 3 emeralds
				c.setItem(0, new ItemStack(Items.DIAMOND, 4));
				c.setItem(1, ItemStack.EMPTY);
				c.setChanged();
				StoredItemStack diamonds = listed(te, Items.DIAMOND), emeralds = listed(te, Items.EMERALD);
				h.assertValueEqual(diamonds.getQuantity(), 10L, "the list must be outdated for this test");

				// Take half of what the list shows: only what is there comes out
				m.onInteract(diamonds, SlotAction.GET_HALF, false);
				h.assertValueEqual(m.getCarried().getCount(), 4, "carried after taking half of an outdated count");
				h.assertValueEqual(inNetwork(h, Items.DIAMOND), 0, "diamonds left after taking half");
				m.onInteract(null, SlotAction.PULL_OR_PUSH_STACK, false);
				h.assertTrue(m.getCarried().isEmpty(), "put back");
				h.assertValueEqual(inNetwork(h, Items.DIAMOND), 4, "diamonds after putting back");

				// Take one of an item that is gone: nothing comes out
				m.onInteract(emeralds, SlotAction.PULL_ONE, false);
				h.assertTrue(m.getCarried().isEmpty(), "an item that is gone must not be taken: " + m.getCarried());
				h.assertValueEqual(inNetwork(h, Items.EMERALD), 0, "emeralds");

				// Shift-click out: the player gets what the chest held
				m.onInteract(diamonds, SlotAction.SHIFT_PULL, false);
				h.assertValueEqual(countIn(p.getInventory(), Items.DIAMOND), 4, "diamonds in the player's inventory");
				h.assertValueEqual(inNetwork(h, Items.DIAMOND), 0, "diamonds left after shift-click");

				// Shift-click back in from the player's inventory
				for (int i = 0; i < m.slots.size(); i++) {
					Slot s = m.slots.get(i);
					if (s.container == p.getInventory() && s.getItem().is(Items.DIAMOND))m.quickMoveStack(p, i);
				}
				h.assertValueEqual(countIn(p.getInventory(), Items.DIAMOND), 0, "diamonds in the player's inventory after inserting");
				h.assertValueEqual(inNetwork(h, Items.DIAMOND), 4, "diamonds back in the chest");
			}, () -> {
				// The actions made the terminal rebuild at once
				h.assertValueEqual(terminalCount(te, Items.DIAMOND), 4L, "diamonds listed the tick after the actions");
				h.assertValueEqual(terminalCount(te, Items.EMERALD), 0L, "emeralds listed the tick after the actions");
			});
		})
		.thenIdle(32)
		.thenExecute(() -> h.assertTrue(at[0][0] >= 0, "the terminal never rebuilt while the farm ran"))
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void outdatedListCraftingKeepsItems(GameTestHelper h) {
		network(h, true, false, new ItemStack(Items.DIAMOND, 10), new ItemStack(Items.OAK_LOG, 16));
		CraftingTerminalBlockEntity te = h.getBlockEntity(TERMINAL);
		ServerPlayer p = player(h);
		long[][] at = {null};
		h.startSequence()
		.thenWaitUntil(() -> ready(h, te))
		.thenExecute(() -> {
			StorageTerminalMenu m = open(p, te);
			Container c = container(h, CHEST);
			at[0] = afterRebuild(h, te, m, () -> {
				// One log into the grid from the network, then all but two of the rest leave without the terminal
				te.setCraftSlot(0, 0, te.pullStack(key(Items.OAK_LOG), 1).getActualStack());
				c.setItem(1, new ItemStack(Items.OAK_LOG, 2));
				c.setChanged();
				h.assertValueEqual(listed(te, Items.OAK_LOG).getQuantity(), 16L, "the list must be outdated for this test");

				// Shift-click the result: the grid refills from what the network really holds
				m.clicked(0, 0, ClickType.QUICK_MOVE, p);
				h.assertValueEqual(countIn(p.getInventory(), Items.OAK_PLANKS), 12, "planks crafted from 3 logs");
				h.assertValueEqual(inNetwork(h, Items.OAK_LOG) + countIn(te.getCraftingInv(), Items.OAK_LOG), 0, "logs left in chest and grid");
			}, () -> h.assertValueEqual(terminalCount(te, Items.OAK_LOG), 0L, "logs listed the tick after crafting"));
		})
		.thenIdle(32)
		.thenExecute(() -> h.assertTrue(at[0][0] >= 0, "the terminal never rebuilt while the farm ran"))
		.thenSucceed();
	}

	/**
	 * S-a: a take, then in the same tick a sync (a recipe click that moves nothing) that reuses the scan from before
	 * the take: the take must still show on the next tick.
	 */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void syncAfterTakeKeepsTheNextTickRebuild(GameTestHelper h) {
		network(h);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		long[][] at = {null};
		boolean[] checked = {false};
		h.startSequence()
		.thenWaitUntil(() -> ready(h, te))
		.thenExecute(() -> {
			StorageTerminalMenu m = open(player(h), te);
			at[0] = afterRebuild(h, te, m, () -> {
				m.onInteract(listed(te, Items.DIAMOND), SlotAction.PULL_OR_PUSH_STACK, false);
				h.assertValueEqual(m.getCarried().getCount(), 10, "diamonds taken");
				m.syncItemsNow();
			}, () -> {
				h.assertValueEqual(terminalCount(te, Items.DIAMOND), 0L, "the take shows on the next tick");
				checked[0] = true;
			});
		})
		.thenIdle(32)
		.thenExecute(() -> h.assertTrue(at[0][0] >= 0 && checked[0], "the terminal never rebuilt while the farm ran"))
		.thenSucceed();
	}

	/** Recipe book (vanilla placement) and JEI/EMI ("fill") with a log that came in after the last rebuild. */
	private void fillWithNewItems(GameTestHelper h, boolean recipeBook) {
		network(h, true, false, new ItemStack(Items.DIAMOND, 10));
		CraftingTerminalBlockEntity te = h.getBlockEntity(TERMINAL);
		ServerPlayer p = player(h);
		RecipeHolder<?> planks = h.getLevel().getRecipeManager().byKey(ResourceLocation.withDefaultNamespace("oak_planks")).orElseThrow();
		p.getRecipeBook().add(planks);
		long[][] at = {null};
		h.startSequence()
		.thenWaitUntil(() -> ready(h, te))
		.thenExecute(() -> {
			CraftingTerminalMenu m = (CraftingTerminalMenu) open(p, te);
			Container c = container(h, CHEST);
			at[0] = afterRebuild(h, te, m, () -> {
				c.setItem(1, new ItemStack(Items.OAK_LOG, 1));
				c.setChanged();
			}, () -> {
				h.assertValueEqual(terminalCount(te, Items.OAK_LOG), 0L, "the list must be outdated for this test");
				if (recipeBook) {
					m.handlePlacement(false, planks, p);
				} else {
					CompoundTag tag = new CompoundTag();
					tag.putString("fill", "minecraft:oak_planks");
					m.receive(tag);
				}
				h.assertValueEqual(countIn(te.getCraftingInv(), Items.OAK_LOG), 1, "log placed in the grid");
				h.assertValueEqual(inNetwork(h, Items.OAK_LOG) + countIn(p.getInventory(), Items.OAK_LOG), 0, "logs left elsewhere");
			});
		})
		.thenIdle(32)
		.thenExecute(() -> h.assertTrue(at[0][0] >= 0, "the terminal never rebuilt while the farm ran"))
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void recipeBookSeesItemsNewerThanTheList(GameTestHelper h) {
		fillWithNewItems(h, true);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void recipeFillSeesItemsNewerThanTheList(GameTestHelper h) {
		fillWithNewItems(h, false);
	}

	/** A survival player with an empty inventory. */
	private static ServerPlayer player(GameTestHelper h) {
		ServerPlayer p = fakePlayer(h);
		BlockPos abs = h.absolutePos(TERMINAL);
		p.moveTo(abs.getX() + 2.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
		p.getInventory().clearContent();
		return p;
	}

	// ---- loader specific ----

	private static ServerPlayer fakePlayer(GameTestHelper h) {
		return FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "terminal-sync-test"));
	}
}
