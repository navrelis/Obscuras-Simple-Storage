package com.obscura.storage.gametest;

import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.function.Predicate;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import com.obscura.storage.Content;
import com.obscura.storage.fabric.inventory.FabricOpenCrateBlockEntity;

/** See {@link OpenCrateChecks}; aborted and nested transactions and failing listeners are tested only here. */
public class OpenCrateGameTests {
	private static final ItemVariant COBBLESTONE = ItemVariant.of(Items.COBBLESTONE);

	/** Run for every entity that was just added to a world, while a test sets it. An exception follows when it is true. */
	private static Predicate<Entity> onLoad;

	static {
		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (onLoad != null && onLoad.test(entity))throw new IllegalStateException("test: a listener fails after the entity was added");
		});
	}

	private static Storage<ItemVariant> crate(GameTestHelper h, BlockPos pos) {
		FabricOpenCrateBlockEntity be = blockEntity(h, pos);
		return be.getItemStorage(null);
	}

	// ---- Two crates on one item entity ----

	@GameTest(maxTicks = 100)
	public void twoCratesOneEntityCommit(GameTestHelper h) {
		OpenCrateChecks.twoCratesOneEntityCommit(h);
	}

	@GameTest(maxTicks = 100)
	public void twoCratesOneEntityAbort(GameTestHelper h) {
		ItemEntity e = OpenCrateChecks.twoCrates(h, 32);
		h.startSequence()
		.thenIdle(10)
		.thenExecute(() -> {
			try (Transaction tx = Transaction.openOuter()) {
				assertValueEqual(h, crate(h, OpenCrateChecks.CRATE_A).extract(COBBLESTONE, 20, tx), 20L, "taken from the first crate");
				assertValueEqual(h, crate(h, OpenCrateChecks.CRATE_B).extract(COBBLESTONE, 64, tx), 12L, "taken from the second crate");
			}
			assertValueEqual(h, e.getItem().getCount(), 32, "items after the abort");
			try (Transaction tx = Transaction.openOuter()) {
				assertValueEqual(h, crate(h, OpenCrateChecks.CRATE_B).extract(COBBLESTONE, 64, tx), 32L, "everything can be taken again");
				tx.commit();
			}
			assertTrue(h, e.isRemoved(), "the item entity is used up, left: " + e.getItem());
		})
		.thenSucceed();
	}

	@GameTest(maxTicks = 100)
	public void twoCratesOneEntityNested(GameTestHelper h) {
		ItemEntity e = OpenCrateChecks.twoCrates(h, 32);
		h.startSequence()
		.thenIdle(10)
		.thenExecute(() -> {
			// A nested commit counts, and is undone with the outer transaction
			try (Transaction tx = Transaction.openOuter()) {
				try (Transaction nested = tx.openNested()) {
					assertValueEqual(h, crate(h, OpenCrateChecks.CRATE_A).extract(COBBLESTONE, 30, nested), 30L, "taken in the nested transaction");
					nested.commit();
				}
				assertValueEqual(h, crate(h, OpenCrateChecks.CRATE_B).extract(COBBLESTONE, 64, tx), 2L, "left after the nested commit");
			}
			assertValueEqual(h, e.getItem().getCount(), 32, "items after the outer abort");
			// A nested abort gives its part back, the outer part stays
			try (Transaction tx = Transaction.openOuter()) {
				assertValueEqual(h, crate(h, OpenCrateChecks.CRATE_A).extract(COBBLESTONE, 10, tx), 10L, "taken in the outer transaction");
				try (Transaction nested = tx.openNested()) {
					assertValueEqual(h, crate(h, OpenCrateChecks.CRATE_B).extract(COBBLESTONE, 64, nested), 22L, "taken in the nested transaction");
				}
				assertValueEqual(h, crate(h, OpenCrateChecks.CRATE_B).extract(COBBLESTONE, 15, tx), 15L, "taken after the nested abort");
				tx.commit();
			}
			assertValueEqual(h, e.getItem().getCount(), 32 - 25, "items left");
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}

	@GameTest(maxTicks = 100)
	public void twoCratesOneEntityThroughANetwork(GameTestHelper h) {
		OpenCrateChecks.twoCratesOneEntityThroughANetwork(h);
	}

	@GameTest(maxTicks = 100)
	public void unloadListenerFailsAfterATake(GameTestHelper h) {
		OpenCrateChecks.unloadListenerFailsAfterATake(h);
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
	@GameTest(maxTicks = 100)
	public void spawnListenerFailsAfterTheEntityWasAdded(GameTestHelper h) {
		h.setBlock(OpenCrateChecks.CRATE_A, facing(Content.openCrate.get(), Direction.EAST));
		h.startSequence()
		.thenIdle(2)
		.thenExecute(() -> {
			onLoad = e -> OpenCrateChecks.isItem(e, Items.EMERALD);
			try {
				insert(crate(h, OpenCrateChecks.CRATE_A), Items.COBBLESTONE, Items.EMERALD, Items.DIAMOND);
			} finally {
				onLoad = null;
			}
			insert(crate(h, OpenCrateChecks.CRATE_A), Items.COAL);
		})
		.thenIdle(1)
		.thenExecute(() -> {
			for (Item i : new Item[] {Items.COBBLESTONE, Items.EMERALD, Items.DIAMOND, Items.COAL})
				assertValueEqual(h, OpenCrateChecks.dropped(h, i), 5, "dropped " + i);
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}

	/**
	 * The second of three items can't be added to the world: the others come out once, and it waits in the crate
	 * (also in the saved crate) and comes out later. Meanwhile the crate takes nothing more.
	 */
	@GameTest(maxTicks = 300)
	public void spawnFailsBeforeTheEntityWasAdded(GameTestHelper h) {
		h.setBlock(OpenCrateChecks.CRATE_A, facing(Content.openCrate.get(), Direction.EAST));
		h.startSequence()
		.thenIdle(2)
		.thenExecute(() -> {
			SpawnHook.beforeAdd = e -> {
				if (OpenCrateChecks.isItem(e, Items.EMERALD))throw new IllegalStateException("test: the entity can't be added");
				return false;
			};
			try {
				insert(crate(h, OpenCrateChecks.CRATE_A), Items.COBBLESTONE, Items.EMERALD, Items.DIAMOND);
				insert(crate(h, OpenCrateChecks.CRATE_A), Items.COAL);
			} finally {
				SpawnHook.beforeAdd = null;
			}
			assertValueEqual(h, OpenCrateChecks.dropped(h, Items.COBBLESTONE), 5, "dropped cobblestone");
			assertValueEqual(h, OpenCrateChecks.dropped(h, Items.EMERALD), 0, "dropped emeralds");
			assertValueEqual(h, OpenCrateChecks.dropped(h, Items.DIAMOND), 5, "dropped diamonds");
			assertValueEqual(h, OpenCrateChecks.dropped(h, Items.COAL), 0, "coal taken while an item waits");
			// Save and load, like a server restart
			BlockPos abs = h.absolutePos(OpenCrateChecks.CRATE_A);
			FabricOpenCrateBlockEntity old = blockEntity(h, OpenCrateChecks.CRATE_A);
			CompoundTag saved = old.saveWithFullMetadata(h.getLevel().registryAccess());
			FabricOpenCrateBlockEntity loaded = new FabricOpenCrateBlockEntity(abs, h.getLevel().getBlockState(abs));
			loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), saved));
			h.getLevel().setBlockEntity(loaded);
		})
		.thenWaitUntil(() -> assertValueEqual(h, OpenCrateChecks.dropped(h, Items.EMERALD), 5, "dropped emeralds"))
		.thenIdle(110)
		.thenExecute(() -> {
			assertValueEqual(h, OpenCrateChecks.dropped(h, Items.EMERALD), 5, "emeralds dropped once");
			insert(crate(h, OpenCrateChecks.CRATE_A), Items.COAL);
			assertValueEqual(h, OpenCrateChecks.dropped(h, Items.COAL), 5, "dropped coal");
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}
}
