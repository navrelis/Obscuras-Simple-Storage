package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import com.obscura.storage.Content;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;

/**
 * Open Crates: two crates that see the same item entity. Every item must be there exactly once.
 */
public final class OpenCrateChecks {
	private OpenCrateChecks() {}

	static final BlockPos CRATE_A = new BlockPos(2, 2, 3);
	static final BlockPos CRATE_B = new BlockPos(3, 2, 4);
	/** In front of both crates. */
	static final BlockPos FRONT = new BlockPos(3, 2, 3);
	/** Touches both crates. */
	static final BlockPos CONNECTOR = new BlockPos(2, 2, 4);

	static boolean isItem(Entity e, Item item) {
		return e instanceof ItemEntity i && i.getItem().is(item);
	}

	static ItemEntity twoCrates(GameTestHelper h, int count) {
		h.setBlock(CRATE_A, facing(Content.openCrate.get(), Direction.EAST));
		h.setBlock(CRATE_B, facing(Content.openCrate.get(), Direction.NORTH));
		BlockPos p = h.absolutePos(FRONT);
		ItemEntity e = new ItemEntity(h.getLevel(), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, new ItemStack(Items.COBBLESTONE, count), 0, 0, 0);
		e.setNoGravity(true);
		h.getLevel().addFreshEntity(e);
		return e;
	}

	static int dropped(GameTestHelper h, Item item) {
		int n = 0;
		for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(FRONT)).inflate(3)))
			if (e.isAlive() && e.getItem().is(item))n += e.getItem().getCount();
		return n;
	}

	public static void twoCratesOneEntityCommit(GameTestHelper h) {
		ItemEntity e = twoCrates(h, 32);
		h.startSequence()
		.thenIdle(10)// both crates found the entity
		.thenExecute(() -> {
			long[] taken = GameTestUtil.takeBoth(GameTestUtil.crate(h, CRATE_A), GameTestUtil.crate(h, CRATE_B), Items.COBBLESTONE, 20, 64);
			assertValueEqual(h, taken[0], 20L, "taken from the first crate");
			assertValueEqual(h, taken[1], 12L, "taken from the second crate");
			assertTrue(h, e.isRemoved(), "the item entity is used up, left: " + e.getItem());
			assertValueEqual(h, GameTestUtil.take(GameTestUtil.crate(h, CRATE_B), Items.COBBLESTONE, 64), 0L, "taken after everything was gone");
		})
		.thenSucceed();
	}

	/** A pipe on a connector takes from every crate of the network in one transaction. */
	public static void twoCratesOneEntityThroughANetwork(GameTestHelper h) {
		ItemEntity e = twoCrates(h, 32);
		h.setBlock(CONNECTOR, Content.connector.get());
		InventoryConnectorBlockEntity connector = blockEntity(h, CONNECTOR);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, connector.getConnectedBlocks().size(), 2, "crates in the network"))
		.thenIdle(10)
		.thenExecute(() -> {
			var network = GameTestUtil.networkHandler(connector);
			assertValueEqual(h, GameTestUtil.take(network, Items.COBBLESTONE, 64), 32L, "cobblestone out of the network");
			assertTrue(h, e.isRemoved(), "the item entity is used up, left: " + e.getItem());
		})
		.thenSucceed();
	}
	/** The listener of another mod fails when the used up entity is removed: the items were taken, so the caller must get them. */
	public static void unloadListenerFailsAfterATake(GameTestHelper h) {
		ItemEntity e = twoCrates(h, 32);
		h.startSequence()
		.thenIdle(10)
		.thenExecute(() -> {
			boolean failed = false;
			GameTestUtil.onEntityUnload(u -> u == e);
			try {
				assertValueEqual(h, GameTestUtil.take(GameTestUtil.crate(h, CRATE_A), Items.COBBLESTONE, 64), 32L, "taken");
			} catch (RuntimeException ex) {
				failed = true;
			} finally {
				GameTestUtil.onEntityUnload(null);
			}
			assertTrue(h, !failed, "the caller thinks nothing was taken");
			assertTrue(h, e.getItem().isEmpty(), "left: " + e.getItem());
		})
		.thenSucceed();
	}
}
