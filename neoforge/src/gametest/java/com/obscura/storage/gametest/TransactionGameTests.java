package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import com.obscura.storage.Content;

/**
 * NeoForge only: transactions on the item and fluid capabilities of the mod's blocks. An aborted one must leave
 * everything as it was, or items are duplicated or lost.
 */
public class TransactionGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;
	private static final BlockPos CENTER = new BlockPos(3, 2, 3);

	private static ResourceHandler<ItemResource> items(GameTestHelper h) {
		return h.getLevel().getCapability(Capabilities.Item.BLOCK, h.absolutePos(CENTER), Direction.UP);
	}

	private static int diamonds(GameTestHelper h) {
		return ((Container) blockEntity(h, CENTER.west())).countItem(Items.DIAMOND)
				+ ((Container) blockEntity(h, CENTER.east())).countItem(Items.DIAMOND);
	}

	private static int entities(GameTestHelper h) {
		return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(CENTER)).inflate(3), ItemEntity::isAlive).size();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void abortedTransactionThroughAConnector(GameTestHelper h) {
		h.setBlock(CENTER, Content.connector.get());
		h.setBlock(CENTER.west(), Blocks.CHEST);
		h.setBlock(CENTER.east(), Blocks.CHEST);
		((Container) blockEntity(h, CENTER.west())).setItem(0, new ItemStack(Items.DIAMOND, 10));
		ItemResource diamond = ItemResource.of(Items.DIAMOND);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, items(h).size(), 54, "slots of the network"))
		.thenExecute(() -> {
			try (Transaction tx = Transaction.openRoot()) {
				assertValueEqual(h, items(h).insert(diamond, 5, tx), 5, "inserted before the abort");
			}
			try (Transaction tx = Transaction.openRoot()) {
				assertValueEqual(h, items(h).extract(diamond, 7, tx), 7, "extracted before the abort");
			}
			try (Transaction outer = Transaction.openRoot()) {
				try (Transaction inner = Transaction.open(outer)) {
					assertValueEqual(h, items(h).insert(diamond, 5, inner), 5, "inserted in the nested transaction");
					inner.commit();
				}
				try (Transaction inner = Transaction.open(outer)) {
					assertValueEqual(h, items(h).extract(diamond, 12, inner), 12, "extracted in the nested transaction");
					inner.commit();
				}
			}
			assertValueEqual(h, diamonds(h), 10, "diamonds after the aborts");
		})
		.thenExecuteAfter(5, () -> {
			assertValueEqual(h, diamonds(h), 10, "diamonds 5 ticks after the aborts");
			assertValueEqual(h, entities(h), 0, "item entities after the aborts");
			try (Transaction tx = Transaction.openRoot()) {
				assertValueEqual(h, items(h).insert(diamond, 5, tx), 5, "inserted");
				tx.commit();
			}
			assertValueEqual(h, diamonds(h), 15, "diamonds after the insert");
			try (Transaction tx = Transaction.openRoot()) {
				assertValueEqual(h, items(h).extract(diamond, 7, tx), 7, "extracted");
				tx.commit();
			}
			assertValueEqual(h, diamonds(h), 8, "diamonds after the extract");
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void abortedTransactionOnAnOpenCrate(GameTestHelper h) {
		h.setBlock(CENTER, Content.openCrate.get().defaultBlockState().setValue(DirectionalBlock.FACING, Direction.EAST));
		BlockPos p = h.absolutePos(CENTER.east());
		ItemEntity e = new ItemEntity(h.getLevel(), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, new ItemStack(Items.COBBLESTONE, 32), 0, 0, 0);
		e.setNoGravity(true);
		h.getLevel().addFreshEntity(e);
		ItemResource cobble = ItemResource.of(Items.COBBLESTONE);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, items(h).size(), 2, "the crate sees the entity"))
		.thenExecute(() -> {
			try (Transaction tx = Transaction.openRoot()) {
				assertValueEqual(h, items(h).extract(cobble, 32, tx), 32, "extracted before the abort");
			}
			try (Transaction tx = Transaction.openRoot()) {
				assertValueEqual(h, items(h).insert(cobble, 5, tx), 5, "inserted before the abort");
			}
		})
		.thenExecuteAfter(5, () -> {
			assertTrue(h, e.isAlive(), "the entity is gone after an abort");
			assertValueEqual(h, e.getItem().getCount(), 32, "items in the entity after the aborts");
			assertValueEqual(h, entities(h), 1, "item entities after the aborts");
			try (Transaction tx = Transaction.openRoot()) {
				assertValueEqual(h, items(h).extract(cobble, 32, tx), 32, "extracted");
				tx.commit();
			}
			assertTrue(h, !e.isAlive(), "the emptied entity is still there");
			assertValueEqual(h, entities(h), 0, "item entities after the extract");
			try (Transaction tx = Transaction.openRoot()) {
				assertValueEqual(h, items(h).insert(cobble, 5, tx), 5, "inserted");
				tx.commit();
			}
		})
		.thenExecuteAfter(5, () -> {
			var dropped = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(CENTER)).inflate(3), ItemEntity::isAlive);
			assertValueEqual(h, dropped.size(), 1, "dropped stacks");
			assertValueEqual(h, dropped.get(0).getItem().getCount(), 5, "items in the dropped stack");
		})
		.thenSucceed();
	}

	private static ResourceHandler<FluidResource> fluids(GameTestHelper h) {
		return h.getLevel().getCapability(Capabilities.Fluid.BLOCK, h.absolutePos(CENTER), Direction.UP);
	}

	private static int fullCauldrons(GameTestHelper h) {
		int full = 0;
		if (h.getBlockState(CENTER.west()).is(Blocks.WATER_CAULDRON))full++;
		if (h.getBlockState(CENTER.east()).is(Blocks.WATER_CAULDRON))full++;
		return full;
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void abortedTransactionThroughAFluidConnector(GameTestHelper h) {
		h.setBlock(CENTER, Content.fluidConnector.get());
		FluidChecks.fullWater(h, CENTER.west());
		h.setBlock(CENTER.east(), Blocks.CAULDRON);
		FluidResource water = FluidResource.of(Fluids.WATER);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, fluids(h).size(), 2, "tanks of the network"))
		.thenExecute(() -> {
			try (Transaction tx = Transaction.openRoot()) {
				assertValueEqual(h, fluids(h).insert(water, 1000, tx), 1000, "filled before the abort");
			}
			try (Transaction tx = Transaction.openRoot()) {
				assertValueEqual(h, fluids(h).extract(water, 1000, tx), 1000, "drained before the abort");
			}
			assertValueEqual(h, fullCauldrons(h), 1, "full cauldrons after the aborts");
		})
		.thenExecuteAfter(5, () -> {
			assertValueEqual(h, fullCauldrons(h), 1, "full cauldrons 5 ticks after the aborts");
			assertValueEqual(h, entities(h), 0, "item entities after the aborts");
			try (Transaction tx = Transaction.openRoot()) {
				assertValueEqual(h, fluids(h).insert(water, 1000, tx), 1000, "filled");
				tx.commit();
			}
			assertValueEqual(h, fullCauldrons(h), 2, "full cauldrons after filling");
			try (Transaction tx = Transaction.openRoot()) {
				assertValueEqual(h, fluids(h).extract(water, 1000, tx), 1000, "drained");
				tx.commit();
			}
			assertValueEqual(h, fullCauldrons(h), 1, "full cauldrons after draining");
		})
		.thenSucceed();
	}
}
