package com.obscura.storage.gametest;

import com.mojang.serialization.Lifecycle;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.core.MappedRegistry;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.resources.RegistryOps;
import net.minecraft.core.Registry;
import net.minecraft.world.item.crafting.RecipeMap;
import java.util.stream.Stream;
import java.util.Optional;
import java.lang.reflect.Field;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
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

import com.mojang.serialization.DynamicOps;
import com.mojang.authlib.GameProfile;

import com.obscura.storage.migration.LegacyData;
import com.obscura.storage.Content;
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
public final class TerminalSafetyChecks {
	private TerminalSafetyChecks() {}

	static final BlockPos CHEST = new BlockPos(1, 2, 2);

	static final BlockPos CONNECTOR = new BlockPos(1, 2, 3);

	static final BlockPos TERMINAL = new BlockPos(1, 3, 3);

	static void network(GameTestHelper h, ItemStack... stacks) {
		chest(h, CHEST, stacks);
		h.setBlock(CONNECTOR, Content.connector.get());
		h.setBlock(TERMINAL, Content.craftingTerminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.TERMINAL_POS, TerminalPos.DOWN));
	}

	static CraftingTerminalMenu open(ServerPlayer p, CraftingTerminalBlockEntity te) {
		CraftingTerminalMenu m = new CraftingTerminalMenu(0, p.getInventory(), te);
		p.containerMenu = m;
		return m;
	}

	/** Items of this kind in the chest, the grid, on the cursor, with the player, dropped and waiting. Not the result slot. */
	static int total(GameTestHelper h, ServerPlayer p, CraftingTerminalMenu m, Item item) {
		CraftingTerminalBlockEntity te = (CraftingTerminalBlockEntity) m.getTerminal();
		int n = count(h, CHEST, item) + count(te.getCraftingInv(), item) + count(p.getInventory(), item) + dropped(h, item) + waiting(te, item);
		if (m.getCarried().is(item))n += m.getCarried().getCount();
		return n;
	}

	static int dropped(GameTestHelper h, Item item) {
		int n = 0;
		for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(4, 4, 4))).inflate(5)))
			if (e.getItem().is(item))n += e.getItem().getCount();
		return n;
	}

	/** Items that could not be dropped wait in the terminal, read from what it saves. */
	static int waiting(CraftingTerminalBlockEntity te, Item item) {
		HolderLookup.Provider reg = te.getLevel().registryAccess();
		int n = 0;
		for (Tag t : te.saveWithoutMetadata(reg).getListOrEmpty("undropped")) {
			ItemStack s = LegacyData.parseStack(reg, (CompoundTag) t);
			if (s.is(item))n += s.getCount();
		}
		return n;
	}

	// ---- Messages to a terminal the player can't use any more ----

	/** JEI/EMI "fill" after the terminal was broken (by another player, in the same tick) or from too far away. */
	static void refusedFill(GameTestHelper h, boolean broken) {
		network(h, new ItemStack(Items.OAK_LOG, 10));
		CraftingTerminalBlockEntity te = blockEntity(h, TERMINAL);
		ServerPlayer p = player(h);
		CompoundTag fill = new CompoundTag();
		fill.putString("fill", "minecraft:oak_planks");
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.OAK_LOG), 10L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			m.broadcastChanges();// the player's copy of the list, with the logs
			if (broken)h.setBlock(TERMINAL, Blocks.AIR);
			else p.snapTo(p.getX() + 100, p.getY(), p.getZ());
			m.receive(fill);
			assertValueEqual(h, count(te.getCraftingInv(), Items.OAK_LOG), 0, "logs in the grid");
			assertValueEqual(h, count(h, CHEST, Items.OAK_LOG), 10, "logs left in the chest");
		})
		.thenSucceed();
	}

	public static void recipeFillOnARemovedTerminal(GameTestHelper h) {
		refusedFill(h, true);
	}

	public static void recipeFillFromTooFarAway(GameTestHelper h) {
		refusedFill(h, false);
	}

	/** A click message (space-click: the inventory goes into storage) works until the terminal is gone. */
	public static void clickMessageOnARemovedTerminal(GameTestHelper h) {
		network(h, new ItemStack(Items.OAK_LOG, 10));
		CraftingTerminalBlockEntity te = blockEntity(h, TERMINAL);
		ServerPlayer p = player(h);
		CompoundTag spaceClick = new CompoundTag();
		spaceClick.putByteArray("a", new byte[] {2, (byte) SlotAction.SPACE_CLICK.ordinal()});
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.OAK_LOG), 10L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			p.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 5));
			m.receive(spaceClick);
			assertValueEqual(h, count(h, CHEST, Items.COBBLESTONE), 5, "cobblestone stored while the terminal is there");
			p.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 7));
			h.setBlock(TERMINAL, Blocks.AIR);
			m.receive(spaceClick);
			assertValueEqual(h, count(p.getInventory(), Items.COBBLESTONE), 7, "cobblestone still with the player");
			assertValueEqual(h, count(h, CHEST, Items.COBBLESTONE), 5, "cobblestone in the chest");
		})
		.thenSucceed();
	}

	// ---- Crafting when the network fails ----

	/** A crafting terminal whose network fails with an exception. */
	static final class FailingTerminal extends CraftingTerminalBlockEntity {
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

	static void fail(Throwable t) {
		if (t instanceof Error e)throw e;
		if (t instanceof RuntimeException e)throw e;
	}

	static FailingTerminal failing(GameTestHelper h) {
		network(h, new ItemStack(Items.OAK_LOG));
		return failingTerminal(h);
	}

	static FailingTerminal failingTerminal(GameTestHelper h) {
		BlockPos pos = h.absolutePos(TERMINAL);
		FailingTerminal te = new FailingTerminal(pos, h.getLevel().getBlockState(pos));
		h.getLevel().setBlockEntity(te);
		return te;
	}

	static void grid(CraftingTerminalBlockEntity te, ItemStack stack, int... slots) {
		for (int i : slots)te.getCraftingInv().setItem(i, stack.copy());
	}

	/** Runs a player's action. The packet handling only logs an exception, so the game goes on after it. */
	static boolean fails(Runnable action) {
		try {
			action.run();
			return false;
		} catch (Throwable e) {
			return true;
		}
	}

	/** Diamonds plus 9 for each diamond block. */
	static int diamonds(GameTestHelper h, ServerPlayer p, CraftingTerminalMenu m) {
		return total(h, p, m, Items.DIAMOND) + 9 * total(h, p, m, Items.DIAMOND_BLOCK);
	}

	/** 9 diamonds make a block, the refill fails: the player gets the block and all 9 diamonds are used up. */
	static void blockWithFailingRefill(GameTestHelper h, ContainerInput click) {
		FailingTerminal te = failing(h);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			grid(te, new ItemStack(Items.DIAMOND), 0, 1, 2, 3, 4, 5, 6, 7, 8);
			assertTrue(h, te.getCraftResult().getItem(0).is(Items.DIAMOND_BLOCK), "result: " + te.getCraftResult().getItem(0));
			te.onPull = new IllegalStateException("test: the network fails");
			fails(() -> m.clicked(0, 0, click, p));
			assertValueEqual(h, total(h, p, m, Items.DIAMOND_BLOCK), 1, "crafted blocks");
			assertValueEqual(h, diamonds(h, p, m), 9, "diamonds, a block counts as 9");
			assertTrue(h, te.getCraftResult().getItem(0).isEmpty(), "result left: " + te.getCraftResult().getItem(0));
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}

	public static void craftToCursorUsesEveryIngredientWhenTheRefillFails(GameTestHelper h) {
		blockWithFailingRefill(h, ContainerInput.PICKUP);
	}

	public static void craftAndThrowKeepsTheResultWhenTheRefillFails(GameTestHelper h) {
		blockWithFailingRefill(h, ContainerInput.THROW);
	}

	/** Shift-click with room for 3 of the 9 diamonds: the other 6 drop, also when the refill fails. */
	public static void shiftCraftDropsTheRestWhenTheRefillFails(GameTestHelper h) {
		FailingTerminal te = failing(h);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			for (int i = 0; i < 36; i++)p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
			p.getInventory().setItem(20, new ItemStack(Items.DIAMOND, 61));
			grid(te, new ItemStack(Items.DIAMOND_BLOCK), 4);
			te.onPull = new IllegalStateException("test: the network fails");
			fails(() -> m.clicked(0, 0, ContainerInput.QUICK_MOVE, p));
			assertValueEqual(h, diamonds(h, p, m), 61 + 9, "diamonds, a block counts as 9");
			assertTrue(h, te.getCraftResult().getItem(0).isEmpty(), "result left: " + te.getCraftResult().getItem(0));
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}

	/** 4 honey bottles make a honey block and leave 4 glass bottles, which the network fails to store. */
	public static void craftKeepsRemaindersWhenTheNetworkFails(GameTestHelper h) {
		FailingTerminal te = failing(h);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			grid(te, new ItemStack(Items.HONEY_BOTTLE, 2), 0, 1, 3, 4);
			assertTrue(h, te.getCraftResult().getItem(0).is(Items.HONEY_BLOCK), "result: " + te.getCraftResult().getItem(0));
			te.onPush = new IllegalStateException("test: the network fails");
			fails(() -> m.clicked(0, 0, ContainerInput.PICKUP, p));
			assertValueEqual(h, total(h, p, m, Items.HONEY_BLOCK), 1, "crafted honey blocks");
			assertValueEqual(h, total(h, p, m, Items.HONEY_BOTTLE), 4, "honey bottles left");
			assertValueEqual(h, total(h, p, m, Items.GLASS_BOTTLE), 4, "glass bottles given back");
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}

	/** Whatever went wrong while crafting (here an Error, which is not caught), the result follows the grid again. */
	public static void resultFollowsTheGridAfterAFailedCraft(GameTestHelper h) {
		FailingTerminal te = failing(h);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			grid(te, new ItemStack(Items.DIAMOND_BLOCK), 4);
			te.onPull = new LinkageError("test: the network fails");
			assertTrue(h, fails(() -> m.clicked(0, 0, ContainerInput.PICKUP, p)), "the craft must fail in this test");
			assertTrue(h, te.getCraftResult().getItem(0).isEmpty(), "result of an empty grid: " + te.getCraftResult().getItem(0));
			grid(te, new ItemStack(Items.DIAMOND_BLOCK), 4);
			assertValueEqual(h, te.getCraftResult().getItem(0).getCount(), 9, "diamonds offered for a block");
			te.getCraftingInv().removeItem(4, 1);
			assertTrue(h, te.getCraftResult().getItem(0).isEmpty(), "result after the block was taken out: " + te.getCraftResult().getItem(0));
		})
		.thenSucceed();
	}

	/** The grid's block went into storage, then the network failed: the 9 diamonds must not be there to take for free. */
	public static void noFreeResultAfterAFailedClear(GameTestHelper h) {
		FailingTerminal te = failing(h);
		ServerPlayer p = player(h);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> {
			CraftingTerminalMenu m = open(p, te);
			grid(te, new ItemStack(Items.DIAMOND_BLOCK), 4);
			te.afterPush = new IllegalStateException("test: the network fails");
			assertTrue(h, fails(() -> m.clickMenuButton(p, 0)), "the clear must fail in this test");
			te.afterPush = null;
			fails(() -> m.clicked(0, 0, ContainerInput.PICKUP, p));
			assertValueEqual(h, diamonds(h, p, m), 9, "diamonds, a block counts as 9");
		})
		.thenSucceed();
	}

	// ---- Crafting when anything else fails ----

	/** One nether star from each filled cell makes 4 sponges, a named star leaves a heavy core. Fails where a test wants it to. */
	static final class TestRecipe extends CustomRecipe {
		private Throwable onMatches;
		private Throwable onRemaining;
		private int remainingCalls;

		private TestRecipe() {
			super();
		}

		@Override
		public boolean matches(CraftingInput input, Level level) {
			fail(onMatches);
			return !input.isEmpty() && input.items().stream().allMatch(s -> s.isEmpty() || s.is(Items.NETHER_STAR));
		}

		@Override
		public ItemStack assemble(CraftingInput input) {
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
		public RecipeSerializer<? extends CustomRecipe> getSerializer() {
			return RepairItemRecipe.SERIALIZER;
		}
	}

	/** A player whose statistics and inventory fail where a test wants it to. */
	static final class TestPlayer extends GameTestUtil.TestServerPlayer {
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
			inv = new Inventory(this, equipment) {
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

	static RuntimeException failure() {
		return new IllegalStateException("test: this step fails");
	}

	/** A new terminal (in the place of the old one), player and recipe. The recipe exists only for one action. */
	static final class Crafter {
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
			p.snapTo(abs.getX() + 2.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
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
			RecipeManager rm = h.getLevel().recipeAccess();
			List<RecipeHolder<?>> old = List.copyOf(rm.getRecipes());
			List<RecipeHolder<?>> all = new ArrayList<>();
			all.add(new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("simple_storage_remastered_test", "sponges")), recipe));
			all.addAll(old);
			RecipeMap before = swapRecipes(rm, RecipeMap.create(registryOf(all)));
			try {
				action.run();
			} finally {
				swapRecipes(rm, before);
			}
		}

		/** The recipes as the registry a recipe map is built from. */
		private static Registry<Recipe<?>> registryOf(List<RecipeHolder<?>> recipes) {
			MappedRegistry<Recipe<?>> registry = new MappedRegistry<>(Registries.RECIPE, Lifecycle.stable());
			for (RecipeHolder<?> r : recipes)Registry.register(registry, r.id(), r.value());
			return registry.freeze();
		}

		/** Puts other recipes into the manager (vanilla has no replaceRecipes since 1.21.2), returns the ones it had. */
		private static RecipeMap swapRecipes(RecipeManager rm, RecipeMap recipes) {
			try {
				for (Field f : RecipeManager.class.getDeclaredFields()) {
					if (f.getType() != RecipeMap.class)continue;
					f.setAccessible(true);
					RecipeMap old = (RecipeMap) f.get(rm);
					f.set(rm, recipes);
					return old;
				}
				throw new AssertionError("no recipe map in the recipe manager");
			} catch (IllegalAccessException e) {
				throw new AssertionError(e);
			}
		}

		/** Stars in the middle cell, the result must be there. */
		private void stars(int count) {
			grid(te, new ItemStack(Items.NETHER_STAR, count), 4);
			assertTrue(h, te.getCraftResult().getItem(0).is(Items.SPONGE), "result: " + te.getCraftResult().getItem(0));
		}

		/** Every slot full, but {@code room} more sponges fit. */
		private void fillInventory(int room) {
			for (int i = 0; i < 36; i++)p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
			if (room > 0)p.getInventory().setItem(20, new ItemStack(Items.SPONGE, 64 - room));
		}

		private int total(Item item) {
			return TerminalSafetyChecks.total(h, p, m, item);
		}

		/** A star is worth the 4 sponges it makes. */
		private int value() {
			return 4 * total(Items.NETHER_STAR) + total(Items.SPONGE);
		}

		private boolean click(ContainerInput type) {
			return click(type, 0);
		}

		private boolean click(ContainerInput type, int button) {
			return fails(() -> m.clicked(0, button, type, p));
		}

		/** Nothing lost or duplicated, also not by what the result slot offers once everything works again. */
		private void assertValue(int value) {
			assertValueEqual(h, value(), value, "stars (4 each) and sponges");
			recipe.onMatches = recipe.onRemaining = null;
			p.onCrafted = p.onDropped = p.beforeAdd = p.inAdd = p.afterAdd = p.beforeSetItem = p.afterSetItem = p.onChanged = null;
			p.whenCrafted = null;
			te.onPull = te.onPush = te.afterPush = onBroadcast = null;
			for (int i = 0; i < 4; i++) {
				click(m.getCarried().isEmpty() ? ContainerInput.THROW : ContainerInput.PICKUP);
				assertValueEqual(h, value(), value, "stars (4 each) and sponges after taking the offered result");
			}
		}
	}

	static final List<ContainerInput> CLICKS = List.of(ContainerInput.PICKUP, ContainerInput.SWAP, ContainerInput.THROW, ContainerInput.QUICK_MOVE);

	/** Runs a test with a new {@link Crafter} for a click, number key, Q and shift-click and names each one that fails. */
	static void eachClick(GameTestHelper h, BiConsumer<Crafter, ContainerInput> test) {
		List<String> failed = new ArrayList<>();
		for (ContainerInput click : CLICKS) {
			Crafter c = new Crafter(h);
			try {
				c.with(() -> test.accept(c, click));
			} catch (GameTestAssertException e) {
				failed.add(click + ": " + e.getMessage());
			}
			h.killAllEntitiesOfClass(ItemEntity.class);
		}
		assertTrue(h, failed.isEmpty(), String.join("; ", failed));
	}

	/** Runs the action while item entities can't be added to the world, or ({@code added}) the first one fails right after it was added. */
	static void withFailingDrops(GameTestHelper h, boolean added, Runnable action) {
		GameTestUtil.onSpawn(e -> {
			if (!(e instanceof ItemEntity))return;
			if (added) {
				GameTestUtil.onSpawn(null);
				h.getLevel().addFreshEntity(e);
			}
			throw failure();
		});
		try {
			action.run();
		} finally {
			GameTestUtil.onSpawn(null);
		}
	}

	// Before the ingredients are taken

	/** A listener fails after the player got the result: the craft is finished all the same. */
	public static void craftIsFinishedWhenAListenerFails(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			c.p.onCrafted = failure();
			c.click(click);
			assertTrue(h, c.total(Items.SPONGE) >= 4, "no sponges were crafted");
			c.assertValue(12);
		});
		h.succeed();
	}

	/** A listener changes the grid after the player got the result, and then the recipe fails: the craft is finished. */
	public static void craftIsFinishedWhenAListenerChangesTheGridAndTheRecipeFails(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			c.p.whenCrafted = () -> {
				c.te.getCraftingInv().setItem(4, new ItemStack(Items.NETHER_STAR, 4));
				c.recipe.onRemaining = failure();
			};
			c.click(click);
			assertTrue(h, c.total(Items.SPONGE) >= 4, "no sponges were crafted");
			c.assertValue(16);
		});
		h.succeed();
	}

	/** The recipe can't say what stays in the grid: nothing happens, and the next click works. */
	public static void nothingIsCraftedWhenTheRecipeFails(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			c.recipe.onRemaining = failure();
			c.click(click);
			assertValueEqual(h, c.total(Items.SPONGE), 0, "sponges");
			assertValueEqual(h, c.total(Items.NETHER_STAR), 3, "stars");
			c.recipe.onRemaining = null;
			c.click(click);
			assertTrue(h, c.total(Items.SPONGE) >= 4, "the next click crafted nothing");
			c.assertValue(12);
		});
		h.succeed();
	}

	static void failingMove(GameTestHelper h, ContainerInput click, Consumer<Crafter> arm) {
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

	public static void shiftCraftFailsBeforeTheResultIsInTheInventory(GameTestHelper h) {
		failingMove(h, ContainerInput.QUICK_MOVE, c -> c.p.beforeSetItem = failure());
	}

	public static void shiftCraftFailsOnceTheResultIsInTheInventory(GameTestHelper h) {
		failingMove(h, ContainerInput.QUICK_MOVE, c -> c.p.onChanged = failure());
	}

	public static void shiftCraftFailsOncePartOfTheResultIsInTheInventory(GameTestHelper h) {
		failingMove(h, ContainerInput.QUICK_MOVE, c -> {
			c.fillInventory(2);
			c.p.onChanged = failure();
		});
	}

	public static void numberKeyFailsBeforeTheResultIsInTheHotbar(GameTestHelper h) {
		failingMove(h, ContainerInput.SWAP, c -> c.p.beforeSetItem = failure());
	}

	public static void numberKeyFailsOnceTheResultIsInTheHotbar(GameTestHelper h) {
		failingMove(h, ContainerInput.SWAP, c -> c.p.afterSetItem = failure());
	}

	// During the craft

	/** The first of 9 refills fails with an Error: it gets out, but all 9 diamonds are used up for the block. */
	public static void craftIsFinishedWhenARefillFailsWithAnError(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			grid(c.te, new ItemStack(Items.DIAMOND), 0, 1, 2, 3, 4, 5, 6, 7, 8);
			c.te.onPull = new LinkageError("test: the network fails");
			assertTrue(h, c.click(click), "the Error must not be hidden");
			assertValueEqual(h, diamonds(h, c.p, c.m), 9, "diamonds, a block counts as 9");
			assertValueEqual(h, c.total(Items.DIAMOND_BLOCK), 1, "crafted blocks");
		});
		h.succeed();
	}

	/** 8 honey bottles make 2 honey blocks and leave 8 glass bottles, the network takes none of them. */
	static void failingLeftovers(GameTestHelper h, Consumer<Crafter> arm) {
		network(h);
		eachClick(h, (c, click) -> {
			grid(c.te, new ItemStack(Items.HONEY_BOTTLE, 2), 0, 1, 3, 4);
			c.te.full = true;
			arm.accept(c);
			c.click(click);
			int blocks = c.total(Items.HONEY_BLOCK), bottles = c.total(Items.HONEY_BOTTLE), glass = c.total(Items.GLASS_BOTTLE);
			assertTrue(h, blocks >= 1 && 4 * blocks + bottles == 8 && bottles + glass == 8,
					blocks + " honey blocks, " + bottles + " honey bottles and " + glass + " glass bottles");
		});
		h.succeed();
	}

	public static void leftoversAreKeptWhenTheInventoryFails(GameTestHelper h) {
		failingLeftovers(h, c -> c.p.beforeAdd = failure());
	}

	public static void leftoversAreGivenOnceWhenTheInventoryFailsAfterwards(GameTestHelper h) {
		failingLeftovers(h, c -> c.p.afterAdd = failure());
	}

	public static void leftoversAreKeptWhenTheInventoryFailsWithAnError(GameTestHelper h) {
		failingLeftovers(h, c -> c.p.beforeAdd = new LinkageError("test: the inventory fails"));
	}

	/** Like above with a full inventory, and the glass bottles can't be dropped either. */
	static void failingLeftoverDrops(GameTestHelper h, boolean added) {
		network(h);
		Crafter c = new Crafter(h);
		c.fillInventory(0);
		grid(c.te, new ItemStack(Items.HONEY_BOTTLE, 2), 0, 1, 3, 4);
		c.te.full = true;
		withFailingDrops(h, added, () -> c.click(ContainerInput.PICKUP));
		assertValueEqual(h, c.total(Items.HONEY_BLOCK), 1, "honey blocks");
		assertValueEqual(h, c.total(Items.HONEY_BOTTLE), 4, "honey bottles");
		assertValueEqual(h, c.total(Items.GLASS_BOTTLE), 4, "glass bottles");
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	public static void leftoversAreKeptWhenTheyCannotBeDropped(GameTestHelper h) {
		failingLeftoverDrops(h, false);
	}

	public static void leftoversAreDroppedOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		failingLeftoverDrops(h, true);
	}

	/** The network also gave two wrong items, and they can't be dropped: they and the refill must be kept. */
	public static void refillIsKeptWhenWrongItemsCannotBeDropped(GameTestHelper h) {
		network(h, new ItemStack(Items.DIAMOND_BLOCK));
		Crafter c = new Crafter(h);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(c.te, Items.DIAMOND_BLOCK), 1L, "network ready"))
		.thenExecute(() -> {
			grid(c.te, new ItemStack(Items.DIAMOND_BLOCK), 4);
			c.te.wrongItems = List.of(new ItemStack(Items.HEAVY_CORE, 2), new ItemStack(Items.ECHO_SHARD, 3));
			withFailingDrops(h, false, () -> c.click(ContainerInput.PICKUP));
			assertValueEqual(h, diamonds(h, c.p, c.m), 18, "diamonds, a block counts as 9");
			assertValueEqual(h, c.total(Items.HEAVY_CORE), 2, "heavy cores");
			assertValueEqual(h, c.total(Items.ECHO_SHARD), 3, "echo shards");
		})
		.thenSucceed();
	}

	// After the ingredients were taken

	public static void resultIsKeptWhenTheNextResultFails(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			c.recipe.onMatches = failure();
			c.click(click);
			assertValueEqual(h, c.total(Items.SPONGE), 4, "sponges");
			c.assertValue(12);
		});
		h.succeed();
	}

	public static void resultIsKeptWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			c.recipe.onMatches = new LinkageError("test: the recipe fails");
			assertTrue(h, c.click(click), "the Error must not be hidden");
			assertValueEqual(h, c.total(Items.SPONGE), 4, "sponges");
			c.assertValue(12);
		});
		h.succeed();
	}

	static void shiftCraftWithLittleRoom(GameTestHelper h, Throwable onMatches) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.fillInventory(2);
			c.stars(3);
			c.recipe.onMatches = onMatches;
			c.click(ContainerInput.QUICK_MOVE);
			assertValueEqual(h, c.total(Items.SPONGE), 62 + 4, "sponges");
			c.assertValue(62 + 12);
		});
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	public static void shiftCraftDropsTheRestWhenTheNextResultFails(GameTestHelper h) {
		shiftCraftWithLittleRoom(h, failure());
	}

	public static void shiftCraftDropsTheRestWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		shiftCraftWithLittleRoom(h, new LinkageError("test: the recipe fails"));
	}

	/** The refill comes from the player's inventory, and sending that change fails. */
	public static void resultIsKeptWhenSendingTheInventoryFails(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.te.setModes(0x20);
			c.p.getInventory().setItem(20, new ItemStack(Items.NETHER_STAR));
			c.stars(1);
			c.onBroadcast = failure();
			c.click(click);
			assertTrue(h, c.total(Items.SPONGE) >= 4, "no sponges were crafted");
			c.assertValue(8);
		});
		h.succeed();
	}

	/** Q and Ctrl+Q on the result. */
	static void throwResult(GameTestHelper h, Consumer<Crafter> throwIt) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			throwIt.accept(c);
			assertValueEqual(h, c.total(Items.SPONGE), 4, "sponges");
			c.assertValue(12);
		});
		h.killAllEntitiesOfClass(ItemEntity.class);
	}

	public static void thrownResultIsKeptWhenItCannotBeDropped(GameTestHelper h) {
		throwResult(h, c -> withFailingDrops(h, false, () -> c.click(ContainerInput.THROW, 0)));
		throwResult(h, c -> withFailingDrops(h, false, () -> c.click(ContainerInput.THROW, 1)));
		h.succeed();
	}

	public static void thrownResultIsDroppedOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		throwResult(h, c -> withFailingDrops(h, true, () -> c.click(ContainerInput.THROW, 0)));
		throwResult(h, c -> withFailingDrops(h, true, () -> c.click(ContainerInput.THROW, 1)));
		h.succeed();
	}

	/** On Fabric this fails after the item is in the world, on NeoForge before it. */
	public static void thrownResultIsKeptWhenTheDropStatisticFails(GameTestHelper h) {
		throwResult(h, c -> {
			c.p.onDropped = failure();
			c.click(ContainerInput.THROW);
		});
		h.succeed();
	}

	static void shiftCraftWithFailingDrops(GameTestHelper h, boolean added) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.fillInventory(2);
			c.stars(3);
			withFailingDrops(h, added, () -> c.click(ContainerInput.QUICK_MOVE));
			assertValueEqual(h, c.total(Items.SPONGE), 62 + 4, "sponges");
			c.assertValue(62 + 12);
		});
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	public static void restOfAShiftCraftIsKeptWhenItCannotBeDropped(GameTestHelper h) {
		shiftCraftWithFailingDrops(h, false);
	}

	public static void restOfAShiftCraftIsDroppedOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		shiftCraftWithFailingDrops(h, true);
	}

	// Items that could not be dropped wait in the terminal

	/** They are saved with the terminal and come out later, once. */
	public static void waitingItemsAreSavedAndDroppedLater(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(1);
			withFailingDrops(h, false, () -> c.click(ContainerInput.THROW));
		});
		assertValueEqual(h, waiting(c.te, Items.SPONGE), 4, "waiting sponges");
		CompoundTag saved = c.te.saveWithFullMetadata(h.getLevel().registryAccess());
		FailingTerminal loaded = failingTerminal(h);
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), saved));
		CraftingTerminalMenu m = open(c.p, loaded);
		assertValueEqual(h, total(h, c.p, m, Items.SPONGE), 4, "sponges after loading");
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, waiting(loaded, Items.SPONGE), 0, "waiting sponges"))
		.thenExecute(() -> {
			assertValueEqual(h, dropped(h, Items.SPONGE), 4, "dropped sponges");
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}

	public static void waitingItemsDropWhenTheTerminalIsBroken(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(1);
			withFailingDrops(h, false, () -> c.click(ContainerInput.THROW));
		});
		h.setBlock(TERMINAL, Blocks.AIR);
		assertValueEqual(h, dropped(h, Items.SPONGE), 4, "dropped sponges");
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	// Clearing the grid, and other changes of the grid or the recipe

	/** The network takes nothing, so the grid's items go to the player. */
	static void failingClear(GameTestHelper h, Consumer<Crafter> arm, Consumer<Runnable> run) {
		network(h);
		Crafter c = new Crafter(h);
		c.te.full = true;
		grid(c.te, new ItemStack(Items.SPONGE, 40), 0);
		grid(c.te, new ItemStack(Items.NETHER_STAR, 3), 8);
		arm.accept(c);
		run.accept(() -> fails(() -> c.m.clickMenuButton(c.p, 0)));
		assertValueEqual(h, c.total(Items.SPONGE), 40, "sponges");
		assertValueEqual(h, c.total(Items.NETHER_STAR), 3, "stars");
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	public static void clearKeepsTheItemsWhenTheInventoryFails(GameTestHelper h) {
		failingClear(h, c -> c.p.beforeAdd = failure(), Runnable::run);
	}

	public static void clearKeepsTheRestWhenTheInventoryFailsInBetween(GameTestHelper h) {
		failingClear(h, c -> c.p.inAdd = failure(), Runnable::run);
	}

	public static void clearGivesTheItemsOnceWhenTheInventoryFailsAfterwards(GameTestHelper h) {
		failingClear(h, c -> c.p.afterAdd = failure(), Runnable::run);
	}

	public static void clearKeepsTheItemsWhenTheyCannotBeDropped(GameTestHelper h) {
		failingClear(h, c -> c.fillInventory(0), r -> withFailingDrops(h, false, r));
	}

	public static void clearDropsTheItemsOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		failingClear(h, c -> c.fillInventory(0), r -> withFailingDrops(h, true, r));
	}

	/** Runs the action while the recipe fails, then nothing may be lost, duplicated or offered for free. */
	static void failingUpdate(GameTestHelper h, Consumer<Crafter> before, Consumer<Crafter> action) {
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

	public static void noFreeResultWhenTheNextResultFailsAfterAClear(GameTestHelper h) {
		failingUpdate(h, c -> c.stars(1), c -> c.m.clickMenuButton(c.p, 0));
	}

	public static void noFreeResultWhenTheRecipeButtonFails(GameTestHelper h) {
		failingUpdate(h, c -> c.stars(1), c -> c.m.clickMenuButton(c.p, 1));
	}

	public static void ingredientTakenByHandIsKeptWhenTheNextResultFails(GameTestHelper h) {
		failingUpdate(h, c -> c.stars(3), c -> c.m.clicked(5, 0, ContainerInput.PICKUP, c.p));
	}

	/** 4 stars are dragged over two cells. */
	public static void draggedIngredientsAreNotDuplicatedWhenTheNextResultFails(GameTestHelper h) {
		failingUpdate(h, c -> {
			c.stars(1);
			c.m.setCarried(new ItemStack(Items.NETHER_STAR, 4));
			c.m.clicked(-999, 0, ContainerInput.QUICK_CRAFT, c.p);
			c.m.clicked(1, 1, ContainerInput.QUICK_CRAFT, c.p);
			c.m.clicked(2, 1, ContainerInput.QUICK_CRAFT, c.p);
		}, c -> c.m.clicked(-999, 2, ContainerInput.QUICK_CRAFT, c.p));
	}

	// Every change of the grid must be saved, or its old items are there again after a restart

	/** Whether the action marks the terminal's chunk as unsaved. All in one tick, so only the action can do that. */
	static boolean marksChunk(Crafter c, Runnable action) {
		LevelChunk chunk = c.h.getLevel().getChunkAt(c.te.getBlockPos());
		boolean before = chunk.isUnsaved();
		chunk.tryMarkSaved();
		try {
			action.run();
			return chunk.isUnsaved();
		} finally {
			if (before)chunk.markUnsaved();
		}
	}

	/** The action must mark the chunk, the same run without the action must not. */
	static void assertMarksChunk(Crafter c, Runnable action) {
		assertFalse(c.h, marksChunk(c, () -> {}), "the chunk was marked without the action");
		assertTrue(c.h, marksChunk(c, action), "the chunk was not marked as unsaved");
	}

	static Error error() {
		return new LinkageError("test: this step fails");
	}

	/** One of 3 stars is used up and nothing is left from it, so no cell is refilled or gets a leftover. */
	static void craftMarksChunk(GameTestHelper h, Throwable failure) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			c.recipe.onMatches = failure;
			// Control: the recipe stops the same click before anything has changed
			c.recipe.onRemaining = failure();
			assertFalse(h, marksChunk(c, () -> c.click(click)), "the chunk was marked by a click that did nothing");
			c.recipe.onRemaining = null;
			assertMarksChunk(c, () -> c.click(click));
			assertValueEqual(h, count(c.te.getCraftingInv(), Items.NETHER_STAR), 2, "stars in the grid");
			assertTrue(h, c.te.getCraftResult().getItem(0).isEmpty(), "the next result must fail in this test");
		});
		h.succeed();
	}

	public static void craftMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		craftMarksChunk(h, failure());
	}

	public static void craftMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		craftMarksChunk(h, error());
	}

	/** Changes the grid while the next result fails. The network takes nothing, so its chest can't mark the chunk. */
	static void gridChangeMarksChunk(GameTestHelper h, Throwable failure, Consumer<Crafter> before, Consumer<Crafter> action, int starsInGrid) {
		network(h);
		Crafter c = new Crafter(h);
		c.te.full = true;
		c.with(() -> {
			before.accept(c);
			c.recipe.onMatches = failure;
			assertMarksChunk(c, () -> fails(() -> action.accept(c)));
			assertValueEqual(h, count(c.te.getCraftingInv(), Items.NETHER_STAR), starsInGrid, "stars in the grid");
			assertTrue(h, c.te.getCraftResult().getItem(0).isEmpty(), "the next result must fail in this test");
		});
		h.succeed();
	}

	static void itemPutInMarksChunk(GameTestHelper h, Throwable failure) {
		gridChangeMarksChunk(h, failure, c -> {
			c.stars(1);
			c.m.setCarried(new ItemStack(Items.NETHER_STAR, 4));
		}, c -> c.m.clicked(1, 0, ContainerInput.PICKUP, c.p), 5);
	}

	public static void itemPutInMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		itemPutInMarksChunk(h, failure());
	}

	public static void itemPutInMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		itemPutInMarksChunk(h, error());
	}

	/** A right click takes 2 of 3 stars. */
	static void itemTakenOutMarksChunk(GameTestHelper h, Throwable failure) {
		gridChangeMarksChunk(h, failure, c -> c.stars(3), c -> c.m.clicked(5, 1, ContainerInput.PICKUP, c.p), 1);
	}

	public static void itemTakenOutMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		itemTakenOutMarksChunk(h, failure());
	}

	public static void itemTakenOutMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		itemTakenOutMarksChunk(h, error());
	}

	static void clearMarksChunk(GameTestHelper h, Throwable failure) {
		gridChangeMarksChunk(h, failure, c -> c.stars(3), c -> c.m.clickMenuButton(c.p, 0), 0);
	}

	public static void clearMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		clearMarksChunk(h, failure());
	}

	public static void clearMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		clearMarksChunk(h, error());
	}

	/** As when its chunk loads: the terminal is read before it has a level, then it is put into the chunk. */
	public static void loadingATerminalDoesNotMarkTheChunk(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			HolderLookup.Provider reg = h.getLevel().registryAccess();
			CompoundTag saved = c.te.saveWithFullMetadata(reg);
			assertFalse(h, marksChunk(c, () -> h.getLevel().setBlockEntity(
					BlockEntity.loadStatic(c.te.getBlockPos(), c.te.getBlockState(), saved, reg))), "loading marked the chunk");
			CraftingTerminalBlockEntity loaded = blockEntity(h, TERMINAL);
			assertTrue(h, loaded != c.te, "the terminal was not loaded");
			assertValueEqual(h, count(loaded.getCraftingInv(), Items.NETHER_STAR), 3, "stars after loading");
			assertMarksChunk(c, () -> loaded.getCraftingInv().removeItem(4, 1));
		});
		h.succeed();
	}

	/** Whoever loads data into a terminal in the world (/data, /clone, a placed item) marks the chunk afterwards. */
	public static void loadingIntoAPlacedTerminalDoesNotMarkTheChunk(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			HolderLookup.Provider reg = h.getLevel().registryAccess();
			CompoundTag saved = c.te.saveWithFullMetadata(reg);
			assertFalse(h, marksChunk(c, () -> c.te.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved))), "loading marked the chunk");
			assertMarksChunk(c, () -> c.te.getCraftingInv().removeItem(4, 1));
		});
		h.succeed();
	}

	/** After data could not be loaded, changes of the grid still mark the chunk. */
	public static void gridChangesMarkTheChunkAfterAFailedLoad(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			HolderLookup.Provider reg = h.getLevel().registryAccess();
			// CompoundTag is final since 1.21.5: the registries fail instead, when the first grid item is read
			CompoundTag broken = c.te.saveWithFullMetadata(reg);
			assertFalse(h, broken.getListOrEmpty("CraftingTable").isEmpty(), "the saved grid must not be empty");
			HolderLookup.Provider failing = new HolderLookup.Provider() {
				@Override
				public Stream<ResourceKey<? extends Registry<?>>> listRegistryKeys() {
					return reg.listRegistryKeys();
				}

				@Override
				public <T> Optional<? extends HolderLookup.RegistryLookup<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
					return reg.lookup(key);
				}

				@Override
				public <V> RegistryOps<V> createSerializationContext(DynamicOps<V> ops) {
					throw error();
				}
			};
			assertTrue(h, fails(() -> c.te.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, failing, broken))), "the load must fail in this test");
			assertMarksChunk(c, () -> c.te.getCraftingInv().removeItem(4, 1));
		});
		h.succeed();
	}

	/** Every item is loaded although the result update fails, and only changes after that mark the chunk. */
	public static void errorInTheUpdateDoesNotStopLoading(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			grid(c.te, new ItemStack(Items.NETHER_STAR), 0);
			HolderLookup.Provider reg = h.getLevel().registryAccess();
			CompoundTag saved = c.te.saveWithFullMetadata(reg);
			FailingTerminal loaded = failingTerminal(h);
			c.recipe.onMatches = error();
			assertFalse(h, marksChunk(c, () -> assertFalse(h, fails(() -> loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, reg, saved))), "the load failed")),
					"loading marked the chunk");
			assertTrue(h, loaded.getCraftResult().getItem(0).isEmpty(), "the result update must fail in this test");
			assertValueEqual(h, loaded.getCraftingInv().getItem(0).getCount(), 1, "stars in the first cell");
			assertValueEqual(h, loaded.getCraftingInv().getItem(4).getCount(), 3, "stars in the middle cell");
			c.recipe.onMatches = null;
			assertMarksChunk(c, () -> loaded.getCraftingInv().removeItem(4, 1));
		});
		h.succeed();
	}

	public static void normalCraftsAndGridChangesMarkTheChunk(GameTestHelper h) {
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
	static void moveWithError(GameTestHelper h, Consumer<Crafter> before, Consumer<Crafter> action, int starsInGrid) {
		network(h, new ItemStack(Items.OAK_LOG));
		Crafter c = new Crafter(h);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(c.te, Items.OAK_LOG), 1L, "network ready"))
		.thenExecute(() -> c.with(() -> {
			c.stars(3);
			grid(c.te, new ItemStack(Items.NETHER_STAR), 0);
			before.accept(c);
			int value = c.value();
			c.recipe.onMatches = error();
			boolean marked = marksChunk(c, () -> fails(() -> action.accept(c)));
			assertValueEqual(h, c.value(), value, "stars (4 each) and sponges");
			assertValueEqual(h, count(c.te.getCraftingInv(), Items.NETHER_STAR), starsInGrid, "stars in the grid");
			assertTrue(h, c.te.getCraftResult().getItem(0).isEmpty(), "result: " + c.te.getCraftResult().getItem(0));
			assertTrue(h, marked, "the chunk was not marked as unsaved");
			c.recipe.onMatches = null;
			if (c.m.getCarried().isEmpty()) {
				c.m.setCarried(new ItemStack(Items.NETHER_STAR));
				value += 4;
			}
			assertFalse(h, fails(() -> c.m.clicked(9, 0, ContainerInput.PICKUP, c.p)), "the next click failed");
			assertTrue(h, c.te.getCraftingInv().getItem(8).is(Items.NETHER_STAR), "the next click did nothing");
			assertTrue(h, c.te.getCraftResult().getItem(0).is(Items.SPONGE), "result: " + c.te.getCraftResult().getItem(0));
			assertValueEqual(h, c.value(), value, "stars (4 each) and sponges after the next click");
			h.killAllEntitiesOfClass(ItemEntity.class);
		}))
		.thenSucceed();
	}

	static ItemStack namedStars(int count) {
		ItemStack s = new ItemStack(Items.NETHER_STAR, count);
		s.set(DataComponents.CUSTOM_NAME, Component.literal("named"));
		return s;
	}

	public static void clickTakesAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> {}, c -> c.m.clicked(5, 0, ContainerInput.PICKUP, c.p), 1);
	}

	/** Into the network. */
	public static void shiftClickTakesAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> {}, c -> c.m.clicked(5, 0, ContainerInput.QUICK_MOVE, c.p), 1);
	}

	public static void numberKeyTakesAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> {}, c -> c.m.clicked(5, 0, ContainerInput.SWAP, c.p), 1);
	}

	public static void qThrowsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> {}, c -> c.m.clicked(5, 0, ContainerInput.THROW, c.p), 3);
	}

	public static void ctrlQThrowsIngredientsWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> {}, c -> c.m.clicked(5, 1, ContainerInput.THROW, c.p), 1);
	}

	/** The double click collects the stars of both cells. */
	public static void doubleClickTakesIngredientsWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> c.m.setCarried(new ItemStack(Items.NETHER_STAR)), c -> c.m.clicked(9, 0, ContainerInput.PICKUP_ALL, c.p), 0);
	}

	public static void clickPutsAnIngredientInWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> c.m.setCarried(new ItemStack(Items.NETHER_STAR, 4)), c -> c.m.clicked(2, 0, ContainerInput.PICKUP, c.p), 8);
	}

	/** Onto the 3 stars that are already there. */
	public static void clickAddsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> c.m.setCarried(new ItemStack(Items.NETHER_STAR, 4)), c -> c.m.clicked(5, 0, ContainerInput.PICKUP, c.p), 8);
	}

	/** 4 stars are dragged over two cells. */
	public static void dragPutsIngredientsInWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> {
			c.m.setCarried(new ItemStack(Items.NETHER_STAR, 4));
			c.m.clicked(-999, 0, ContainerInput.QUICK_CRAFT, c.p);
			c.m.clicked(2, 1, ContainerInput.QUICK_CRAFT, c.p);
			c.m.clicked(3, 1, ContainerInput.QUICK_CRAFT, c.p);
		}, c -> c.m.clicked(-999, 2, ContainerInput.QUICK_CRAFT, c.p), 8);
	}

	/** 2 named stars on the cursor for the 3 stars in the cell. */
	public static void clickSwapsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> c.m.setCarried(namedStars(2)), c -> c.m.clicked(5, 0, ContainerInput.PICKUP, c.p), 3);
	}

	public static void numberKeyPutsAnIngredientInWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> c.p.getInventory().setItem(0, new ItemStack(Items.NETHER_STAR, 4)), c -> c.m.clicked(2, 0, ContainerInput.SWAP, c.p), 8);
	}

	/** 2 named stars in the hotbar for the 3 stars in the cell. */
	public static void numberKeySwapsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		moveWithError(h, c -> c.p.getInventory().setItem(0, namedStars(2)), c -> c.m.clicked(5, 0, ContainerInput.SWAP, c.p), 3);
	}

	/** Whoever changes the grid, for example recipe filling, must get to the end. */
	public static void errorInTheUpdateStaysInTheGrid(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			c.recipe.onMatches = error();
			assertFalse(h, fails(() -> c.te.setCraftSlot(0, 0, new ItemStack(Items.NETHER_STAR))), "the Error got out when an item was put in");
			assertFalse(h, fails(() -> c.te.getCraftingInv().removeItem(4, 1)), "the Error got out when an item was taken out");
			assertTrue(h, c.te.getCraftResult().getItem(0).isEmpty(), "result: " + c.te.getCraftResult().getItem(0));
		});
		h.succeed();
	}

	// ---- Crafting when nothing fails: must not change ----

	/** Click, number key, Q and shift-click: the recipe is asked and the statistic counted exactly once per craft. */
	public static void normalCrafts(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(3);
			assertFalse(h, c.click(click), "the click failed");
			int crafts = click == ContainerInput.QUICK_MOVE ? 3 : 1;
			int sponges = switch (click) {
			case PICKUP -> c.m.getCarried().getCount();
			case SWAP -> c.p.getInventory().getItem(0).getCount();
			case THROW -> dropped(h, Items.SPONGE);
			default -> count(c.p.getInventory(), Items.SPONGE);
			};
			assertValueEqual(h, sponges, 4 * crafts, "sponges in the right place");
			assertValueEqual(h, c.recipe.remainingCalls, crafts, "times the recipe was asked");
			// Vanilla counts what the click asked for: Q asks for one
			assertValueEqual(h, c.p.crafted, click == ContainerInput.THROW ? 1 : 4 * crafts, "crafted sponges in the statistics");
			assertValueEqual(h, c.te.getCraftResult().getItem(0).getCount(), click == ContainerInput.QUICK_MOVE ? 0 : 4, "offered sponges");
			c.assertValue(12);
		});
		h.succeed();
	}

	/** A crafting listener changes an ingredient in place (like a mod that damages a tool): what is left follows the changed item. */
	public static void normalCraftWithAListenerThatChangesAnIngredient(GameTestHelper h) {
		network(h);
		eachClick(h, (c, click) -> {
			c.stars(1);
			c.p.whenCrafted = () -> c.te.getCraftingInv().getItem(4).set(DataComponents.CUSTOM_NAME, Component.literal("changed"));
			assertFalse(h, c.click(click), "the click failed");
			assertTrue(h, c.te.getCraftingInv().getItem(4).is(Items.HEAVY_CORE), "left in the grid: " + c.te.getCraftingInv().getItem(4));
			c.assertValue(4);
		});
		h.succeed();
	}

	/** Ctrl+Q throws one result, like Q. */
	public static void normalCtrlQ(GameTestHelper h) {
		throwResult(h, c -> {
			assertFalse(h, c.click(ContainerInput.THROW, 1), "the click failed");
			assertValueEqual(h, dropped(h, Items.SPONGE), 4, "dropped sponges");
		});
		h.succeed();
	}

	/** Clicks that can't take the result change nothing and don't ask the recipe. */
	public static void normalClicksWithoutRoom(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.stars(3);
			c.fillInventory(0);
			c.click(ContainerInput.QUICK_MOVE);
			c.click(ContainerInput.SWAP);
			c.m.setCarried(new ItemStack(Items.DIRT));
			c.click(ContainerInput.PICKUP);
			c.click(ContainerInput.THROW);
			c.m.setCarried(new ItemStack(Items.SPONGE, 62));
			c.click(ContainerInput.PICKUP);
			assertValueEqual(h, c.value(), 62 + 12, "stars (4 each) and sponges");
			assertValueEqual(h, c.recipe.remainingCalls, 0, "times the recipe was asked");
			c.m.setCarried(new ItemStack(Items.SPONGE, 60));
			c.click(ContainerInput.PICKUP);
			assertValueEqual(h, c.m.getCarried().getCount(), 64, "sponges on the cursor");
			assertValueEqual(h, c.recipe.remainingCalls, 1, "times the recipe was asked after a craft");
			assertValueEqual(h, dropped(h, Items.SPONGE), 0, "dropped sponges");
		});
		h.succeed();
	}

	/** Shift-click with room for 2 of 4 sponges: one craft, the other 2 drop. */
	public static void normalShiftCraftWithLittleRoom(GameTestHelper h) {
		network(h);
		Crafter c = new Crafter(h);
		c.with(() -> {
			c.fillInventory(2);
			c.stars(3);
			assertFalse(h, c.click(ContainerInput.QUICK_MOVE), "the click failed");
			assertValueEqual(h, count(c.p.getInventory(), Items.SPONGE), 64, "sponges in the inventory");
			assertValueEqual(h, dropped(h, Items.SPONGE), 2, "dropped sponges");
			assertValueEqual(h, c.total(Items.NETHER_STAR), 2, "stars left");
			assertValueEqual(h, c.recipe.remainingCalls, 1, "times the recipe was asked");
			c.assertValue(62 + 12);
		});
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	/**
	 * A cake with one more milk bucket in the network: that cell is refilled and its bucket is stored, the other two
	 * buckets stay in the grid. The sugar comes from the player's inventory.
	 */
	public static void normalCraftWithBucketsAndRefill(GameTestHelper h) {
		network(h, new ItemStack(Items.MILK_BUCKET));
		Crafter c = new Crafter(h);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(c.te, Items.MILK_BUCKET), 1L, "network ready"))
		.thenExecute(() -> {
			c.te.setModes(0x20);
			c.p.getInventory().setItem(20, new ItemStack(Items.SUGAR));
			grid(c.te, new ItemStack(Items.MILK_BUCKET), 0, 1, 2);
			grid(c.te, new ItemStack(Items.SUGAR), 3, 5);
			grid(c.te, new ItemStack(Items.EGG), 4);
			grid(c.te, new ItemStack(Items.WHEAT), 6, 7, 8);
			assertFalse(h, c.click(ContainerInput.PICKUP), "the click failed");
			assertTrue(h, c.m.getCarried().is(Items.CAKE), "on the cursor: " + c.m.getCarried());
			Container g = c.te.getCraftingInv();
			assertTrue(h, g.getItem(0).is(Items.MILK_BUCKET) && g.getItem(1).is(Items.BUCKET) && g.getItem(2).is(Items.BUCKET)
					&& g.getItem(3).is(Items.SUGAR) && count(g, Items.SUGAR) == 1 && count(g, Items.WHEAT) == 0 && count(g, Items.EGG) == 0,
					"grid: " + c.te.getCraftingInv().getItems());
			assertValueEqual(h, count(h, CHEST, Items.BUCKET), 1, "stored buckets");
			assertValueEqual(h, count(h, CHEST, Items.MILK_BUCKET), 0, "milk buckets left in the chest");
			assertValueEqual(h, count(c.p.getInventory(), Items.SUGAR), 0, "sugar left in the inventory");
		})
		.thenSucceed();
	}

	/** Recipe viewer and recipe book: the old grid goes into storage, the log comes out. */
	public static void normalRecipeFill(GameTestHelper h) {
		network(h, new ItemStack(Items.OAK_LOG, 10));
		Crafter c = new Crafter(h);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(c.te, Items.OAK_LOG), 10L, "network ready"))
		.thenExecute(() -> {
			c.m.broadcastChanges();
			grid(c.te, new ItemStack(Items.SPONGE, 5), 8);
			CompoundTag fill = new CompoundTag();
			fill.putString("fill", "minecraft:oak_planks");
			c.m.receive(fill);
			assertValueEqual(h, count(c.te.getCraftingInv(), Items.OAK_LOG), 1, "logs in the grid after the recipe viewer");
			assertTrue(h, c.te.getCraftResult().getItem(0).is(Items.OAK_PLANKS), "result: " + c.te.getCraftResult().getItem(0));
			assertValueEqual(h, count(h, CHEST, Items.SPONGE), 5, "stored sponges");
			c.m.clickMenuButton(c.p, 0);
			assertValueEqual(h, count(h, CHEST, Items.OAK_LOG), 10, "logs in the chest after a clear");
			assertTrue(h, c.te.getCraftResult().getItem(0).isEmpty(), "result of an empty grid: " + c.te.getCraftResult().getItem(0));
			RecipeHolder<?> planks = h.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, Identifier.withDefaultNamespace("oak_planks"))).orElseThrow();
			c.p.getRecipeBook().add(planks.id());
			c.m.handlePlacement(false, c.p.isCreative(), planks, h.getLevel(), c.p.getInventory());
			assertValueEqual(h, count(c.te.getCraftingInv(), Items.OAK_LOG), 1, "logs in the grid after the recipe book");
			assertValueEqual(h, c.total(Items.OAK_LOG), 10, "logs");
			assertTrue(h, c.te.getCraftResult().getItem(0).is(Items.OAK_PLANKS), "result: " + c.te.getCraftResult().getItem(0));
		})
		.thenSucceed();
	}

	/** A survival player with an empty inventory. */
	static ServerPlayer player(GameTestHelper h) {
		ServerPlayer p = fakePlayer(h);
		BlockPos abs = h.absolutePos(TERMINAL);
		p.snapTo(abs.getX() + 2.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
		p.getInventory().clearContent();
		return p;
	}

	static ServerPlayer fakePlayer(GameTestHelper h) {
		return GameTestUtil.fakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "terminal-safety"));
	}
}
