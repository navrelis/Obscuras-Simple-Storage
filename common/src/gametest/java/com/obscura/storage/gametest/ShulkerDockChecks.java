package com.obscura.storage.gametest;

import java.util.Comparator;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import static com.obscura.storage.gametest.GameTestUtil.*;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.SeededContainerLoot;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import com.mojang.authlib.GameProfile;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.obscura.storage.Content;
import com.obscura.storage.block.ShulkerDockBlock;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.ShulkerDockBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.doctor.DoctorScan;
import com.obscura.storage.inventory.ITidyExempt;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.util.ItemLocator;
import com.obscura.storage.util.RedstoneSignals;

/**
 * Shulker Dock: hand interactions, the exposed 27 slots on the network, removal while a network is
 * attached (no dupe), drops on break and explosion, save/load, comparator, Frame Labels, data files
 * and the blockstate variants. Loader independent except for the fake player (see the bottom).
 */
public final class ShulkerDockChecks {
	private ShulkerDockChecks() {}

	static final BlockPos DOCK = new BlockPos(2, 2, 3);

	static final BlockPos CONNECTOR = new BlockPos(3, 2, 3);

	static final BlockPos TERMINAL = new BlockPos(3, 3, 3);

	// ---- helpers ----

	static ItemStack box(Item boxItem, ItemStack... contents) {
		ItemStack b = new ItemStack(boxItem);
		b.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(contents)));
		return b;
	}

	/** Items of {@code item} stored in a box item's container component. */
	static int inBox(ItemStack box, Item item) {
		// A used up stack (count 0) holds nothing. Sophisticated Core makes get() still return its old components
		if (box.isEmpty())return 0;
		ItemContainerContents c = box.get(DataComponents.CONTAINER);
		if (c == null)return 0;
		int n = 0;
		for (ItemStack s : c.nonEmptyItemCopyStream().toList()) {
			if (s.is(item))n += s.getCount();
		}
		return n;
	}

	static ShulkerDockBlockEntity dock(GameTestHelper h, BlockPos rel) {
		return blockEntity(h, rel);
	}

	static ShulkerDockBlock.Box shown(GameTestHelper h, BlockPos rel) {
		return h.getBlockState(rel).getValue(ShulkerDockBlock.BOX);
	}

	/** A fresh player in {@code mode}, standing two blocks south of {@code rel}, with an empty inventory. */
	static ServerPlayer player(GameTestHelper h, BlockPos rel, GameType mode) {
		ServerPlayer p = fakePlayer(h);
		BlockPos a = h.absolutePos(rel);
		p.snapTo(a.getX() + 0.5, a.getY(), a.getZ() + 2.5, 180, 0);
		p.getInventory().clearContent();
		p.getInventory().setSelectedSlot(0);
		p.setShiftKeyDown(false);
		p.setGameMode(mode);
		return p;
	}

	/**
	 * A right click on {@code face} of the block at {@code rel}, the way the client and server run it:
	 * main hand first, then the off hand, stopping at the first hand that did something.
	 */
	static void click(GameTestHelper h, ServerPlayer p, BlockPos rel, Direction face) {
		BlockPos a = h.absolutePos(rel);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(a).relative(face, 0.5), face, a, false);
		for (InteractionHand hand : InteractionHand.values()) {
			InteractionResult r = p.gameMode.useItemOn(p, h.getLevel(), p.getItemInHand(hand), hand, hit);
			if (r.consumesAction())return;
		}
	}

	static void click(GameTestHelper h, ServerPlayer p, BlockPos rel) {
		click(h, p, rel, Direction.SOUTH);
	}

	static List<ItemEntity> drops(GameTestHelper h, BlockPos rel) {
		return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(3));
	}

	/** Every item of {@code item}: in the dock's live slots, in docked or loose boxes, in player inventories and on the ground. */
	static int total(GameTestHelper h, Item item, BlockPos dockRel, ServerPlayer... players) {
		int n = 0;
		if (blockEntity(h, dockRel) instanceof ShulkerDockBlockEntity be)n += count(be.getInv(), item);
		for (ServerPlayer p : players) {
			for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
				ItemStack s = p.getInventory().getItem(i);
				if (s.is(item))n += s.getCount();
				n += inBox(s, item);
			}
		}
		for (ItemEntity e : drops(h, dockRel)) {
			if (e.getItem().is(item))n += e.getItem().getCount();
			n += inBox(e.getItem(), item);
		}
		return n;
	}

	static void dockWithNetwork(GameTestHelper h, ItemStack docked) {
		h.setBlock(DOCK, Content.shulkerDock.get());
		assertTrue(h, dock(h, DOCK).dock(docked.copy()), "box not docked");
		h.setBlock(CONNECTOR, Content.connector.get());
		terminalAbove(h, TERMINAL);
	}

	// ---- hand interactions ----

	public static void handInsertSwapTakeOut(GameTestHelper h) {
		h.setBlock(DOCK, Content.shulkerDock.get().defaultBlockState().setValue(ShulkerDockBlock.FACING, Direction.SOUTH));
		ServerPlayer p = player(h, DOCK, GameType.SURVIVAL);
		ShulkerDockBlockEntity be = dock(h, DOCK);

		// Empty hand on an empty dock: nothing
		click(h, p, DOCK);
		assertFalse(h, be.hasBox(), "empty hand docked something");
		assertTrue(h, p.getMainHandItem().isEmpty(), "empty hand got something");
		assertValueEqual(h, be.getInv().getContainerSize(), 0, "slots without a box");

		// Insert: the held box goes in, with its contents
		ItemStack red = box(Items.DYED_SHULKER_BOX.red(), new ItemStack(Items.DIAMOND, 5));
		red.set(DataComponents.CUSTOM_NAME, Component.literal("Diamonds"));
		ItemStack redOriginal = red.copy();
		p.setItemInHand(InteractionHand.MAIN_HAND, red);
		click(h, p, DOCK);
		assertTrue(h, p.getMainHandItem().isEmpty(), "box still in hand after docking");
		assertTrue(h, be.hasBox(), "box not docked");
		assertValueEqual(h, shown(h, DOCK), ShulkerDockBlock.Box.RED, "window colour");
		assertValueEqual(h, be.getInv().getContainerSize(), 27, "slots with a box");
		assertValueEqual(h, count(be.getInv(), Items.DIAMOND), 5, "diamonds in the live slots");

		// Anything else passes: cobblestone is placed on top as usual, the dock keeps its box
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 3));
		click(h, p, DOCK, Direction.UP);
		assertTrue(h, h.getBlockState(DOCK.above()).is(Blocks.COBBLESTONE), "cobblestone was not placed on the dock");
		assertValueEqual(h, p.getMainHandItem().getCount(), 2, "cobblestone used");
		assertTrue(h, be.hasBox(), "other item took the box out");
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

		// Swap: the held box goes in, the docked one comes back, exactly as it went in
		ItemStack blue = box(Items.DYED_SHULKER_BOX.blue(), new ItemStack(Items.EMERALD, 3));
		p.setItemInHand(InteractionHand.MAIN_HAND, blue.copy());
		click(h, p, DOCK);
		assertTrue(h, ItemStack.matches(p.getMainHandItem(), redOriginal), "swapped-out box differs: " + p.getMainHandItem().getComponents());
		assertValueEqual(h, shown(h, DOCK), ShulkerDockBlock.Box.BLUE, "window colour after swap");
		assertValueEqual(h, count(be.getInv(), Items.EMERALD), 3, "emeralds in the live slots");
		assertValueEqual(h, count(be.getInv(), Items.DIAMOND), 0, "diamonds left behind in the dock");

		// Take out into the empty hand
		p.getInventory().add(p.getMainHandItem().copy());
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		click(h, p, DOCK);
		assertTrue(h, ItemStack.matches(p.getMainHandItem(), blue), "taken-out box differs");
		assertFalse(h, be.hasBox(), "dock still has a box");
		assertValueEqual(h, shown(h, DOCK), ShulkerDockBlock.Box.NONE, "window after take-out");
		assertValueEqual(h, be.getInv().getContainerSize(), 0, "slots after take-out");
		assertValueEqual(h, total(h, Items.DIAMOND, DOCK, p), 5, "diamonds conserved");
		assertValueEqual(h, total(h, Items.EMERALD, DOCK, p), 3, "emeralds conserved");
		h.succeed();
	}

	public static void offHandAndSneak(GameTestHelper h) {
		h.setBlock(DOCK, Content.shulkerDock.get());
		ServerPlayer p = player(h, DOCK, GameType.SURVIVAL);
		ShulkerDockBlockEntity be = dock(h, DOCK);
		ItemStack box = box(Items.SHULKER_BOX, new ItemStack(Items.GOLD_INGOT, 9));

		// Main hand empty, box in the off hand: the main hand does nothing on an empty dock, the off hand docks
		p.setItemInHand(InteractionHand.OFF_HAND, box.copy());
		click(h, p, DOCK);
		assertTrue(h, be.hasBox(), "off hand box not docked");
		assertTrue(h, p.getOffhandItem().isEmpty(), "off hand box not consumed");
		assertValueEqual(h, shown(h, DOCK), ShulkerDockBlock.Box.SHULKER, "undyed window");

		// Empty main hand takes it out into the main hand; the off hand stays empty
		click(h, p, DOCK);
		assertTrue(h, ItemStack.matches(p.getMainHandItem(), box), "box not in the main hand");
		assertTrue(h, p.getOffhandItem().isEmpty(), "off hand got something");
		assertFalse(h, be.hasBox(), "box still docked");

		// Block in the main hand, box in the off hand: the block is placed, the box stays in the off hand
		p.setItemInHand(InteractionHand.OFF_HAND, p.getMainHandItem().copy());
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
		click(h, p, DOCK, Direction.UP);
		assertTrue(h, h.getBlockState(DOCK.above()).is(Blocks.DIRT), "dirt not placed");
		assertFalse(h, be.hasBox(), "off hand box docked although the main hand acted");
		assertTrue(h, ItemStack.matches(p.getOffhandItem(), box), "off hand box changed");
		h.setBlock(DOCK.above(), Blocks.AIR);

		// Sneaking with a box: vanilla skips the block, the box is placed as a block on the dock
		p.setItemInHand(InteractionHand.MAIN_HAND, p.getOffhandItem().copy());
		p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		p.setShiftKeyDown(true);
		click(h, p, DOCK, Direction.UP);
		p.setShiftKeyDown(false);
		assertFalse(h, be.hasBox(), "sneaking docked the box");
		assertTrue(h, h.getBlockState(DOCK.above()).is(Blocks.SHULKER_BOX), "sneaking did not place the box");
		h.succeed();
	}

	public static void creativeMovesTheBoxNeverCopies(GameTestHelper h) {
		h.setBlock(DOCK, Content.shulkerDock.get());
		ServerPlayer p = player(h, DOCK, GameType.CREATIVE);
		ShulkerDockBlockEntity be = dock(h, DOCK);
		ItemStack box = box(Items.DYED_SHULKER_BOX.lime(), new ItemStack(Items.NETHERITE_INGOT, 2));
		p.setItemInHand(InteractionHand.MAIN_HAND, box.copy());
		click(h, p, DOCK);
		assertTrue(h, be.hasBox(), "creative insert did not dock");
		assertTrue(h, p.getMainHandItem().isEmpty(), "creative insert copied the box instead of moving it");
		assertValueEqual(h, total(h, Items.NETHERITE_INGOT, DOCK, p), 2, "netherite after creative insert");
		click(h, p, DOCK);
		assertTrue(h, ItemStack.matches(p.getMainHandItem(), box), "creative take-out");
		assertFalse(h, be.hasBox(), "box still docked after creative take-out");
		assertValueEqual(h, total(h, Items.NETHERITE_INGOT, DOCK, p), 2, "netherite after creative take-out");
		// A second click with the box in hand docks it again, the next empty-hand click is the only way out
		click(h, p, DOCK);
		click(h, p, DOCK);
		assertValueEqual(h, total(h, Items.NETHERITE_INGOT, DOCK, p), 2, "netherite after another round");
		h.succeed();
	}

	// ---- network ----

	public static void networkReadsAndWritesTheBox(GameTestHelper h) {
		dockWithNetwork(h, box(Items.DYED_SHULKER_BOX.cyan(), new ItemStack(Items.DIAMOND, 10)));
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		ShulkerDockBlockEntity be = dock(h, DOCK);
		h.startSequence()
		.thenWaitUntil(() -> {
			assertValueEqual(h, terminalCount(te, Items.DIAMOND), 10L, "terminal diamonds");
			assertValueEqual(h, te.getSlotCount(), 27, "terminal slots");
		})
		.thenExecute(() -> {
			StoredItemStack pulled = te.pullStack(new StoredItemStack(new ItemStack(Items.DIAMOND)), 4);
			assertTrue(h, pulled != null && pulled.getQuantity() == 4, "pulled diamonds");
			assertValueEqual(h, count(be.getInv(), Items.DIAMOND), 6, "diamonds left in the box");
			assertTrue(h, te.pushStack(new StoredItemStack(new ItemStack(Items.IRON_INGOT), 20)) == null, "iron push left a remainder");
			assertValueEqual(h, count(be.getInv(), Items.IRON_INGOT), 20, "iron in the box");
			// Shulker boxes and bundles never go into a docked box
			StoredItemStack rest = te.pushStack(new StoredItemStack(new ItemStack(Items.SHULKER_BOX), 1));
			assertTrue(h, rest != null && rest.getQuantity() == 1, "a shulker box went into the docked box");
			rest = te.pushStack(new StoredItemStack(new ItemStack(Items.BUNDLE), 1));
			assertTrue(h, rest != null && rest.getQuantity() == 1, "a bundle went into the docked box");
			// The box item carries what the network did, once it leaves
			ItemStack out = be.peekBox();
			assertValueEqual(h, inBox(out, Items.DIAMOND), 6, "diamonds written back");
			assertValueEqual(h, inBox(out, Items.IRON_INGOT), 20, "iron written back");
			// Item Locator and Network Doctor see it as an ordinary member
			InventoryConnectorBlockEntity conn = blockEntity(h, CONNECTOR);
			ItemLocator.SearchResult res = ItemLocator.collect(conn.getMergedHandler(), new StoredItemStack(new ItemStack(Items.DIAMOND), 1), h.getLevel(), ItemLocator::locateBlock);
			assertValueEqual(h, res.located().stream().map(ItemLocator.Location::pos).toList(), List.of(h.absolutePos(DOCK)), "item locator");
			assertValueEqual(h, DoctorScan.checkBlock(Content.shulkerDock.get(), h.getLevel(), h.absolutePos(DOCK)).verdict(), DoctorScan.Verdict.JOINS, "doctor verdict");
			assertTrue(h, ITidyExempt.isExempt(h.getLevel(), h.absolutePos(DOCK)), "dock not marked for Tidy");
			assertTrue(h, be.getInv() instanceof ITidyExempt, "dock container not marked for Tidy");
		})
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.IRON_INGOT), 20L, "terminal iron"))
		.thenSucceed();
	}

	public static void takeOutWhileNetworkAttachedNoDupe(GameTestHelper h) {
		dockWithNetwork(h, box(Items.DYED_SHULKER_BOX.orange(), new ItemStack(Items.DIAMOND, 64), new ItemStack(Items.DIAMOND, 30)));
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		ShulkerDockBlockEntity be = dock(h, DOCK);
		ServerPlayer p = player(h, DOCK, GameType.SURVIVAL);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.DIAMOND), 94L, "terminal diamonds"))
		.thenExecute(() -> {
			assertValueEqual(h, total(h, Items.DIAMOND, DOCK, p), 94, "diamonds before");
			click(h, p, DOCK);
			assertFalse(h, be.hasBox(), "box not taken out");
			assertValueEqual(h, inBox(p.getMainHandItem(), Items.DIAMOND), 94, "diamonds in the taken-out box");
			// Same tick, before any tracker rescan: the network must not hand out anything
			StoredItemStack pulled = te.pullStack(new StoredItemStack(new ItemStack(Items.DIAMOND)), 64);
			assertTrue(h, pulled == null || pulled.getQuantity() == 0, "network pulled diamonds from a removed box: " + (pulled == null ? 0 : pulled.getQuantity()));
			StoredItemStack rest = te.pushStack(new StoredItemStack(new ItemStack(Items.GOLD_INGOT), 5));
			assertTrue(h, rest != null && rest.getQuantity() == 5, "network inserted into an empty dock");
			assertValueEqual(h, be.getInv().getContainerSize(), 0, "slots after take-out");
			assertValueEqual(h, total(h, Items.DIAMOND, DOCK, p), 94, "diamonds after");
		})
		.thenWaitUntil(() -> {
			assertValueEqual(h, terminalCount(te, Items.DIAMOND), 0L, "terminal still lists the removed box");
			assertValueEqual(h, te.getSlotCount(), 0, "terminal slots after removal");
		})
		.thenExecute(() -> {
			// Docked again: visible again, still 94
			click(h, p, DOCK);
			assertTrue(h, be.hasBox(), "box not docked again");
		})
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.DIAMOND), 94L, "terminal diamonds after docking again"))
		.thenExecute(() -> assertValueEqual(h, total(h, Items.DIAMOND, DOCK, p), 94, "diamonds at the end"))
		.thenSucceed();
	}

	// ---- break, explosion, save ----

	static void assertDockAndBoxDropped(GameTestHelper h, ItemStack expectedBox) {
		List<ItemEntity> drops = drops(h, DOCK);
		List<ItemStack> stacks = drops.stream().map(ItemEntity::getItem).toList();
		long docks = stacks.stream().filter(s -> s.is(Content.shulkerDock.get().asItem())).mapToInt(ItemStack::getCount).sum();
		List<ItemStack> boxes = stacks.stream().filter(s -> s.is(ShulkerDockBlockEntity.DOCKABLE)).toList();
		assertValueEqual(h, docks, 1L, "dropped docks");
		assertValueEqual(h, boxes.size(), 1, "dropped boxes");
		assertTrue(h, ItemStack.matches(boxes.get(0), expectedBox), "dropped box differs: " + boxes.get(0).getComponents());
		// Never 27 spilled stacks: none of the box's items lies loose on the ground
		assertValueEqual(h, stacks.stream().filter(s -> s.is(Items.DIAMOND) || s.is(Items.ENDER_PEARL) || s.is(Items.NAME_TAG)).count(), 0L, "spilled contents: " + stacks);
	}

	static ItemStack namedBox() {
		ItemStack b = box(Items.DYED_SHULKER_BOX.purple(), new ItemStack(Items.DIAMOND, 64), new ItemStack(Items.ENDER_PEARL, 16), new ItemStack(Items.NAME_TAG));
		b.set(DataComponents.CUSTOM_NAME, Component.literal("Loot"));
		return b;
	}

	public static void breakingDropsDockAndBoxWithContents(GameTestHelper h) {
		ItemStack b = namedBox();
		h.setBlock(DOCK, Content.shulkerDock.get());
		assertTrue(h, dock(h, DOCK).dock(b.copy()), "not docked");
		h.getLevel().destroyBlock(h.absolutePos(DOCK), true);
		assertTrue(h, h.getBlockState(DOCK).isAir(), "dock not broken");
		assertDockAndBoxDropped(h, b);
		h.succeed();
	}

	public static void explosionDropsDockAndBoxWithContents(GameTestHelper h) {
		ItemStack b = namedBox();
		h.setBlock(DOCK.below(), Blocks.STONE);
		h.setBlock(DOCK, Content.shulkerDock.get());
		assertTrue(h, dock(h, DOCK).dock(b.copy()), "not docked");
		Vec3 c = Vec3.atCenterOf(h.absolutePos(DOCK));
		h.getLevel().explode(null, c.x, c.y, c.z, 1.5F, Level.ExplosionInteraction.TNT);
		assertTrue(h, h.getBlockState(DOCK).isAir(), "dock not exploded");
		assertDockAndBoxDropped(h, b);
		h.succeed();
	}

	public static void saveLoadRoundTrip(GameTestHelper h) {
		ItemStack b = namedBox();
		h.setBlock(DOCK, Content.shulkerDock.get());
		ShulkerDockBlockEntity be = dock(h, DOCK);
		assertTrue(h, be.dock(b.copy()), "not docked");
		// A change made by the network after docking must survive the save too
		be.getInv().setItem(26, new ItemStack(Items.EMERALD, 7));
		be.getInv().setChanged();
		ItemStack expected = be.peekBox();
		assertValueEqual(h, inBox(expected, Items.EMERALD), 7, "emeralds in the expected box");

		CompoundTag tag = be.saveWithFullMetadata(h.getLevel().registryAccess());
		BlockEntity loaded = BlockEntity.loadStatic(h.absolutePos(DOCK), h.getBlockState(DOCK), tag, h.getLevel().registryAccess());
		assertTrue(h, loaded instanceof ShulkerDockBlockEntity, "reloaded block entity type");
		ShulkerDockBlockEntity l = (ShulkerDockBlockEntity) loaded;
		assertTrue(h, l.hasBox(), "box lost on reload");
		assertTrue(h, ItemStack.matches(l.peekBox(), expected), "reloaded box differs: " + l.peekBox().getComponents());
		Container inv = l.getInv();
		assertValueEqual(h, inv.getContainerSize(), 27, "reloaded slots");
		assertValueEqual(h, count(inv, Items.DIAMOND), 64, "reloaded diamonds");
		assertValueEqual(h, count(inv, Items.EMERALD), 7, "reloaded emeralds");
		assertTrue(h, inv.getItem(26).is(Items.EMERALD), "slot positions kept");

		// An empty dock saves nothing and loads empty
		be.undock();
		CompoundTag emptyTag = be.saveWithFullMetadata(h.getLevel().registryAccess());
		assertFalse(h, emptyTag.contains("Box"), "empty dock saved a box");
		BlockEntity loadedEmpty = BlockEntity.loadStatic(h.absolutePos(DOCK), h.getBlockState(DOCK), emptyTag, h.getLevel().registryAccess());
		assertFalse(h, ((ShulkerDockBlockEntity) loadedEmpty).hasBox(), "empty dock loaded a box");
		h.succeed();
	}

	// ---- rules ----

	public static void containerRules(GameTestHelper h) {
		h.setBlock(DOCK, Content.shulkerDock.get());
		ShulkerDockBlockEntity be = dock(h, DOCK);
		Container inv = be.getInv();
		assertValueEqual(h, inv.getContainerSize(), 0, "no box: slots");
		assertFalse(h, inv.canPlaceItem(0, new ItemStack(Items.DIRT)), "no box: dirt accepted");
		assertTrue(h, inv.getItem(0).isEmpty(), "no box: slot 0 not empty");

		assertFalse(h, ShulkerDockBlockEntity.isDockable(new ItemStack(Items.CHEST)), "a chest is dockable");
		assertFalse(h, ShulkerDockBlockEntity.isDockable(new ItemStack(Items.BUNDLE)), "a bundle is dockable");
		assertFalse(h, be.dock(new ItemStack(Items.CHEST)), "a chest was docked");
		for (Item i : List.of(Items.SHULKER_BOX, Items.DYED_SHULKER_BOX.white(), Items.DYED_SHULKER_BOX.black()))
			assertTrue(h, ShulkerDockBlockEntity.isDockable(new ItemStack(i)), i + " not dockable");

		assertTrue(h, be.dock(new ItemStack(Items.DYED_SHULKER_BOX.yellow())), "empty box not docked");
		assertValueEqual(h, inv.getContainerSize(), 27, "box: slots");
		assertTrue(h, inv.canPlaceItem(0, new ItemStack(Items.DIRT)), "dirt rejected");
		for (Item rejected : List.of(Items.SHULKER_BOX, Items.DYED_SHULKER_BOX.red(), Items.BUNDLE))
			assertFalse(h, inv.canPlaceItem(0, new ItemStack(rejected)), rejected + " accepted");
		assertFalse(h, be.dock(new ItemStack(Items.DYED_SHULKER_BOX.red())), "a second box was docked");

		// An empty box comes out identical to a fresh one (no leftover empty component)
		ItemStack out = be.undock();
		assertTrue(h, ItemStack.matches(out, new ItemStack(Items.DYED_SHULKER_BOX.yellow())), "empty box changed: " + out.getComponentsPatch());
		assertTrue(h, be.undock().isEmpty(), "second undock returned something");
		h.succeed();
	}

	/**
	 * A box that still carries its loot table (never opened, minecraft:container_loot) is refused like any
	 * other item that can not be docked: no block interaction, nothing consumed. Placed later it would roll
	 * the loot table and ignore the contents the dock wrote back.
	 */
	public static void lootBoxRefused(GameTestHelper h) {
		h.setBlock(DOCK, Content.shulkerDock.get());
		ItemStack loot = new ItemStack(Items.DYED_SHULKER_BOX.blue());
		loot.set(DataComponents.CONTAINER_LOOT, new SeededContainerLoot(BuiltInLootTables.SIMPLE_DUNGEON, 42L));
		assertFalse(h, ShulkerDockBlockEntity.isDockable(loot), "a loot box is dockable");
		assertFalse(h, dock(h, DOCK).dock(loot.copy()), "a loot box was docked");

		ServerPlayer p = player(h, DOCK, GameType.SURVIVAL);
		p.setItemInHand(InteractionHand.MAIN_HAND, loot.copy());
		click(h, p, DOCK);
		assertFalse(h, dock(h, DOCK).hasBox(), "the dock took the loot box");
		assertValueEqual(h, shown(h, DOCK), ShulkerDockBlock.Box.NONE, "dock state");
		// Passed on to the item, like every other refused item: vanilla places the box in front of the dock,
		// loot table and all (nothing was taken out of it or voided)
		BlockPos placed = DOCK.south();
		assertTrue(h, h.getBlockState(placed).is(Blocks.DYED_SHULKER_BOX.blue()), "the box did not go its vanilla way: " + h.getBlockState(placed) + ", hand " + p.getMainHandItem());
		assertTrue(h, blockEntity(h, placed) instanceof ShulkerBoxBlockEntity sb && BuiltInLootTables.SIMPLE_DUNGEON.equals(sb.getLootTable()), "placed box lost its loot table");
		assertTrue(h, p.getMainHandItem().isEmpty(), "box placed and still in hand: " + p.getMainHandItem());
		h.setBlock(placed, Blocks.AIR);

		// The same box after its loot was rolled (component gone) docks as usual
		ItemStack opened = new ItemStack(Items.DYED_SHULKER_BOX.blue());
		assertTrue(h, ShulkerDockBlockEntity.isDockable(opened), "an opened box is not dockable");
		p.setItemInHand(InteractionHand.MAIN_HAND, opened);
		click(h, p, DOCK);
		assertTrue(h, dock(h, DOCK).hasBox(), "opened box not docked");
		h.succeed();
	}

	public static void comparatorValues(GameTestHelper h) {
		h.setBlock(DOCK.below(), Blocks.STONE);
		h.setBlock(DOCK.east().below(), Blocks.STONE);
		h.setBlock(DOCK, Content.shulkerDock.get());
		// Comparator east of the dock, reading it from its back (west)
		h.setBlock(DOCK.east(), Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
		ShulkerDockBlockEntity be = dock(h, DOCK);
		ServerLevel l = h.getLevel();
		BlockPos a = h.absolutePos(DOCK);
		assertValueEqual(h, h.getBlockState(DOCK).getAnalogOutputSignal(l, a, Direction.NORTH), 0, "no box");
		be.dock(new ItemStack(Items.DYED_SHULKER_BOX.green()));
		assertValueEqual(h, h.getBlockState(DOCK).getAnalogOutputSignal(l, a, Direction.NORTH), 0, "empty box");

		Container inv = be.getInv();
		inv.setItem(0, new ItemStack(Items.DIRT));
		inv.setChanged();
		assertValueEqual(h, h.getBlockState(DOCK).getAnalogOutputSignal(l, a, Direction.NORTH), 1, "one item");
		for (int i = 0; i < 13; i++)inv.setItem(i, new ItemStack(Items.DIRT, 64));
		inv.setItem(13, new ItemStack(Items.ENDER_PEARL, 16));
		inv.setChanged();
		int half = RedstoneSignals.fill(14, true, 27);
		assertValueEqual(h, h.getBlockState(DOCK).getAnalogOutputSignal(l, a, Direction.NORTH), half, "14 of 27 full slots");
		assertValueEqual(h, be.getComparatorSignal(), be.vanillaComparatorSignal(), "vanilla formula");
		for (int i = 0; i < 27; i++)inv.setItem(i, new ItemStack(Items.DIRT, 64));
		inv.setChanged();
		assertValueEqual(h, h.getBlockState(DOCK).getAnalogOutputSignal(l, a, Direction.NORTH), 15, "full box");
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, ((ComparatorBlockEntity) blockEntity(h, DOCK.east())).getOutputSignal(), 15, "comparator block output, full box"))
		.thenExecute(() -> {
			ItemStack out = be.undock();
			assertValueEqual(h, inBox(out, Items.DIRT), 27 * 64, "dirt in the taken-out box");
			assertValueEqual(h, h.getBlockState(DOCK).getAnalogOutputSignal(l, a, Direction.NORTH), 0, "after take-out");
		})
		.thenWaitUntil(() -> assertValueEqual(h, ((ComparatorBlockEntity) blockEntity(h, DOCK.east())).getOutputSignal(), 0, "comparator block output after take-out"))
		.thenSucceed();
	}

	public static void frameLabelOnDock(GameTestHelper h) {
		dockWithNetwork(h, box(Items.DYED_SHULKER_BOX.brown(), new ItemStack(Items.COBBLESTONE, 1)));
		chest(h, new BlockPos(4, 2, 3), new ItemStack(Items.IRON_INGOT, 1));
		// Glow frame on the dock's west face, showing iron
		FrameLabelChecks.glowFrame(h, DOCK.west(), Direction.WEST, new ItemStack(Items.IRON_INGOT));
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		ShulkerDockBlockEntity be = dock(h, DOCK);
		h.startSequence()
		.thenWaitUntil(() -> {
			assertTrue(h, FrameLabelChecks.labelActive(h), "label not applied");
			assertValueEqual(h, terminalCount(te, Items.COBBLESTONE), 1L, "terminal cobblestone");
		})
		.thenExecute(() -> {
			assertValueEqual(h, FrameLabelChecks.push(te, Items.IRON_INGOT, 20), 0L, "iron remainder");
			assertValueEqual(h, count(be.getInv(), Items.IRON_INGOT), 20, "iron goes into the labelled dock first");
			assertValueEqual(h, FrameLabelChecks.push(te, Items.DIRT, 10), 0L, "dirt remainder");
			assertValueEqual(h, count(be.getInv(), Items.DIRT), 0, "dirt went into the labelled dock");
		})
		.thenSucceed();
	}

	// ---- data ----

	public static void recipeTagsAndLoot(GameTestHelper h) {
		MinecraftServer server = h.getLevel().getServer();
		Identifier id = Identifier.fromNamespaceAndPath("simple_storage_remastered", "shulker_dock");
		RecipeHolder<?> r = server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, id)).orElse(null);
		assertTrue(h, r != null, "recipe simple_storage_remastered:shulker_dock not loaded");
		assertTrue(h, ((CraftingRecipe) r.value()).assemble(CraftingInput.EMPTY).is(Content.shulkerDock.get().asItem()), "recipe result");
		assertValueEqual(h, r.value().placementInfo().ingredients().size(), 4, "recipe ingredients");
		assertTrue(h, r.value().placementInfo().ingredients().stream().anyMatch(i -> i.test(new ItemStack(Items.BARREL))), "barrel ingredient");
		assertTrue(h, r.value().placementInfo().ingredients().stream().anyMatch(i -> i.test(new ItemStack(Content.invCable.get()))), "cable ingredient");
		assertValueEqual(h, r.value().placementInfo().ingredients().stream().filter(i -> i.test(new ItemStack(Items.IRON_INGOT))).count(), 2L, "iron ingredients");
		assertTrue(h, server.getAdvancements().get(Identifier.fromNamespaceAndPath("simple_storage_remastered", "recipes/decorations/shulker_dock")) != null, "recipe advancement");
		assertTrue(h, Content.shulkerDock.get().defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE), "not mineable with an axe");
		int dockable = 0;
		for (Item i : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
			if (new ItemStack(i).is(ShulkerDockBlockEntity.DOCKABLE))dockable++;
		}
		assertValueEqual(h, dockable, 17, "dockable items");
		assertTrue(h, new ItemStack(Content.shulkerDock.get()).getItem().getDescriptionId().equals("block.simple_storage_remastered.shulker_dock"), "description id");
		h.succeed();
	}

	/** Every state of the block resolves to a blockstate variant, a model file and existing textures (no client needed). */
	public static void blockstateVariantsResolve(GameTestHelper h) {
		JsonObject variants = json(h, "assets/simple_storage_remastered/blockstates/shulker_dock.json").getAsJsonObject("variants");
		List<BlockState> states = Content.shulkerDock.get().getStateDefinition().getPossibleStates();
		assertValueEqual(h, states.size(), 72, "block states");
		assertValueEqual(h, variants.size(), 72, "blockstate variants");
		Set<String> models = new HashSet<>();
		for (BlockState st : states) {
			String key = st.getValues()
					.sorted(Comparator.comparing(v -> v.property().getName()))
					.map(v -> v.property().getName() + "=" + name(v.property(), v.value()))
					.collect(Collectors.joining(","));
			assertTrue(h, variants.has(key), "no variant for " + key);
			JsonObject v = variants.getAsJsonObject(key);
			int y = v.has("y") ? v.get("y").getAsInt() : 0;
			int expectedY = switch (st.getValue(ShulkerDockBlock.FACING)) {
				case EAST -> 90; case SOUTH -> 180; case WEST -> 270; default -> 0;
			};
			assertValueEqual(h, y, expectedY, "rotation of " + key);
			String model = v.get("model").getAsString();
			ShulkerDockBlock.Box box = st.getValue(ShulkerDockBlock.BOX);
			String expectedModel = "simple_storage_remastered:block/shulker_dock" + (box == ShulkerDockBlock.Box.NONE ? "" : box == ShulkerDockBlock.Box.SHULKER ? "_box" : "_box_" + box.getSerializedName());
			assertValueEqual(h, model, expectedModel, "model of " + key);
			models.add(model);
		}
		assertValueEqual(h, models.size(), 18, "distinct models");
		models.add("simple_storage_remastered:item/shulker_dock");
		for (String m : models)checkModel(h, m, new ArrayList<>());
		h.succeed();
	}

	static String name(Property<?> p, Comparable<?> v) {
		return nameOf(p, v);
	}

	@SuppressWarnings("unchecked")
	static <T extends Comparable<T>> String nameOf(Property<T> p, Comparable<?> v) {
		return p.getName((T) v);
	}

	static void checkModel(GameTestHelper h, String model, List<String> chain) {
		assertFalse(h, chain.contains(model), "parent loop " + chain);
		chain.add(model);
		Identifier rl = Identifier.parse(model);
		if (rl.getNamespace().equals("minecraft")) {
			assertTrue(h, rl.getPath().equals("block/block"), "unexpected vanilla parent " + model);
			return;
		}
		JsonObject m = json(h, "assets/" + rl.getNamespace() + "/models/" + rl.getPath() + ".json");
		if (m.has("textures")) {
			for (var e : m.getAsJsonObject("textures").entrySet()) {
				String t = e.getValue().getAsString();
				if (t.startsWith("#"))continue;
				Identifier tex = Identifier.parse(t);
				if (tex.getNamespace().equals("minecraft")) {
					assertTrue(h, tex.getPath().matches("block/([a-z_]+_)?shulker_box"), "unexpected vanilla texture " + t + " in " + model);
				} else {
					String path = "assets/" + tex.getNamespace() + "/textures/" + tex.getPath() + ".png";
					assertTrue(h, Content.class.getClassLoader().getResource(path) != null, "missing texture " + path + " (" + model + ")");
				}
			}
		}
		if (m.has("parent"))checkModel(h, m.get("parent").getAsString(), chain);
		else assertTrue(h, m.has("elements"), model + " has neither parent nor elements");
	}

	static JsonObject json(GameTestHelper h, String path) {
		InputStream in = Content.class.getClassLoader().getResourceAsStream(path);
		assertTrue(h, in != null, "missing resource " + path);
		try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(r).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException(path, e);
		}
	}

	// ---- loader specific ----

	static ServerPlayer fakePlayer(GameTestHelper h) {
		return GameTestUtil.fakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "dock-test"));
	}
}
