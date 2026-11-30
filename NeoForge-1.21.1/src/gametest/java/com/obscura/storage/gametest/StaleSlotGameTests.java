package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.UUID;
import java.util.function.Predicate;

import com.mojang.authlib.GameProfile;

import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.AbstractStorageTerminalBlock;
import com.obscura.storage.block.AbstractStorageTerminalBlock.TerminalPos;
import com.obscura.storage.block.entity.CraftingTerminalBlockEntity;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.menu.CraftingTerminalMenu;
import com.obscura.storage.menu.StorageTerminalMenu;
import com.obscura.storage.util.TerminalSyncManager.SlotAction;

/**
 * A slot that changed to a different item after the network's last scan (a hopper or a machine swapped it in the
 * same tick, before anything scanned again). Whatever a player takes must be the item they asked for, and the totals
 * of both items (chests, player, cursor, crafting grid, dropped) must not change. Loader independent except for the
 * fake player (see the bottom).
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class StaleSlotGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;
	private static final BlockPos CHEST = new BlockPos(1, 2, 2);
	private static final BlockPos CONNECTOR = new BlockPos(1, 2, 3);
	private static final BlockPos TERMINAL = new BlockPos(1, 3, 3);
	private static final BlockPos SECOND_CHEST = new BlockPos(1, 2, 4);

	private static void network(GameTestHelper h, boolean crafting, ItemStack[] first, ItemStack... second) {
		chest(h, CHEST, first);
		chest(h, SECOND_CHEST, second);
		h.setBlock(CONNECTOR, Content.connector.get());
		if (crafting)h.setBlock(TERMINAL, Content.craftingTerminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.TERMINAL_POS, TerminalPos.DOWN));
		else terminalAbove(h, TERMINAL);
	}

	private static ItemStack[] stacks(ItemStack... s) {
		return s;
	}

	/** The network scans now, as on any tick where something asked; the slot swap after it is not seen yet. */
	private static void scanNow(GameTestHelper h) {
		InventoryConnectorBlockEntity c = h.getBlockEntity(CONNECTOR);
		c.getMergedHandler().tracker().getChangeTracker(h.getLevel());
	}

	private static void swap(GameTestHelper h, BlockPos chest, int slot, ItemStack to) {
		Container c = container(h, chest);
		c.setItem(slot, to);
		c.setChanged();
	}

	private static int in(Container c, Predicate<ItemStack> what) {
		int n = 0;
		for (int i = 0; i < c.getContainerSize(); i++) {
			ItemStack s = c.getItem(i);
			if (!s.isEmpty() && what.test(s))n += s.getCount();
		}
		return n;
	}

	/** Every item matching {@code what}: both chests, the player's inventory, the cursor, the grid and items dropped nearby. */
	private static int total(GameTestHelper h, ServerPlayer p, StorageTerminalMenu m, Predicate<ItemStack> what) {
		int n = in(container(h, CHEST), what) + in(container(h, SECOND_CHEST), what) + in(p.getInventory(), what);
		if (what.test(m.getCarried()))n += m.getCarried().getCount();
		if (h.getBlockEntity(TERMINAL) instanceof CraftingTerminalBlockEntity c)n += in(c.getCraftingInv(), what);
		for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(16)))
			if (what.test(e.getItem()))n += e.getItem().getCount();
		return n;
	}

	private static Predicate<ItemStack> plain(net.minecraft.world.item.Item item) {
		return s -> s.is(item) && s.getComponentsPatch().isEmpty();
	}

	private static StoredItemStack key(net.minecraft.world.item.Item item) {
		return new StoredItemStack(new ItemStack(item));
	}

	private static StorageTerminalMenu open(ServerPlayer p, StorageTerminalBlockEntity te) {
		StorageTerminalMenu m = te instanceof CraftingTerminalBlockEntity c ? new CraftingTerminalMenu(0, p.getInventory(), c) : new StorageTerminalMenu(0, p.getInventory(), te);
		p.containerMenu = m;
		return m;
	}

	/** Checks the totals of both items before and after {@code action}. */
	private static void conserves(GameTestHelper h, ServerPlayer p, StorageTerminalMenu m, Predicate<ItemStack> a, Predicate<ItemStack> b, Runnable action) {
		int a0 = total(h, p, m, a), b0 = total(h, p, m, b);
		action.run();
		h.assertValueEqual(total(h, p, m, a), a0, "total of the requested item");
		h.assertValueEqual(total(h, p, m, b), b0, "total of the item swapped in");
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pullOneOntoCarriedSkipsSwappedSlot(GameTestHelper h) {
		network(h, false, stacks(new ItemStack(Items.DIAMOND, 10)));
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.DIAMOND), 10L, "network ready"))
		.thenExecute(() -> {
			StorageTerminalMenu m = open(p, te);
			m.setCarried(new ItemStack(Items.DIAMOND));
			scanNow(h);
			swap(h, CHEST, 0, new ItemStack(Items.COBBLESTONE, 10));
			conserves(h, p, m, plain(Items.DIAMOND), plain(Items.COBBLESTONE), () -> m.onInteract(key(Items.DIAMOND), SlotAction.PULL_ONE, false));
			h.assertTrue(m.getCarried().is(Items.DIAMOND) && m.getCarried().getCount() == 1, "cursor: " + m.getCarried());
			h.assertValueEqual(count(h, CHEST, Items.COBBLESTONE), 10, "cobblestone left in the chest");
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pullOverSeveralSlotsSkipsSwappedSlot(GameTestHelper h) {
		network(h, false, stacks(new ItemStack(Items.DIAMOND, 5), new ItemStack(Items.DIAMOND, 5)));
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.DIAMOND), 10L, "network ready"))
		.thenExecute(() -> {
			StorageTerminalMenu m = open(p, te);
			scanNow(h);
			swap(h, CHEST, 1, new ItemStack(Items.COBBLESTONE, 5));
			conserves(h, p, m, plain(Items.DIAMOND), plain(Items.COBBLESTONE), () -> m.onInteract(key(Items.DIAMOND), SlotAction.PULL_OR_PUSH_STACK, false));
			h.assertTrue(m.getCarried().is(Items.DIAMOND) && m.getCarried().getCount() == 5, "cursor: " + m.getCarried());
			h.assertValueEqual(count(h, CHEST, Items.COBBLESTONE), 5, "cobblestone left in the chest");
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pullOverSeveralMembersSkipsSwappedSlot(GameTestHelper h) {
		network(h, false, stacks(new ItemStack(Items.DIAMOND, 5)), new ItemStack(Items.DIAMOND, 5));
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.DIAMOND), 10L, "network ready"))
		.thenExecute(() -> {
			StorageTerminalMenu m = open(p, te);
			scanNow(h);
			swap(h, SECOND_CHEST, 0, new ItemStack(Items.COBBLESTONE, 5));
			conserves(h, p, m, plain(Items.DIAMOND), plain(Items.COBBLESTONE), () -> m.onInteract(key(Items.DIAMOND), SlotAction.PULL_OR_PUSH_STACK, false));
			h.assertTrue(m.getCarried().is(Items.DIAMOND) && m.getCarried().getCount() == 5, "cursor: " + m.getCarried());
			h.assertValueEqual(count(h, SECOND_CHEST, Items.COBBLESTONE), 5, "cobblestone left in the second chest");
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void componentsChangedOnTheSameItem(GameTestHelper h) {
		network(h, false, stacks(new ItemStack(Items.DIAMOND, 5)));
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		ServerPlayer p = player(h);
		ItemStack named = new ItemStack(Items.DIAMOND, 5);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("named"));
		Predicate<ItemStack> isNamed = s -> s.is(Items.DIAMOND) && s.has(DataComponents.CUSTOM_NAME);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.DIAMOND), 5L, "network ready"))
		.thenExecute(() -> {
			StorageTerminalMenu m = open(p, te);
			m.setCarried(new ItemStack(Items.DIAMOND));
			scanNow(h);
			swap(h, CHEST, 0, named);
			conserves(h, p, m, plain(Items.DIAMOND), isNamed, () -> m.onInteract(key(Items.DIAMOND), SlotAction.PULL_ONE, false));
			h.assertTrue(plain(Items.DIAMOND).test(m.getCarried()) && m.getCarried().getCount() == 1, "cursor: " + m.getCarried());
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void keepLastUsesTheLiveCount(GameTestHelper h) {
		network(h, false, stacks(new ItemStack(Items.DIAMOND, 5)));
		BlockFilter.getOrCreateFilterAt(h.getLevel(), h.absolutePos(CHEST)).setKeepLast(true);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.DIAMOND), 4L, "network ready, keep-last applied"))
		.thenExecute(() -> {
			StorageTerminalMenu m = open(p, te);
			scanNow(h);
			// One diamond left: keep-last allows none, although the last scan saw 4 to take
			swap(h, CHEST, 0, new ItemStack(Items.DIAMOND, 1));
			swap(h, CHEST, 1, new ItemStack(Items.COBBLESTONE, 3));
			conserves(h, p, m, plain(Items.DIAMOND), plain(Items.COBBLESTONE), () -> m.onInteract(key(Items.DIAMOND), SlotAction.PULL_OR_PUSH_STACK, false));
			h.assertTrue(m.getCarried().isEmpty(), "keep-last: nothing may be taken, cursor: " + m.getCarried());
			h.assertValueEqual(count(h, CHEST, Items.DIAMOND), 1, "the last diamond stays");
		})
		.thenSucceed();
	}

	/** Recipe book, "place all": one log comes from the player, the second would come from a slot that is now cobblestone. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void recipeBookSkipsSwappedSlot(GameTestHelper h) {
		network(h, true, stacks(new ItemStack(Items.OAK_LOG, 1), new ItemStack(Items.DIAMOND, 10)));
		CraftingTerminalBlockEntity te = h.getBlockEntity(TERMINAL);
		ServerPlayer p = player(h);
		RecipeHolder<?> planks = h.getLevel().getRecipeManager().byKey(ResourceLocation.withDefaultNamespace("oak_planks")).orElseThrow();
		p.getRecipeBook().add(planks);
		p.getInventory().add(new ItemStack(Items.OAK_LOG, 1));
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = (CraftingTerminalMenu) open(p, te);
			m.broadcastChanges();// the player's copy of the list, with the log
			scanNow(h);
			swap(h, CHEST, 0, new ItemStack(Items.COBBLESTONE, 1));
			conserves(h, p, m, plain(Items.OAK_LOG), plain(Items.COBBLESTONE), () -> m.handlePlacement(true, planks, p));
			h.assertValueEqual(in(te.getCraftingInv(), s -> !s.is(Items.OAK_LOG)), 0, "only logs may be in the grid");
			h.assertValueEqual(in(te.getCraftingInv(), s -> s.is(Items.OAK_LOG)), 1, "logs in the grid (the player's)");
		})
		.thenSucceed();
	}

	/** JEI/EMI "fill": the log the list shows is cobblestone now. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void recipeFillSkipsSwappedSlot(GameTestHelper h) {
		network(h, true, stacks(new ItemStack(Items.OAK_LOG, 1), new ItemStack(Items.DIAMOND, 10)));
		CraftingTerminalBlockEntity te = h.getBlockEntity(TERMINAL);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = (CraftingTerminalMenu) open(p, te);
			m.broadcastChanges();
			scanNow(h);
			swap(h, CHEST, 0, new ItemStack(Items.COBBLESTONE, 1));
			CompoundTag tag = new CompoundTag();
			tag.putString("fill", "minecraft:oak_planks");
			conserves(h, p, m, plain(Items.OAK_LOG), plain(Items.COBBLESTONE), () -> m.receive(tag));
			h.assertValueEqual(in(te.getCraftingInv(), s -> !s.is(Items.OAK_LOG)), 0, "only logs may be in the grid");
		})
		.thenSucceed();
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
		return FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "stale-slot-test"));
	}
}
