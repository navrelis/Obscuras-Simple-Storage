package com.obscura.storage.gametest;

import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import com.obscura.storage.Config;
import com.obscura.storage.Content;
import com.obscura.storage.block.entity.ExporterBlockEntity;
import com.obscura.storage.util.FilterAmount;

/**
 * Exporter amount Keep N: fills the target up to N matching items and stops. The Exporter sits at
 * {@link #BLOCK} facing east, a chest behind it, the target in front.
 */
public final class ExporterKeepChecks {
	private ExporterKeepChecks() {}

	static final BlockPos BLOCK = new BlockPos(3, 3, 3);

	static final BlockPos BACK = new BlockPos(2, 3, 3);

	static final BlockPos FRONT = new BlockPos(4, 3, 3);

	static final int FUEL = 1;

	static int cooldown() {
		return Math.max(1, Config.get().filterBlockCooldown);
	}

	static ExporterBlockEntity keeper(GameTestHelper h, Item item, int keep) {
		h.setBlock(BLOCK, facing(Content.exporter.get(), Direction.EAST));
		ExporterBlockEntity x = blockEntity(h, BLOCK);
		x.setFilterStack(0, new ItemStack(item));
		x.setAmount(FilterAmount.KEEP);
		x.setKeep(keep);
		return x;
	}

	static int fuel(GameTestHelper h) {
		ItemStack s = container(h, FRONT).getItem(FUEL);
		return s.is(Items.COAL) ? s.getCount() : 0;
	}

	public static void keepSixteenCoalInFurnaceRefillsAfterBurning(GameTestHelper h) {
		chest(h, BACK, new ItemStack(Items.COAL, 64));
		h.setBlock(FRONT, Blocks.BLAST_FURNACE);
		Container f = container(h, FRONT);
		f.setItem(0, new ItemStack(Items.RAW_IRON, 64));
		f.setChanged();
		keeper(h, Items.COAL, 16);
		h.onEachTick(() -> assertTrue(h, fuel(h) <= 16, "Keep 16: the furnace holds " + fuel(h) + " coal"));
		h.startSequence()
		// 16 in, one burnt as the furnace lights, one more to get back to 16
		.thenWaitUntil(() -> assertValueEqual(h, count(h, BACK, Items.COAL), 64 - 17, "coal left in the chest after the refill"))
		.thenWaitUntil(() -> assertValueEqual(h, fuel(h), 16, "fuel after the refill"))
		.thenIdle(4 * cooldown())
		.thenExecute(() -> {
			assertValueEqual(h, fuel(h), 16, "fuel stays at 16");
			assertValueEqual(h, count(h, BACK, Items.COAL), 64 - 17, "nothing more taken from the chest");
		})
		.thenSucceed();
	}

	public static void keepHundredIntoChestAcrossTwoSlots(GameTestHelper h) {
		chest(h, BACK, new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.DIRT, 5));
		// 10 already in the target count towards the 100, the dirt does not match and does not count
		chest(h, FRONT, new ItemStack(Items.COBBLESTONE, 10), new ItemStack(Items.DIRT, 30));
		ExporterBlockEntity x = keeper(h, Items.COBBLESTONE, 100);
		h.onEachTick(() -> assertTrue(h, count(h, FRONT, Items.COBBLESTONE) <= 100, "Keep 100: the chest holds " + count(h, FRONT, Items.COBBLESTONE)));
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, count(h, FRONT, Items.COBBLESTONE), 100, "cobblestone in the target"))
		.thenIdle(4 * cooldown())
		.thenExecute(() -> {
			assertValueEqual(h, count(h, FRONT, Items.COBBLESTONE), 100, "cobblestone in the target stays at 100");
			assertValueEqual(h, count(h, BACK, Items.COBBLESTONE), 192 - 90, "cobblestone left in the source");
			int slots = 0;
			Container c = container(h, FRONT);
			for (int i = 0; i < c.getContainerSize(); i++) {
				if (c.getItem(i).is(Items.COBBLESTONE))slots++;
			}
			assertValueEqual(h, slots, 2, "target slots holding the 100 cobblestone");
			assertTrue(h, x.isIdle(), "the target holds 100: the Exporter must be idle");
			// Saved and loaded; an Exporter saved before Keep N existed loads with its old amount and N = 64
			CompoundTag tag = x.saveWithoutMetadata(h.getLevel().registryAccess());
			assertValueEqual(h, (int) tag.getByteOr(ExporterBlockEntity.AMOUNT_TAG, (byte) 0), FilterAmount.KEEP.ordinal(), "saved amount");
			assertValueEqual(h, (int) tag.getShortOr(ExporterBlockEntity.KEEP_TAG, (short) 0), 100, "saved Keep N");
			CompoundTag old = tag.copy();
			old.remove(ExporterBlockEntity.KEEP_TAG);
			old.putByte(ExporterBlockEntity.AMOUNT_TAG, (byte) FilterAmount.ITEM.ordinal());
			x.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), old));
			assertValueEqual(h, x.getAmount(), FilterAmount.ITEM, "old save: amount");
			assertValueEqual(h, x.getKeep(), 64, "old save: Keep N default");
			x.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), tag));
			assertValueEqual(h, x.getAmount(), FilterAmount.KEEP, "reloaded amount");
			assertValueEqual(h, x.getKeep(), 100, "reloaded Keep N");
		})
		.thenSucceed();
	}

	public static void keepIntoRefusingTargetStops(GameTestHelper h) {
		// A furnace seen from its side is its fuel slot, which takes no stone
		chest(h, BACK, new ItemStack(Items.STONE, 64));
		h.setBlock(FRONT, Blocks.FURNACE);
		ExporterBlockEntity x = keeper(h, Items.STONE, 16);
		h.onEachTick(() -> assertValueEqual(h, count(h, BACK, Items.STONE), 64, "stone taken from the source"));
		h.startSequence()
		.thenIdle(6 * cooldown())
		.thenExecute(() -> {
			assertTrue(h, x.isIdle(), "a target that refuses: the Exporter must be idle, not loop");
			assertValueEqual(h, count(h, FRONT, Items.STONE), 0, "stone in the furnace");
		})
		.thenSucceed();
	}
}
