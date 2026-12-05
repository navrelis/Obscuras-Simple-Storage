package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.AbstractStorageTerminalBlock;
import com.obscura.storage.block.AbstractStorageTerminalBlock.TerminalPos;
import com.obscura.storage.block.entity.CraftingTerminalBlockEntity;
import com.obscura.storage.inventory.InventorySlot;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.menu.CraftingTerminalMenu;
import com.obscura.storage.util.TerminalSyncManager.SlotAction;

/**
 * Terminal messages from a player who may no longer use the terminal, and crafting when the network fails with an
 * exception. Nothing may get lost, duplicated or crafted for free. Loader independent except for the class header and
 * the fake player (see the bottom).
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class TerminalSafetyGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	private static final BlockPos CHEST = new BlockPos(1, 2, 2);
	private static final BlockPos CONNECTOR = new BlockPos(1, 2, 3);
	private static final BlockPos TERMINAL = new BlockPos(1, 3, 3);

	private static void network(GameTestHelper h, ItemStack... stacks) {
		chest(h, CHEST, stacks);
		h.setBlock(CONNECTOR, Content.connector.get());
		h.setBlock(TERMINAL, Content.craftingTerminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.TERMINAL_POS, TerminalPos.DOWN));
	}

	private static CraftingTerminalMenu open(ServerPlayer p, CraftingTerminalBlockEntity te) {
		CraftingTerminalMenu m = new CraftingTerminalMenu(0, p.getInventory(), te);
		p.containerMenu = m;
		return m;
	}

	/** Items of this kind in the chest, the grid, on the cursor, with the player, dropped and waiting. Not the result slot. */
	private static int total(GameTestHelper h, ServerPlayer p, CraftingTerminalMenu m, Item item) {
		CraftingTerminalBlockEntity te = (CraftingTerminalBlockEntity) m.getTerminal();
		int n = count(h, CHEST, item) + count(te.getCraftingInv(), item) + count(p.getInventory(), item) + dropped(h, item) + waiting(te, item);
		if (m.getCarried().is(item))n += m.getCarried().getCount();
		return n;
	}

	private static int dropped(GameTestHelper h, Item item) {
		int n = 0;
		for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(4, 4, 4))).inflate(5)))
			if (e.getItem().is(item))n += e.getItem().getCount();
		return n;
	}

	/** Items that could not be dropped wait in the terminal, read from what it saves. */
	private static int waiting(CraftingTerminalBlockEntity te, Item item) {
		HolderLookup.Provider reg = te.getLevel().registryAccess();
		int n = 0;
		for (Tag t : te.saveWithoutMetadata(reg).getList("undropped", Tag.TAG_COMPOUND)) {
			ItemStack s = ItemStack.parseOptional(reg, (CompoundTag) t);
			if (s.is(item))n += s.getCount();
		}
		return n;
	}

	// ---- Messages to a terminal the player can't use any more ----

	/** JEI/EMI "fill" after the terminal was broken (by another player, in the same tick) or from too far away. */
	private static void refusedFill(GameTestHelper h, boolean broken) {
		network(h, new ItemStack(Items.OAK_LOG, 10));
		CraftingTerminalBlockEntity te = h.getBlockEntity(TERMINAL);
		ServerPlayer p = player(h);
		CompoundTag fill = new CompoundTag();
		fill.putString("fill", "minecraft:oak_planks");
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.OAK_LOG), 10L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			m.broadcastChanges();// the player's copy of the list, with the logs
			if (broken)h.setBlock(TERMINAL, Blocks.AIR);
			else p.moveTo(p.getX() + 100, p.getY(), p.getZ());
			m.receive(fill);
			h.assertValueEqual(count(te.getCraftingInv(), Items.OAK_LOG), 0, "logs in the grid");
			h.assertValueEqual(count(h, CHEST, Items.OAK_LOG), 10, "logs left in the chest");
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void recipeFillOnARemovedTerminal(GameTestHelper h) {
		refusedFill(h, true);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void recipeFillFromTooFarAway(GameTestHelper h) {
		refusedFill(h, false);
	}

	/** A click message (space-click: the inventory goes into storage) works until the terminal is gone. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void clickMessageOnARemovedTerminal(GameTestHelper h) {
		network(h, new ItemStack(Items.OAK_LOG, 10));
		CraftingTerminalBlockEntity te = h.getBlockEntity(TERMINAL);
		ServerPlayer p = player(h);
		CompoundTag spaceClick = new CompoundTag();
		spaceClick.putByteArray("a", new byte[] {2, (byte) SlotAction.SPACE_CLICK.ordinal()});
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.OAK_LOG), 10L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			p.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 5));
			m.receive(spaceClick);
			h.assertValueEqual(count(h, CHEST, Items.COBBLESTONE), 5, "cobblestone stored while the terminal is there");
			p.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 7));
			h.setBlock(TERMINAL, Blocks.AIR);
			m.receive(spaceClick);
			h.assertValueEqual(count(p.getInventory(), Items.COBBLESTONE), 7, "cobblestone still with the player");
			h.assertValueEqual(count(h, CHEST, Items.COBBLESTONE), 5, "cobblestone in the chest");
		})
		.thenSucceed();
	}

	// ---- Crafting when the network fails ----

	/** A crafting terminal whose network fails with an exception. */
	private static final class FailingTerminal extends CraftingTerminalBlockEntity {
		/** Thrown instead of taking anything. */
		private Throwable onPull;
		/** Thrown instead of inserting anything. */
		private Throwable onPush;
		/** Thrown after everything was inserted. */
		private Throwable afterPush;
		/** The network takes nothing. */
		private boolean full;
		/** What the network gives in addition to the next item, see {@link InventorySlot#orphan}. */
		private List<ItemStack> wrongItems = List.of();

		private FailingTerminal(BlockPos pos, BlockState state) {
			super(pos, state);
		}

		@Override
		public StoredItemStack pullStack(StoredItemStack stack, long max) {
			fail(onPull);
			wrongItems.forEach(InventorySlot::orphan);
			wrongItems = List.of();
			return super.pullStack(stack, max);
		}

		@Override
		public StoredItemStack pushStack(StoredItemStack stack) {
			fail(onPush);
			if (full)return stack;
			StoredItemStack rest = super.pushStack(stack);
			fail(afterPush);
			return rest;
		}
	}

	private static void fail(Throwable t) {
		if (t instanceof Error e)throw e;
		if (t instanceof RuntimeException e)throw e;
	}

	private static FailingTerminal failing(GameTestHelper h) {
		network(h, new ItemStack(Items.OAK_LOG));
		return failingTerminal(h);
	}

	private static FailingTerminal failingTerminal(GameTestHelper h) {
		BlockPos pos = h.absolutePos(TERMINAL);
		FailingTerminal te = new FailingTerminal(pos, h.getLevel().getBlockState(pos));
		h.getLevel().setBlockEntity(te);
		return te;
	}

	private static void grid(CraftingTerminalBlockEntity te, ItemStack stack, int... slots) {
		for (int i : slots)te.getCraftingInv().setItem(i, stack.copy());
	}

	/** Runs a player's action. The packet handling only logs an exception, so the game goes on after it. */
	private static boolean fails(Runnable action) {
		try {
			action.run();
			return false;
		} catch (Throwable e) {
			return true;
		}
	}

	/** Diamonds plus 9 for each diamond block. */
	private static int diamonds(GameTestHelper h, ServerPlayer p, CraftingTerminalMenu m) {
		return total(h, p, m, Items.DIAMOND) + 9 * total(h, p, m, Items.DIAMOND_BLOCK);
	}

	/** 9 diamonds make a block, the refill fails: the player gets the block and all 9 diamonds are used up. */
	private static void blockWithFailingRefill(GameTestHelper h, ClickType click) {
		FailingTerminal te = failing(h);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			grid(te, new ItemStack(Items.DIAMOND), 0, 1, 2, 3, 4, 5, 6, 7, 8);
			h.assertTrue(te.getCraftResult().getItem(0).is(Items.DIAMOND_BLOCK), "result: " + te.getCraftResult().getItem(0));
			te.onPull = new IllegalStateException("test: the network fails");
			fails(() -> m.clicked(0, 0, click, p));
			h.assertValueEqual(total(h, p, m, Items.DIAMOND_BLOCK), 1, "crafted blocks");
			h.assertValueEqual(diamonds(h, p, m), 9, "diamonds, a block counts as 9");
			h.assertTrue(te.getCraftResult().getItem(0).isEmpty(), "result left: " + te.getCraftResult().getItem(0));
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void craftToCursorUsesEveryIngredientWhenTheRefillFails(GameTestHelper h) {
		blockWithFailingRefill(h, ClickType.PICKUP);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void craftAndThrowKeepsTheResultWhenTheRefillFails(GameTestHelper h) {
		blockWithFailingRefill(h, ClickType.THROW);
	}

	/** Shift-click with room for 3 of the 9 diamonds: the other 6 drop, also when the refill fails. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void shiftCraftDropsTheRestWhenTheRefillFails(GameTestHelper h) {
		FailingTerminal te = failing(h);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			for (int i = 0; i < 36; i++)p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
			p.getInventory().setItem(20, new ItemStack(Items.DIAMOND, 61));
			grid(te, new ItemStack(Items.DIAMOND_BLOCK), 4);
			te.onPull = new IllegalStateException("test: the network fails");
			fails(() -> m.clicked(0, 0, ClickType.QUICK_MOVE, p));
			h.assertValueEqual(diamonds(h, p, m), 61 + 9, "diamonds, a block counts as 9");
			h.assertTrue(te.getCraftResult().getItem(0).isEmpty(), "result left: " + te.getCraftResult().getItem(0));
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}

	/** 4 honey bottles make a honey block and leave 4 glass bottles, which the network fails to store. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void craftKeepsRemaindersWhenTheNetworkFails(GameTestHelper h) {
		FailingTerminal te = failing(h);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			grid(te, new ItemStack(Items.HONEY_BOTTLE, 2), 0, 1, 3, 4);
			h.assertTrue(te.getCraftResult().getItem(0).is(Items.HONEY_BLOCK), "result: " + te.getCraftResult().getItem(0));
			te.onPush = new IllegalStateException("test: the network fails");
			fails(() -> m.clicked(0, 0, ClickType.PICKUP, p));
			h.assertValueEqual(total(h, p, m, Items.HONEY_BLOCK), 1, "crafted honey blocks");
			h.assertValueEqual(total(h, p, m, Items.HONEY_BOTTLE), 4, "honey bottles left");
			h.assertValueEqual(total(h, p, m, Items.GLASS_BOTTLE), 4, "glass bottles given back");
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}

	/** Whatever went wrong while crafting (here an Error, which is not caught), the result follows the grid again. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void resultFollowsTheGridAfterAFailedCraft(GameTestHelper h) {
		FailingTerminal te = failing(h);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			grid(te, new ItemStack(Items.DIAMOND_BLOCK), 4);
			te.onPull = new LinkageError("test: the network fails");
			h.assertTrue(fails(() -> m.clicked(0, 0, ClickType.PICKUP, p)), "the craft must fail in this test");
			h.assertTrue(te.getCraftResult().getItem(0).isEmpty(), "result of an empty grid: " + te.getCraftResult().getItem(0));
			grid(te, new ItemStack(Items.DIAMOND_BLOCK), 4);
			h.assertValueEqual(te.getCraftResult().getItem(0).getCount(), 9, "diamonds offered for a block");
			te.getCraftingInv().removeItem(4, 1);
			h.assertTrue(te.getCraftResult().getItem(0).isEmpty(), "result after the block was taken out: " + te.getCraftResult().getItem(0));
		})
		.thenSucceed();
	}

	/** The grid's block went into storage, then the network failed: the 9 diamonds must not be there to take for free. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void noFreeResultAfterAFailedClear(GameTestHelper h) {
		FailingTerminal te = failing(h);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			grid(te, new ItemStack(Items.DIAMOND_BLOCK), 4);
			te.afterPush = new IllegalStateException("test: the network fails");
			h.assertTrue(fails(() -> m.clickMenuButton(p, 0)), "the clear must fail in this test");
			te.afterPush = null;
			fails(() -> m.clicked(0, 0, ClickType.PICKUP, p));
			h.assertValueEqual(diamonds(h, p, m), 9, "diamonds, a block counts as 9");
		})
		.thenSucceed();
	}

	// ---- Crafting when anything else fails ----

	/** One nether star from each filled cell makes 4 sponges, a named star leaves a heavy core. Fails where a test wants it to. */
	private static final class TestRecipe extends CustomRecipe {
		private Throwable onMatches;
		private Throwable onRemaining;
		private int remainingCalls;

		private TestRecipe() {
			super(CraftingBookCategory.MISC);
		}

		@Override
		public boolean matches(CraftingInput input, Level level) {
			fail(onMatches);
			return !input.isEmpty() && input.items().stream().allMatch(s -> s.isEmpty() || s.is(Items.NETHER_STAR));
		}

		@Override
		public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
			return new ItemStack(Items.SPONGE, 4);
		}

		@Override
		public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
			remainingCalls++;
			fail(onRemaining);
			NonNullList<ItemStack> left = super.getRemainingItems(input);
			for (int i = 0; i < left.size(); i++)
				if (input.getItem(i).has(DataComponents.CUSTOM_NAME))left.set(i, new ItemStack(Items.HEAVY_CORE));
			return left;
		}

		@Override
		public boolean canCraftInDimensions(int width, int height) {
			return true;
		}

		@Override
		public RecipeSerializer<?> getSerializer() {
			return RecipeSerializer.SHAPELESS_RECIPE;
		}
	}

	/** A player whose statistics and inventory fail where a test wants it to. */
	private static final class TestPlayer extends FakePlayer {
		private final Inventory inv;
		/** The statistic for a crafted item, part of taking a result. */
		private Throwable onCrafted;
		/** The statistic for a dropped item, after the player's drop. */
		private Throwable onDropped;
		/** {@link Inventory#add}: before, after one item, after all of them. */
		private Throwable beforeAdd, inAdd, afterAdd;
		private Throwable beforeSetItem, afterSetItem, onChanged;
		private int crafted;
		/** A listener for crafted items. */
		private Runnable whenCrafted;

		private TestPlayer(GameTestHelper h) {
			super(h.getLevel(), new GameProfile(UUID.randomUUID(), "terminal-safety"));
			inv = new Inventory(this) {
				@Override
				public boolean add(ItemStack stack) {
					fail(beforeAdd);
					if (inAdd != null) {
						super.add(stack.split(1));
						fail(inAdd);
					}
					boolean r = super.add(stack);
					fail(afterAdd);
					return r;
				}

				@Override
				public void setItem(int slot, ItemStack stack) {
					fail(beforeSetItem);
					super.setItem(slot, stack);
					fail(afterSetItem);
				}

				@Override
				public void setChanged() {
					fail(onChanged);
					super.setChanged();
				}
			};
		}

		@Override
		public Inventory getInventory() {
			return inv == null ? super.getInventory() : inv;
		}

		@Override
		public void awardStat(Stat<?> stat, int amount) {
			if (stat.getType() == Stats.ITEM_CRAFTED) {
				fail(onCrafted);
				crafted += amount;
				if (whenCrafted != null)whenCrafted.run();
			}
			if (stat.getType() == Stats.ITEM_DROPPED)fail(onDropped);
		}
	}

	private static RuntimeException failure() {
		return new IllegalStateException("test: this step fails");
	}

	/** A new terminal (in the place of the old one), player and recipe. The recipe exists only for one action. */
	private static final class Crafter {
		private final GameTestHelper h;
		private final FailingTerminal te;
		private final TestPlayer p;
		private final TestRecipe recipe = new TestRecipe();
		private final CraftingTerminalMenu m;
		private Throwable onBroadcast;

		private Crafter(GameTestHelper h) {
			this.h = h;
			te = failingTerminal(h);
			p = new TestPlayer(h);
			BlockPos abs = h.absolutePos(TERMINAL);
			p.moveTo(abs.getX() + 2.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
			m = new CraftingTerminalMenu(0, p.getInventory(), te) {
				@Override
				public void broadcastChanges() {
					fail(onBroadcast);
					super.broadcastChanges();
				}
			};
			p.containerMenu = m;
		}

		/** Runs the action with {@link #recipe} in the recipe manager. All in one tick, so no other test sees it. */
		private void with(Runnable action) {
			RecipeManager rm = h.getLevel().getRecipeManager();
			List<RecipeHolder<?>> old = List.copyOf(rm.getRecipes());
			List<RecipeHolder<?>> all = new ArrayList<>();
			all.add(new RecipeHolder<>(ResourceLocation.fromNamespaceAndPath("simple_storage_remastered_test", "sponges"), recipe));
			all.addAll(old);
			rm.replaceRecipes(all);
			try {
				action.run();
			} finally {
				rm.replaceRecipes(old);
			}
		}

		/** Stars in the middle cell, the result must be there. */
		private void stars(int count) {
			grid(te, new ItemStack(Items.NETHER_STAR, count), 4);
			h.assertTrue(te.getCraftResult().getItem(0).is(Items.SPONGE), "result: " + te.getCraftResult().getItem(0));
		}

		/** Every slot full, but {@code room} more sponges fit. */
		private void fillInventory(int room) {
			for (int i = 0; i < 36; i++)p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
			if (room > 0)p.getInventory().setItem(20, new ItemStack(Items.SPONGE, 64 - room));
		}

		private int total(Item item) {
			return TerminalSafetyGameTests.total(h, p, m, item);
		}

		/** A star is worth the 4 sponges it makes. */
		private int value() {
			return 4 * total(Items.NETHER_STAR) + total(Items.SPONGE);
		}

		private boolean click(ClickType type) {
			return click(type, 0);
		}

		private boolean click(ClickType type, int button) {
			return fails(() -> m.clicked(0, button, type, p));
		}

		/** Nothing lost or duplicated, also not by what the result slot offers once everything works again. */
		private void assertValue(int value) {
			h.assertValueEqual(value(), value, "stars (4 each) and sponges");
			recipe.onMatches = recipe.onRemaining = null;
			p.onCrafted = p.onDropped = p.beforeAdd = p.inAdd = p.afterAdd = p.beforeSetItem = p.afterSetItem = p.onChanged = null;
			p.whenCrafted = null;
			te.onPull = te.onPush = te.afterPush = onBroadcast = null;
			for (int i = 0; i < 4; i++) {
				click(m.getCarried().isEmpty() ? ClickType.THROW : ClickType.PICKUP);
				h.assertValueEqual(value(), value, "stars (4 each) and sponges after taking the offered result");
			}
		}
	}

	private static final List<ClickType> CLICKS = List.of(ClickType.PICKUP, ClickType.SWAP, ClickType.THROW, ClickType.QUICK_MOVE);

	/** Runs a test with a new {@link Crafter} for a click, number key, Q and shift-click and names each one that fails. */
	private static void eachClick(GameTestHelper h, BiConsumer<Crafter, ClickType> test) {
		List<String> failed = new ArrayList<>();
		for (ClickType click : CLICKS) {
			Crafter c = new Crafter(h);
			try {
				c.with(() -> test.accept(c, click));
			} catch (GameTestAssertException e) {
				failed.add(click + ": " + e.getMessage());
			}
			h.killAllEntitiesOfClass(ItemEntity.class);
		}
		h.assertTrue(failed.isEmpty(), String.join("; ", failed));
	}

	/** Runs the action while item entities can't be added to the world, or ({@code added}) the first one fails right after it was added. */
	private static void withFailingDrops(GameTestHelper h, boolean added, Runnable action) {
		onSpawn(e -> {
			if (!(e instanceof ItemEntity))return;
			if (added) {
				onSpawn(null);
				h.getLevel().addFreshEntity(e);
			}
			throw failure();
		});
		try {
			action.run();
		} finally {
			onSpawn(null);
		}
	}

	// Before the ingredients are taken

	/** A listener fails after the player got the result: the craft is finished all the same. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void craftIsFinishedWhenAListenerFails(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			c.p.onCrafted = failure();
			c.click(click);
			h.assertTrue(c.total(Items.SPONGE) >= 4, "no sponges were crafted");
			c.assertValue(12);
		});
		h.succeed();
	}

	/** A listener changes the grid after the player got the result, and then the recipe fails: the craft is finished. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void craftIsFinishedWhenAListenerChangesTheGridAndTheRecipeFails(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			c.p.whenCrafted = () -> {
				c.te.getCraftingInv().setItem(4, new ItemStack(Items.NETHER_STAR, 4));
				c.recipe.onRemaining = failure();
			};
			c.click(click);
			h.assertTrue(c.total(Items.SPONGE) >= 4, "no sponges were crafted");
			c.assertValue(16);
		});
		h.succeed();
	}

	/** The recipe can't say what stays in the grid: nothing happens, and the next click works. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void nothingIsCraftedWhenTheRecipeFails(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			c.recipe.onRemaining = failure();
			c.click(click);
			h.assertValueEqual(c.total(Items.SPONGE), 0, "sponges");
			h.assertValueEqual(c.total(Items.NETHER_STAR), 3, "stars");
			c.recipe.onRemaining = null;
			c.click(click);
			h.assertTrue(c.total(Items.SPONGE) >= 4, "the next click crafted nothing");
			c.assertValue(12);
		});
		h.succeed();
	}

	private static void failingMove(GameTestHelper h, ClickType click, Consumer<Crafter> arm) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			arm.accept(c);
			int start = c.value();
			c.click(click);
			c.assertValue(start);
		});
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void shiftCraftFailsBeforeTheResultIsInTheInventory(GameTestHelper h) {
		failingMove(h, ClickType.QUICK_MOVE, c -> c.p.beforeSetItem = failure());
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void shiftCraftFailsOnceTheResultIsInTheInventory(GameTestHelper h) {
		failingMove(h, ClickType.QUICK_MOVE, c -> c.p.onChanged = failure());
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void shiftCraftFailsOncePartOfTheResultIsInTheInventory(GameTestHelper h) {
		failingMove(h, ClickType.QUICK_MOVE, c -> {
			c.fillInventory(2);
			c.p.onChanged = failure();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void numberKeyFailsBeforeTheResultIsInTheHotbar(GameTestHelper h) {
		failingMove(h, ClickType.SWAP, c -> c.p.beforeSetItem = failure());
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void numberKeyFailsOnceTheResultIsInTheHotbar(GameTestHelper h) {
		failingMove(h, ClickType.SWAP, c -> c.p.afterSetItem = failure());
	}

	// During the craft

	/** The first of 9 refills fails with an Error: it gets out, but all 9 diamonds are used up for the block. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void craftIsFinishedWhenARefillFailsWithAnError(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			grid(c.te, new ItemStack(Items.DIAMOND), 0, 1, 2, 3, 4, 5, 6, 7, 8);
			c.te.onPull = new LinkageError("test: the network fails");
			h.assertTrue(c.click(click), "the Error must not be hidden");
			h.assertValueEqual(diamonds(h, c.p, c.m), 9, "diamonds, a block counts as 9");
			h.assertValueEqual(c.total(Items.DIAMOND_BLOCK), 1, "crafted blocks");
		});
		h.succeed();
	}

	/** 8 honey bottles make 2 honey blocks and leave 8 glass bottles, the network takes none of them. */
	private static void failingLeftovers(GameTestHelper h, Consumer<Crafter> arm) {
		network(h);
		eachClick(h, (c, click) -> {
			grid(c.te, new ItemStack(Items.HONEY_BOTTLE, 2), 0, 1, 3, 4);
			c.te.full = true;
			arm.accept(c);
			c.click(click);
			int blocks = c.total(Items.HONEY_BLOCK), bottles = c.total(Items.HONEY_BOTTLE), glass = c.total(Items.GLASS_BOTTLE);
			h.assertTrue(blocks >= 1 && 4 * blocks + bottles == 8 && bottles + glass == 8,
					blocks + " honey blocks, " + bottles + " honey bottles and " + glass + " glass bottles");
		});
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void leftoversAreKeptWhenTheInventoryFails(GameTestHelper h) {
		failingLeftovers(h, c -> c.p.beforeAdd = failure());
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void leftoversAreGivenOnceWhenTheInventoryFailsAfterwards(GameTestHelper h) {
		failingLeftovers(h, c -> c.p.afterAdd = failure());
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void leftoversAreKeptWhenTheInventoryFailsWithAnError(GameTestHelper h) {
		failingLeftovers(h, c -> c.p.beforeAdd = new LinkageError("test: the inventory fails"));
	}

	/** Like above with a full inventory, and the glass bottles can't be dropped either. */
	private static void failingLeftoverDrops(GameTestHelper h, boolean added) {
		network(h);
		Crafter c = new Crafter(h);
		c.fillInventory(0);
		grid(c.te, new ItemStack(Items.HONEY_BOTTLE, 2), 0, 1, 3, 4);
		c.te.full = true;
		withFailingDrops(h, added, () -> c.click(ClickType.PICKUP));
		h.assertValueEqual(c.total(Items.HONEY_BLOCK), 1, "honey blocks");
		h.assertValueEqual(c.total(Items.HONEY_BOTTLE), 4, "honey bottles");
		h.assertValueEqual(c.total(Items.GLASS_BOTTLE), 4, "glass bottles");
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void leftoversAreKeptWhenTheyCannotBeDropped(GameTestHelper h) {
		failingLeftoverDrops(h, false);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void leftoversAreDroppedOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		failingLeftoverDrops(h, true);
	}

	/** The network also gave two wrong items, and they can't be dropped: they and the refill must be kept. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void refillIsKeptWhenWrongItemsCannotBeDropped(GameTestHelper h) {
		network(h, new ItemStack(Items.DIAMOND_BLOCK));
		Crafter c = new Crafter(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(c.te, Items.DIAMOND_BLOCK), 1L, "network ready"))
		.thenExecute(() -> {
			grid(c.te, new ItemStack(Items.DIAMOND_BLOCK), 4);
			c.te.wrongItems = List.of(new ItemStack(Items.HEAVY_CORE, 2), new ItemStack(Items.ECHO_SHARD, 3));
			withFailingDrops(h, false, () -> c.click(ClickType.PICKUP));
			h.assertValueEqual(diamonds(h, c.p, c.m), 18, "diamonds, a block counts as 9");
			h.assertValueEqual(c.total(Items.HEAVY_CORE), 2, "heavy cores");
			h.assertValueEqual(c.total(Items.ECHO_SHARD), 3, "echo shards");
		})
		.thenSucceed();
	}

	// After the ingredients were taken

	@GameTest(template = EMPTY_STRUCTURE)
	public void resultIsKeptWhenTheNextResultFails(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			c.recipe.onMatches = failure();
			c.click(click);
			h.assertValueEqual(c.total(Items.SPONGE), 4, "sponges");
			c.assertValue(12);
		});
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void resultIsKeptWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			c.recipe.onMatches = new LinkageError("test: the recipe fails");
			h.assertTrue(c.click(click), "the Error must not be hidden");
			h.assertValueEqual(c.total(Items.SPONGE), 4, "sponges");
			c.assertValue(12);
		});
		h.succeed();
	}

	private static void shiftCraftWithLittleRoom(GameTestHelper h, Throwable onMatches) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.fillInventory(2);
			c.stars(3);
			c.recipe.onMatches = onMatches;
			c.click(ClickType.QUICK_MOVE);
			h.assertValueEqual(c.total(Items.SPONGE), 62 + 4, "sponges");
			c.assertValue(62 + 12);
		});
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void shiftCraftDropsTheRestWhenTheNextResultFails(GameTestHelper h) {
		shiftCraftWithLittleRoom(h, failure());
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void shiftCraftDropsTheRestWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		shiftCraftWithLittleRoom(h, new LinkageError("test: the recipe fails"));
	}

	/** The refill comes from the player's inventory, and sending that change fails. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void resultIsKeptWhenSendingTheInventoryFails(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.te.setModes(0x20);
			c.p.getInventory().setItem(20, new ItemStack(Items.NETHER_STAR));
			c.stars(1);
			c.onBroadcast = failure();
			c.click(click);
			h.assertTrue(c.total(Items.SPONGE) >= 4, "no sponges were crafted");
			c.assertValue(8);
		});
		h.succeed();
	}

	/** Q and Ctrl+Q on the result. */
	private static void throwResult(GameTestHelper h, Consumer<Crafter> throwIt) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			throwIt.accept(c);
			h.assertValueEqual(c.total(Items.SPONGE), 4, "sponges");
			c.assertValue(12);
		});
		h.killAllEntitiesOfClass(ItemEntity.class);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void thrownResultIsKeptWhenItCannotBeDropped(GameTestHelper h) {
		throwResult(h, c -> withFailingDrops(h, false, () -> c.click(ClickType.THROW, 0)));
		throwResult(h, c -> withFailingDrops(h, false, () -> c.click(ClickType.THROW, 1)));
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void thrownResultIsDroppedOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		throwResult(h, c -> withFailingDrops(h, true, () -> c.click(ClickType.THROW, 0)));
		throwResult(h, c -> withFailingDrops(h, true, () -> c.click(ClickType.THROW, 1)));
		h.succeed();
	}

	/** On Fabric this fails after the item is in the world, on NeoForge before it. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void thrownResultIsKeptWhenTheDropStatisticFails(GameTestHelper h) {
		throwResult(h, c -> {
			c.p.onDropped = failure();
			c.click(ClickType.THROW);
		});
		h.succeed();
	}

	private static void shiftCraftWithFailingDrops(GameTestHelper h, boolean added) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.fillInventory(2);
			c.stars(3);
			withFailingDrops(h, added, () -> c.click(ClickType.QUICK_MOVE));
			h.assertValueEqual(c.total(Items.SPONGE), 62 + 4, "sponges");
			c.assertValue(62 + 12);
		});
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void restOfAShiftCraftIsKeptWhenItCannotBeDropped(GameTestHelper h) {
		shiftCraftWithFailingDrops(h, false);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void restOfAShiftCraftIsDroppedOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		shiftCraftWithFailingDrops(h, true);
	}

	// Items that could not be dropped wait in the terminal

	/** They are saved with the terminal and come out later, once. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void waitingItemsAreSavedAndDroppedLater(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(1);
			withFailingDrops(h, false, () -> c.click(ClickType.THROW));
		});
		h.assertValueEqual(waiting(c.te, Items.SPONGE), 4, "waiting sponges");
		CompoundTag saved = c.te.saveWithFullMetadata(h.getLevel().registryAccess());
		FailingTerminal loaded = failingTerminal(h);
		loaded.loadWithComponents(saved, h.getLevel().registryAccess());
		CraftingTerminalMenu m = open(c.p, loaded);
		h.assertValueEqual(total(h, c.p, m, Items.SPONGE), 4, "sponges after loading");
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(waiting(loaded, Items.SPONGE), 0, "waiting sponges"))
		.thenExecute(() -> {
			h.assertValueEqual(dropped(h, Items.SPONGE), 4, "dropped sponges");
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void waitingItemsDropWhenTheTerminalIsBroken(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(1);
			withFailingDrops(h, false, () -> c.click(ClickType.THROW));
		});
		h.setBlock(TERMINAL, Blocks.AIR);
		h.assertValueEqual(dropped(h, Items.SPONGE), 4, "dropped sponges");
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	// Clearing the grid, and other changes of the grid or the recipe

	/** The network takes nothing, so the grid's items go to the player. */
	private static void failingClear(GameTestHelper h, Consumer<Crafter> arm, Consumer<Runnable> run) {
		network(h);
		Crafter c = new Crafter(h);
		c.te.full = true;
		grid(c.te, new ItemStack(Items.SPONGE, 40), 0);
		grid(c.te, new ItemStack(Items.NETHER_STAR, 3), 8);
		arm.accept(c);
		run.accept(() -> fails(() -> c.m.clickMenuButton(c.p, 0)));
		h.assertValueEqual(c.total(Items.SPONGE), 40, "sponges");
		h.assertValueEqual(c.total(Items.NETHER_STAR), 3, "stars");
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearKeepsTheItemsWhenTheInventoryFails(GameTestHelper h) {
		failingClear(h, c -> c.p.beforeAdd = failure(), Runnable::run);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearKeepsTheRestWhenTheInventoryFailsInBetween(GameTestHelper h) {
		failingClear(h, c -> c.p.inAdd = failure(), Runnable::run);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearGivesTheItemsOnceWhenTheInventoryFailsAfterwards(GameTestHelper h) {
		failingClear(h, c -> c.p.afterAdd = failure(), Runnable::run);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearKeepsTheItemsWhenTheyCannotBeDropped(GameTestHelper h) {
		failingClear(h, c -> c.fillInventory(0), r -> withFailingDrops(h, false, r));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearDropsTheItemsOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		failingClear(h, c -> c.fillInventory(0), r -> withFailingDrops(h, true, r));
	}

	/** Runs the action while the recipe fails, then nothing may be lost, duplicated or offered for free. */
	private static void failingUpdate(GameTestHelper h, Consumer<Crafter> before, Consumer<Crafter> action) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			before.accept(c);
			int value = c.value();
			c.recipe.onMatches = failure();
			fails(() -> action.accept(c));
			c.assertValue(value);
		});
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void noFreeResultWhenTheNextResultFailsAfterAClear(GameTestHelper h) {
		failingUpdate(h, c -> c.stars(1), c -> c.m.clickMenuButton(c.p, 0));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void noFreeResultWhenTheRecipeButtonFails(GameTestHelper h) {
		failingUpdate(h, c -> c.stars(1), c -> c.m.clickMenuButton(c.p, 1));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void ingredientTakenByHandIsKeptWhenTheNextResultFails(GameTestHelper h) {
		failingUpdate(h, c -> c.stars(3), c -> c.m.clicked(5, 0, ClickType.PICKUP, c.p));
	}

	/** 4 stars are dragged over two cells. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void draggedIngredientsAreNotDuplicatedWhenTheNextResultFails(GameTestHelper h) {
		failingUpdate(h, c -> {
			c.stars(1);
			c.m.setCarried(new ItemStack(Items.NETHER_STAR, 4));
			c.m.clicked(-999, 0, ClickType.QUICK_CRAFT, c.p);
			c.m.clicked(1, 1, ClickType.QUICK_CRAFT, c.p);
			c.m.clicked(2, 1, ClickType.QUICK_CRAFT, c.p);
		}, c -> c.m.clicked(-999, 2, ClickType.QUICK_CRAFT, c.p));
	}

	// Every change of the grid must be saved, or its old items are there again after a restart

	/** Whether the action marks the terminal's chunk as unsaved. All in one tick, so only the action can do that. */
	private static boolean marksChunk(Crafter c, Runnable action) {
		LevelChunk chunk = c.h.getLevel().getChunkAt(c.te.getBlockPos());
		boolean before = chunk.isUnsaved();
		chunk.setUnsaved(false);
		try {
			action.run();
			return chunk.isUnsaved();
		} finally {
			if (before)chunk.setUnsaved(true);
		}
	}

	/** The action must mark the chunk, the same run without the action must not. */
	private static void assertMarksChunk(Crafter c, Runnable action) {
		c.h.assertFalse(marksChunk(c, () -> {}), "the chunk was marked without the action");
		c.h.assertTrue(marksChunk(c, action), "the chunk was not marked as unsaved");
	}

	private static Error error() {
		return new LinkageError("test: this step fails");
	}

	/** One of 3 stars is used up and nothing is left from it, so no cell is refilled or gets a leftover. */
	private static void craftMarksChunk(GameTestHelper h, Throwable failure) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			c.recipe.onMatches = failure;
			// Control: the recipe stops the same click before anything has changed
			c.recipe.onRemaining = failure();
			h.assertFalse(marksChunk(c, () -> c.click(click)), "the chunk was marked by a click that did nothing");
			c.recipe.onRemaining = null;
			assertMarksChunk(c, () -> c.click(click));
			h.assertValueEqual(count(c.te.getCraftingInv(), Items.NETHER_STAR), 2, "stars in the grid");
			h.assertTrue(c.te.getCraftResult().getItem(0).isEmpty(), "the next result must fail in this test");
		});
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void craftMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		craftMarksChunk(h, failure());
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void craftMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		craftMarksChunk(h, error());
	}

	/** Changes the grid while the next result fails. The network takes nothing, so its chest can't mark the chunk. */
	private static void gridChangeMarksChunk(GameTestHelper h, Throwable failure, Consumer<Crafter> before, Consumer<Crafter> action, int starsInGrid) {
		network(h);
		Crafter c = new Crafter(h);
		c.te.full = true;
		c.with(() -> {
			before.accept(c);
			c.recipe.onMatches = failure;
			assertMarksChunk(c, () -> fails(() -> action.accept(c)));
			h.assertValueEqual(count(c.te.getCraftingInv(), Items.NETHER_STAR), starsInGrid, "stars in the grid");
			h.assertTrue(c.te.getCraftResult().getItem(0).isEmpty(), "the next result must fail in this test");
		});
		h.succeed();
	}

	private static void itemPutInMarksChunk(GameTestHelper h, Throwable failure) {
		gridChangeMarksChunk(h, failure, c -> {
			c.stars(1);
			c.m.setCarried(new ItemStack(Items.NETHER_STAR, 4));
		}, c -> c.m.clicked(1, 0, ClickType.PICKUP, c.p), 5);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void itemPutInMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		itemPutInMarksChunk(h, failure());
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void itemPutInMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		itemPutInMarksChunk(h, error());
	}

	/** A right click takes 2 of 3 stars. */
	private static void itemTakenOutMarksChunk(GameTestHelper h, Throwable failure) {
		gridChangeMarksChunk(h, failure, c -> c.stars(3), c -> c.m.clicked(5, 1, ClickType.PICKUP, c.p), 1);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void itemTakenOutMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		itemTakenOutMarksChunk(h, failure());
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void itemTakenOutMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		itemTakenOutMarksChunk(h, error());
	}

	private static void clearMarksChunk(GameTestHelper h, Throwable failure) {
		gridChangeMarksChunk(h, failure, c -> c.stars(3), c -> c.m.clickMenuButton(c.p, 0), 0);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		clearMarksChunk(h, failure());
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		clearMarksChunk(h, error());
	}

	/** As when its chunk loads: the terminal is read before it has a level, then it is put into the chunk. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void loadingATerminalDoesNotMarkTheChunk(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			HolderLookup.Provider reg = h.getLevel().registryAccess();
			CompoundTag saved = c.te.saveWithFullMetadata(reg);
			h.assertFalse(marksChunk(c, () -> h.getLevel().setBlockEntity(
					BlockEntity.loadStatic(c.te.getBlockPos(), c.te.getBlockState(), saved, reg))), "loading marked the chunk");
			CraftingTerminalBlockEntity loaded = h.getBlockEntity(TERMINAL);
			h.assertTrue(loaded != c.te, "the terminal was not loaded");
			h.assertValueEqual(count(loaded.getCraftingInv(), Items.NETHER_STAR), 3, "stars after loading");
			assertMarksChunk(c, () -> loaded.getCraftingInv().removeItem(4, 1));
		});
		h.succeed();
	}

	/** Whoever loads data into a terminal in the world (/data, /clone, a placed item) marks the chunk afterwards. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void loadingIntoAPlacedTerminalDoesNotMarkTheChunk(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			HolderLookup.Provider reg = h.getLevel().registryAccess();
			CompoundTag saved = c.te.saveWithFullMetadata(reg);
			h.assertFalse(marksChunk(c, () -> c.te.loadWithComponents(saved, reg)), "loading marked the chunk");
			assertMarksChunk(c, () -> c.te.getCraftingInv().removeItem(4, 1));
		});
		h.succeed();
	}

	/** After data could not be loaded, changes of the grid still mark the chunk. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void gridChangesMarkTheChunkAfterAFailedLoad(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			HolderLookup.Provider reg = h.getLevel().registryAccess();
			CompoundTag broken = new CompoundTag() {
				@Override
				public ListTag getList(String key, int type) {
					if (key.equals("CraftingTable"))throw error();
					return super.getList(key, type);
				}
			};
			h.assertTrue(fails(() -> c.te.loadWithComponents(broken, reg)), "the load must fail in this test");
			assertMarksChunk(c, () -> c.te.getCraftingInv().removeItem(4, 1));
		});
		h.succeed();
	}

	/** Every item is loaded although the result update fails, and only changes after that mark the chunk. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void errorInTheUpdateDoesNotStopLoading(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			grid(c.te, new ItemStack(Items.NETHER_STAR), 0);
			HolderLookup.Provider reg = h.getLevel().registryAccess();
			CompoundTag saved = c.te.saveWithFullMetadata(reg);
			FailingTerminal loaded = failingTerminal(h);
			c.recipe.onMatches = error();
			h.assertFalse(marksChunk(c, () -> h.assertFalse(fails(() -> loaded.loadWithComponents(saved, reg)), "the load failed")),
					"loading marked the chunk");
			h.assertTrue(loaded.getCraftResult().getItem(0).isEmpty(), "the result update must fail in this test");
			h.assertValueEqual(loaded.getCraftingInv().getItem(0).getCount(), 1, "stars in the first cell");
			h.assertValueEqual(loaded.getCraftingInv().getItem(4).getCount(), 3, "stars in the middle cell");
			c.recipe.onMatches = null;
			assertMarksChunk(c, () -> loaded.getCraftingInv().removeItem(4, 1));
		});
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void normalCraftsAndGridChangesMarkTheChunk(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.te.full = true;
			assertMarksChunk(c, () -> c.stars(3));
			assertMarksChunk(c, () -> c.click(click));
			assertMarksChunk(c, () -> grid(c.te, new ItemStack(Items.NETHER_STAR, 2), 1));
			assertMarksChunk(c, () -> c.te.getCraftingInv().removeItem(1, 1));
			assertMarksChunk(c, () -> c.m.clickMenuButton(c.p, 0));
		});
		h.succeed();
	}

	// An Error in the result update while a player moves ingredients, for example a mod built for another version

	/**
	 * Moves stars while the next result fails with an Error. Nothing may be lost or duplicated, there is no result, the
	 * chunk is marked, and the next click works. The cells of slots 1 and 5 have 1 and 3 stars, that of slot 9 is empty.
	 */
	private static void moveWithError(GameTestHelper h, Consumer<Crafter> before, Consumer<Crafter> action, int starsInGrid) {
		network(h, new ItemStack(Items.OAK_LOG));
		Crafter c = new Crafter(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(c.te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> c.with(() -> {
			c.stars(3);
			grid(c.te, new ItemStack(Items.NETHER_STAR), 0);
			before.accept(c);
			int value = c.value();
			c.recipe.onMatches = error();
			boolean marked = marksChunk(c, () -> fails(() -> action.accept(c)));
			h.assertValueEqual(c.value(), value, "stars (4 each) and sponges");
			h.assertValueEqual(count(c.te.getCraftingInv(), Items.NETHER_STAR), starsInGrid, "stars in the grid");
			h.assertTrue(c.te.getCraftResult().getItem(0).isEmpty(), "result: " + c.te.getCraftResult().getItem(0));
			h.assertTrue(marked, "the chunk was not marked as unsaved");
			c.recipe.onMatches = null;
			if (c.m.getCarried().isEmpty()) {
				c.m.setCarried(new ItemStack(Items.NETHER_STAR));
				value += 4;
			}
			h.assertFalse(fails(() -> c.m.clicked(9, 0, ClickType.PICKUP, c.p)), "the next click failed");
			h.assertTrue(c.te.getCraftingInv().getItem(8).is(Items.NETHER_STAR), "the next click did nothing");
			h.assertTrue(c.te.getCraftResult().getItem(0).is(Items.SPONGE), "result: " + c.te.getCraftResult().getItem(0));
			h.assertValueEqual(c.value(), value, "stars (4 each) and sponges after the next click");
			h.killAllEntitiesOfClass(ItemEntity.class);
		}))
		.thenSucceed();
	}

	private static ItemStack namedStars(int count) {
		ItemStack s = new ItemStack(Items.NETHER_STAR, count);
		s.set(DataComponents.CUSTOM_NAME, Component.literal("named"));
		return s;
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void clickTakesAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> {}, c -> c.m.clicked(5, 0, ClickType.PICKUP, c.p), 1);
	}

	/** Into the network. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void shiftClickTakesAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> {}, c -> c.m.clicked(5, 0, ClickType.QUICK_MOVE, c.p), 1);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void numberKeyTakesAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> {}, c -> c.m.clicked(5, 0, ClickType.SWAP, c.p), 1);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void qThrowsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> {}, c -> c.m.clicked(5, 0, ClickType.THROW, c.p), 3);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void ctrlQThrowsIngredientsWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> {}, c -> c.m.clicked(5, 1, ClickType.THROW, c.p), 1);
	}

	/** The double click collects the stars of both cells. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void doubleClickTakesIngredientsWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> c.m.setCarried(new ItemStack(Items.NETHER_STAR)), c -> c.m.clicked(9, 0, ClickType.PICKUP_ALL, c.p), 0);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void clickPutsAnIngredientInWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> c.m.setCarried(new ItemStack(Items.NETHER_STAR, 4)), c -> c.m.clicked(2, 0, ClickType.PICKUP, c.p), 8);
	}

	/** Onto the 3 stars that are already there. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void clickAddsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> c.m.setCarried(new ItemStack(Items.NETHER_STAR, 4)), c -> c.m.clicked(5, 0, ClickType.PICKUP, c.p), 8);
	}

	/** 4 stars are dragged over two cells. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void dragPutsIngredientsInWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> {
			c.m.setCarried(new ItemStack(Items.NETHER_STAR, 4));
			c.m.clicked(-999, 0, ClickType.QUICK_CRAFT, c.p);
			c.m.clicked(2, 1, ClickType.QUICK_CRAFT, c.p);
			c.m.clicked(3, 1, ClickType.QUICK_CRAFT, c.p);
		}, c -> c.m.clicked(-999, 2, ClickType.QUICK_CRAFT, c.p), 8);
	}

	/** 2 named stars on the cursor for the 3 stars in the cell. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void clickSwapsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> c.m.setCarried(namedStars(2)), c -> c.m.clicked(5, 0, ClickType.PICKUP, c.p), 3);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void numberKeyPutsAnIngredientInWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> c.p.getInventory().setItem(0, new ItemStack(Items.NETHER_STAR, 4)), c -> c.m.clicked(2, 0, ClickType.SWAP, c.p), 8);
	}

	/** 2 named stars in the hotbar for the 3 stars in the cell. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void numberKeySwapsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> c.p.getInventory().setItem(0, namedStars(2)), c -> c.m.clicked(5, 0, ClickType.SWAP, c.p), 3);
	}

	/** Whoever changes the grid, for example recipe filling, must get to the end. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void errorInTheUpdateStaysInTheGrid(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			c.recipe.onMatches = error();
			h.assertFalse(fails(() -> c.te.setCraftSlot(0, 0, new ItemStack(Items.NETHER_STAR))), "the Error got out when an item was put in");
			h.assertFalse(fails(() -> c.te.getCraftingInv().removeItem(4, 1)), "the Error got out when an item was taken out");
			h.assertTrue(c.te.getCraftResult().getItem(0).isEmpty(), "result: " + c.te.getCraftResult().getItem(0));
		});
		h.succeed();
	}

	// ---- Crafting when nothing fails: must not change ----

	/** Click, number key, Q and shift-click: the recipe is asked and the statistic counted exactly once per craft. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void normalCrafts(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			h.assertFalse(c.click(click), "the click failed");
			int crafts = click == ClickType.QUICK_MOVE ? 3 : 1;
			int sponges = switch (click) {
			case PICKUP -> c.m.getCarried().getCount();
			case SWAP -> c.p.getInventory().getItem(0).getCount();
			case THROW -> dropped(h, Items.SPONGE);
			default -> count(c.p.getInventory(), Items.SPONGE);
			};
			h.assertValueEqual(sponges, 4 * crafts, "sponges in the right place");
			h.assertValueEqual(c.recipe.remainingCalls, crafts, "times the recipe was asked");
			// Vanilla counts what the click asked for: Q asks for one
			h.assertValueEqual(c.p.crafted, click == ClickType.THROW ? 1 : 4 * crafts, "crafted sponges in the statistics");
			h.assertValueEqual(c.te.getCraftResult().getItem(0).getCount(), click == ClickType.QUICK_MOVE ? 0 : 4, "offered sponges");
			c.assertValue(12);
		});
		h.succeed();
	}

	/** A crafting listener changes an ingredient in place (like a mod that damages a tool): what is left follows the changed item. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void normalCraftWithAListenerThatChangesAnIngredient(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(1);
			c.p.whenCrafted = () -> c.te.getCraftingInv().getItem(4).set(DataComponents.CUSTOM_NAME, Component.literal("changed"));
			h.assertFalse(c.click(click), "the click failed");
			h.assertTrue(c.te.getCraftingInv().getItem(4).is(Items.HEAVY_CORE), "left in the grid: " + c.te.getCraftingInv().getItem(4));
			c.assertValue(4);
		});
		h.succeed();
	}

	/** Ctrl+Q throws one result, like Q. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void normalCtrlQ(GameTestHelper h) {
		throwResult(h, c -> {
			h.assertFalse(c.click(ClickType.THROW, 1), "the click failed");
			h.assertValueEqual(dropped(h, Items.SPONGE), 4, "dropped sponges");
		});
		h.succeed();
	}

	/** Clicks that can't take the result change nothing and don't ask the recipe. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void normalClicksWithoutRoom(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			c.fillInventory(0);
			c.click(ClickType.QUICK_MOVE);
			c.click(ClickType.SWAP);
			c.m.setCarried(new ItemStack(Items.DIRT));
			c.click(ClickType.PICKUP);
			c.click(ClickType.THROW);
			c.m.setCarried(new ItemStack(Items.SPONGE, 62));
			c.click(ClickType.PICKUP);
			h.assertValueEqual(c.value(), 62 + 12, "stars (4 each) and sponges");
			h.assertValueEqual(c.recipe.remainingCalls, 0, "times the recipe was asked");
			c.m.setCarried(new ItemStack(Items.SPONGE, 60));
			c.click(ClickType.PICKUP);
			h.assertValueEqual(c.m.getCarried().getCount(), 64, "sponges on the cursor");
			h.assertValueEqual(c.recipe.remainingCalls, 1, "times the recipe was asked after a craft");
			h.assertValueEqual(dropped(h, Items.SPONGE), 0, "dropped sponges");
		});
		h.succeed();
	}

	/** Shift-click with room for 2 of 4 sponges: one craft, the other 2 drop. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void normalShiftCraftWithLittleRoom(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.fillInventory(2);
			c.stars(3);
			h.assertFalse(c.click(ClickType.QUICK_MOVE), "the click failed");
			h.assertValueEqual(count(c.p.getInventory(), Items.SPONGE), 64, "sponges in the inventory");
			h.assertValueEqual(dropped(h, Items.SPONGE), 2, "dropped sponges");
			h.assertValueEqual(c.total(Items.NETHER_STAR), 2, "stars left");
			h.assertValueEqual(c.recipe.remainingCalls, 1, "times the recipe was asked");
			c.assertValue(62 + 12);
		});
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	/**
	 * A cake with one more milk bucket in the network: that cell is refilled and its bucket is stored, the other two
	 * buckets stay in the grid. The sugar comes from the player's inventory.
	 */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void normalCraftWithBucketsAndRefill(GameTestHelper h) {
		network(h, new ItemStack(Items.MILK_BUCKET));
		Crafter c = new Crafter(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(c.te, Items.MILK_BUCKET), 1L, "network ready"))
		.thenExecute(() -> {
			c.te.setModes(0x20);
			c.p.getInventory().setItem(20, new ItemStack(Items.SUGAR));
			grid(c.te, new ItemStack(Items.MILK_BUCKET), 0, 1, 2);
			grid(c.te, new ItemStack(Items.SUGAR), 3, 5);
			grid(c.te, new ItemStack(Items.EGG), 4);
			grid(c.te, new ItemStack(Items.WHEAT), 6, 7, 8);
			h.assertFalse(c.click(ClickType.PICKUP), "the click failed");
			h.assertTrue(c.m.getCarried().is(Items.CAKE), "on the cursor: " + c.m.getCarried());
			Container g = c.te.getCraftingInv();
			h.assertTrue(g.getItem(0).is(Items.MILK_BUCKET) && g.getItem(1).is(Items.BUCKET) && g.getItem(2).is(Items.BUCKET)
					&& g.getItem(3).is(Items.SUGAR) && count(g, Items.SUGAR) == 1 && count(g, Items.WHEAT) == 0 && count(g, Items.EGG) == 0,
					"grid: " + c.te.getCraftingInv().getItems());
			h.assertValueEqual(count(h, CHEST, Items.BUCKET), 1, "stored buckets");
			h.assertValueEqual(count(h, CHEST, Items.MILK_BUCKET), 0, "milk buckets left in the chest");
			h.assertValueEqual(count(c.p.getInventory(), Items.SUGAR), 0, "sugar left in the inventory");
		})
		.thenSucceed();
	}

	/** Recipe viewer and recipe book: the old grid goes into storage, the log comes out. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void normalRecipeFill(GameTestHelper h) {
		network(h, new ItemStack(Items.OAK_LOG, 10));
		Crafter c = new Crafter(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(c.te, Items.OAK_LOG), 10L, "network ready"))
		.thenExecute(() -> {
			c.m.broadcastChanges();
			grid(c.te, new ItemStack(Items.SPONGE, 5), 8);
			CompoundTag fill = new CompoundTag();
			fill.putString("fill", "minecraft:oak_planks");
			c.m.receive(fill);
			h.assertValueEqual(count(c.te.getCraftingInv(), Items.OAK_LOG), 1, "logs in the grid after the recipe viewer");
			h.assertTrue(c.te.getCraftResult().getItem(0).is(Items.OAK_PLANKS), "result: " + c.te.getCraftResult().getItem(0));
			h.assertValueEqual(count(h, CHEST, Items.SPONGE), 5, "stored sponges");
			c.m.clickMenuButton(c.p, 0);
			h.assertValueEqual(count(h, CHEST, Items.OAK_LOG), 10, "logs in the chest after a clear");
			h.assertTrue(c.te.getCraftResult().getItem(0).isEmpty(), "result of an empty grid: " + c.te.getCraftResult().getItem(0));
			RecipeHolder<?> planks = h.getLevel().getRecipeManager().byKey(ResourceLocation.withDefaultNamespace("oak_planks")).orElseThrow();
			c.p.getRecipeBook().add(planks);
			c.m.handlePlacement(false, planks, c.p);
			h.assertValueEqual(count(c.te.getCraftingInv(), Items.OAK_LOG), 1, "logs in the grid after the recipe book");
			h.assertValueEqual(c.total(Items.OAK_LOG), 10, "logs");
			h.assertTrue(c.te.getCraftResult().getItem(0).is(Items.OAK_PLANKS), "result: " + c.te.getCraftResult().getItem(0));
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
		return FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "terminal-safety"));
	}

	private static Consumer<Entity> spawnHook;
	static {
		NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, e -> {
			if (spawnHook != null && !e.getLevel().isClientSide)spawnHook.accept(e.getEntity());
		});
	}

	/** Runs before an entity is added to a world. Null does nothing. */
	private static void onSpawn(Consumer<Entity> hook) {
		spawnHook = hook;
	}
}
