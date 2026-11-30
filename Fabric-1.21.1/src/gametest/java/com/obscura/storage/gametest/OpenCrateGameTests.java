package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.function.Predicate;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import com.obscura.storage.Content;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.OpenCrateBlockEntity;

/**
 * Open Crates (Fabric: transactions): two crates that see the same item entity, and spawns that fail with an
 * exception. Every item must be there exactly once.
 */
public class OpenCrateGameTests implements FabricGameTest {
	private static final BlockPos CRATE_A = new BlockPos(2, 2, 3);
	private static final BlockPos CRATE_B = new BlockPos(3, 2, 4);
	/** In front of both crates. */
	private static final BlockPos FRONT = new BlockPos(3, 2, 3);
	/** Touches both crates. */
	private static final BlockPos CONNECTOR = new BlockPos(2, 2, 4);

	private static final ItemVariant COBBLESTONE = ItemVariant.of(Items.COBBLESTONE);

	/** Run for every entity that was just added to a world, while a test sets it. An exception follows when it is true. */
	private static Predicate<Entity> onLoad;
	/** The same for every entity that is being removed. */
	private static Predicate<Entity> onUnload;

	static {
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
			if (onUnload != null && onUnload.test(entity))throw new IllegalStateException("test: a listener fails while the entity is removed");
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (onLoad != null && onLoad.test(entity))throw new IllegalStateException("test: a listener fails after the entity was added");
		});
	}

	private static boolean isItem(Entity e, Item item) {
		return e instanceof ItemEntity i && i.getItem().is(item);
	}

	private static Storage<ItemVariant> crate(GameTestHelper h, BlockPos pos) {
		OpenCrateBlockEntity be = h.getBlockEntity(pos);
		return be.getItemStorage(null);
	}

	private static ItemEntity twoCrates(GameTestHelper h, int count) {
		h.setBlock(CRATE_A, facing(Content.openCrate.get(), Direction.EAST));
		h.setBlock(CRATE_B, facing(Content.openCrate.get(), Direction.NORTH));
		BlockPos p = h.absolutePos(FRONT);
		ItemEntity e = new ItemEntity(h.getLevel(), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, new ItemStack(Items.COBBLESTONE, count), 0, 0, 0);
		e.setNoGravity(true);
		h.getLevel().addFreshEntity(e);
		return e;
	}

	private static int dropped(GameTestHelper h, Item item) {
		int n = 0;
		for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(FRONT)).inflate(3)))
			if (e.isAlive() && e.getItem().is(item))n += e.getItem().getCount();
		return n;
	}

	// ---- Two crates on one item entity ----

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void twoCratesOneEntityCommit(GameTestHelper h) {
		ItemEntity e = twoCrates(h, 32);
		h.startSequence()
		.thenIdle(10)// both crates found the entity
		.thenExecute(() -> {
			try (Transaction tx = Transaction.openOuter()) {
				h.assertValueEqual(crate(h, CRATE_A).extract(COBBLESTONE, 20, tx), 20L, "taken from the first crate");
				h.assertValueEqual(crate(h, CRATE_B).extract(COBBLESTONE, 64, tx), 12L, "taken from the second crate");
				tx.commit();
			}
			h.assertTrue(e.isRemoved(), "the item entity is used up, left: " + e.getItem());
			try (Transaction tx = Transaction.openOuter()) {
				h.assertValueEqual(crate(h, CRATE_B).extract(COBBLESTONE, 64, tx), 0L, "taken after everything was gone");
			}
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void twoCratesOneEntityAbort(GameTestHelper h) {
		ItemEntity e = twoCrates(h, 32);
		h.startSequence()
		.thenIdle(10)
		.thenExecute(() -> {
			try (Transaction tx = Transaction.openOuter()) {
				h.assertValueEqual(crate(h, CRATE_A).extract(COBBLESTONE, 20, tx), 20L, "taken from the first crate");
				h.assertValueEqual(crate(h, CRATE_B).extract(COBBLESTONE, 64, tx), 12L, "taken from the second crate");
			}
			h.assertValueEqual(e.getItem().getCount(), 32, "items after the abort");
			try (Transaction tx = Transaction.openOuter()) {
				h.assertValueEqual(crate(h, CRATE_B).extract(COBBLESTONE, 64, tx), 32L, "everything can be taken again");
				tx.commit();
			}
			h.assertTrue(e.isRemoved(), "the item entity is used up, left: " + e.getItem());
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void twoCratesOneEntityNested(GameTestHelper h) {
		ItemEntity e = twoCrates(h, 32);
		h.startSequence()
		.thenIdle(10)
		.thenExecute(() -> {
			// A nested commit counts, and is undone with the outer transaction
			try (Transaction tx = Transaction.openOuter()) {
				try (Transaction nested = tx.openNested()) {
					h.assertValueEqual(crate(h, CRATE_A).extract(COBBLESTONE, 30, nested), 30L, "taken in the nested transaction");
					nested.commit();
				}
				h.assertValueEqual(crate(h, CRATE_B).extract(COBBLESTONE, 64, tx), 2L, "left after the nested commit");
			}
			h.assertValueEqual(e.getItem().getCount(), 32, "items after the outer abort");
			// A nested abort gives its part back, the outer part stays
			try (Transaction tx = Transaction.openOuter()) {
				h.assertValueEqual(crate(h, CRATE_A).extract(COBBLESTONE, 10, tx), 10L, "taken in the outer transaction");
				try (Transaction nested = tx.openNested()) {
					h.assertValueEqual(crate(h, CRATE_B).extract(COBBLESTONE, 64, nested), 22L, "taken in the nested transaction");
				}
				h.assertValueEqual(crate(h, CRATE_B).extract(COBBLESTONE, 15, tx), 15L, "taken after the nested abort");
				tx.commit();
			}
			h.assertValueEqual(e.getItem().getCount(), 32 - 25, "items left");
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}

	/** A pipe on a connector takes from every crate of the network in one transaction. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void twoCratesOneEntityThroughANetwork(GameTestHelper h) {
		ItemEntity e = twoCrates(h, 32);
		h.setBlock(CONNECTOR, Content.connector.get());
		InventoryConnectorBlockEntity connector = h.getBlockEntity(CONNECTOR);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(connector.getConnectedBlocks().size(), 2, "crates in the network"))
		.thenIdle(10)
		.thenExecute(() -> {
			Storage<ItemVariant> network = connector.getMergedHandler().getPlatformHandler();
			try (Transaction tx = Transaction.openOuter()) {
				h.assertValueEqual(network.extract(COBBLESTONE, 64, tx), 32L, "cobblestone out of the network");
				tx.commit();
			}
			h.assertTrue(e.isRemoved(), "the item entity is used up, left: " + e.getItem());
		})
		.thenSucceed();
	}

	/** The listener of another mod fails when the used up entity is removed: the items were taken, so the caller must get them. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void unloadListenerFailsAfterATake(GameTestHelper h) {
		ItemEntity e = twoCrates(h, 32);
		h.startSequence()
		.thenIdle(10)
		.thenExecute(() -> {
			boolean failed = false;
			onUnload = u -> u == e;
			try (Transaction tx = Transaction.openOuter()) {
				h.assertValueEqual(crate(h, CRATE_A).extract(COBBLESTONE, 64, tx), 32L, "taken");
				tx.commit();
			} catch (RuntimeException ex) {
				failed = true;
			} finally {
				onUnload = null;
			}
			h.assertTrue(!failed, "the caller thinks nothing was taken");
			h.assertTrue(e.getItem().isEmpty(), "left: " + e.getItem());
		})
		.thenSucceed();
	}

	// ---- Spawns that fail with an exception ----

	private static void insert(Storage<ItemVariant> crate, Item... items) {
		try (Transaction tx = Transaction.openOuter()) {
			for (Item i : items)crate.insert(ItemVariant.of(i), 5, tx);
			tx.commit();
		} catch (RuntimeException e) {
			// The caller sees it only after the commit: the items were taken from it
		}
	}

	/** The listener of another mod fails when the second of three items is already in the world. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void spawnListenerFailsAfterTheEntityWasAdded(GameTestHelper h) {
		h.setBlock(CRATE_A, facing(Content.openCrate.get(), Direction.EAST));
		h.startSequence()
		.thenIdle(2)
		.thenExecute(() -> {
			onLoad = e -> isItem(e, Items.EMERALD);
			try {
				insert(crate(h, CRATE_A), Items.COBBLESTONE, Items.EMERALD, Items.DIAMOND);
			} finally {
				onLoad = null;
			}
			insert(crate(h, CRATE_A), Items.COAL);
		})
		.thenIdle(1)
		.thenExecute(() -> {
			for (Item i : new Item[] {Items.COBBLESTONE, Items.EMERALD, Items.DIAMOND, Items.COAL})
				h.assertValueEqual(dropped(h, i), 5, "dropped " + i);
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}

	/**
	 * The second of three items can't be added to the world: the others come out once, and it waits in the crate
	 * (also in the saved crate) and comes out later. Meanwhile the crate takes nothing more.
	 */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void spawnFailsBeforeTheEntityWasAdded(GameTestHelper h) {
		h.setBlock(CRATE_A, facing(Content.openCrate.get(), Direction.EAST));
		h.startSequence()
		.thenIdle(2)
		.thenExecute(() -> {
			SpawnHook.beforeAdd = e -> {
				if (isItem(e, Items.EMERALD))throw new IllegalStateException("test: the entity can't be added");
				return false;
			};
			try {
				insert(crate(h, CRATE_A), Items.COBBLESTONE, Items.EMERALD, Items.DIAMOND);
				insert(crate(h, CRATE_A), Items.COAL);
			} finally {
				SpawnHook.beforeAdd = null;
			}
			h.assertValueEqual(dropped(h, Items.COBBLESTONE), 5, "dropped cobblestone");
			h.assertValueEqual(dropped(h, Items.EMERALD), 0, "dropped emeralds");
			h.assertValueEqual(dropped(h, Items.DIAMOND), 5, "dropped diamonds");
			h.assertValueEqual(dropped(h, Items.COAL), 0, "coal taken while an item waits");
			// Save and load, like a server restart
			BlockPos abs = h.absolutePos(CRATE_A);
			OpenCrateBlockEntity old = h.getBlockEntity(CRATE_A);
			CompoundTag saved = old.saveWithFullMetadata(h.getLevel().registryAccess());
			OpenCrateBlockEntity loaded = new OpenCrateBlockEntity(abs, h.getLevel().getBlockState(abs));
			loaded.loadWithComponents(saved, h.getLevel().registryAccess());
			h.getLevel().setBlockEntity(loaded);
		})
		.thenWaitUntil(() -> h.assertValueEqual(dropped(h, Items.EMERALD), 5, "dropped emeralds"))
		.thenIdle(110)
		.thenExecute(() -> {
			h.assertValueEqual(dropped(h, Items.EMERALD), 5, "emeralds dropped once");
			insert(crate(h, CRATE_A), Items.COAL);
			h.assertValueEqual(dropped(h, Items.COAL), 5, "dropped coal");
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}
}
