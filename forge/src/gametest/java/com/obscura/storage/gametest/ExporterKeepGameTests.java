package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import com.obscura.storage.Config;
import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.ExporterBlockEntity;
import com.obscura.storage.util.FilterAmount;

/**
 * Exporter amount Keep N: fills the target up to N matching items and stops. The Exporter sits at
 * {@link #BLOCK} facing east, a chest behind it, the target in front.
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class ExporterKeepGameTests {
	private static final BlockPos BLOCK = new BlockPos(3, 3, 3);
	private static final BlockPos BACK = new BlockPos(2, 3, 3);
	private static final BlockPos FRONT = new BlockPos(4, 3, 3);
	private static final int FUEL = 1;

	private static int cooldown() {
		return Math.max(1, Config.get().filterBlockCooldown);
	}

	private static ExporterBlockEntity keeper(GameTestHelper h, Item item, int keep) {
		h.setBlock(BLOCK, facing(Content.exporter.get(), Direction.EAST));
		ExporterBlockEntity x = be(h, BLOCK);
		x.setFilterStack(0, new ItemStack(item));
		x.setAmount(FilterAmount.KEEP);
		x.setKeep(keep);
		return x;
	}

	private static int fuel(GameTestHelper h) {
		ItemStack s = container(h, FRONT).getItem(FUEL);
		return s.is(Items.COAL) ? s.getCount() : 0;
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 400)
	public void keepSixteenCoalInFurnaceRefillsAfterBurning(GameTestHelper h) {
		chest(h, BACK, new ItemStack(Items.COAL, 64));
		h.setBlock(FRONT, Blocks.BLAST_FURNACE);
		Container f = container(h, FRONT);
		f.setItem(0, new ItemStack(Items.RAW_IRON, 64));
		f.setChanged();
		keeper(h, Items.COAL, 16);
		h.onEachTick(() -> GameTestUtil.assertTrue(h, fuel(h) <= 16, "Keep 16: the furnace holds " + fuel(h) + " coal"));
		h.startSequence()
		// 16 in, one burnt as the furnace lights, one more to get back to 16
		.thenWaitUntil(() -> eq(count(h, BACK, Items.COAL), 64 - 17, "coal left in the chest after the refill"))
		.thenWaitUntil(() -> eq(fuel(h), 16, "fuel after the refill"))
		.thenIdle(4 * cooldown())
		.thenExecute(() -> {
			eq(fuel(h), 16, "fuel stays at 16");
			eq(count(h, BACK, Items.COAL), 64 - 17, "nothing more taken from the chest");
		})
		.thenSucceed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 400)
	public void keepHundredIntoChestAcrossTwoSlots(GameTestHelper h) {
		chest(h, BACK, new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.DIRT, 5));
		// 10 already in the target count towards the 100, the dirt does not match and does not count
		chest(h, FRONT, new ItemStack(Items.COBBLESTONE, 10), new ItemStack(Items.DIRT, 30));
		ExporterBlockEntity x = keeper(h, Items.COBBLESTONE, 100);
		h.onEachTick(() -> GameTestUtil.assertTrue(h, count(h, FRONT, Items.COBBLESTONE) <= 100, "Keep 100: the chest holds " + count(h, FRONT, Items.COBBLESTONE)));
		h.startSequence()
		.thenWaitUntil(() -> eq(count(h, FRONT, Items.COBBLESTONE), 100, "cobblestone in the target"))
		.thenIdle(4 * cooldown())
		.thenExecute(() -> {
			eq(count(h, FRONT, Items.COBBLESTONE), 100, "cobblestone in the target stays at 100");
			eq(count(h, BACK, Items.COBBLESTONE), 192 - 90, "cobblestone left in the source");
			int slots = 0;
			Container c = container(h, FRONT);
			for (int i = 0; i < c.getContainerSize(); i++) {
				if (c.getItem(i).is(Items.COBBLESTONE))slots++;
			}
			eq(slots, 2, "target slots holding the 100 cobblestone");
			GameTestUtil.assertTrue(h, x.isIdle(), "the target holds 100: the Exporter must be idle");
			// Saved and loaded; an Exporter saved before Keep N existed loads with its old amount and N = 64
			CompoundTag tag = x.saveWithoutMetadata();
			eq((int) tag.getByte(ExporterBlockEntity.AMOUNT_TAG), FilterAmount.KEEP.ordinal(), "saved amount");
			eq((int) tag.getShort(ExporterBlockEntity.KEEP_TAG), 100, "saved Keep N");
			CompoundTag old = tag.copy();
			old.remove(ExporterBlockEntity.KEEP_TAG);
			old.putByte(ExporterBlockEntity.AMOUNT_TAG, (byte) FilterAmount.ITEM.ordinal());
			x.load(old);
			eq(x.getAmount(), FilterAmount.ITEM, "old save: amount");
			eq(x.getKeep(), 64, "old save: Keep N default");
			x.load(tag);
			eq(x.getAmount(), FilterAmount.KEEP, "reloaded amount");
			eq(x.getKeep(), 100, "reloaded Keep N");
		})
		.thenSucceed();
	}

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 300)
	public void keepIntoRefusingTargetStops(GameTestHelper h) {
		// A furnace seen from its side is its fuel slot, which takes no stone
		chest(h, BACK, new ItemStack(Items.STONE, 64));
		h.setBlock(FRONT, Blocks.FURNACE);
		ExporterBlockEntity x = keeper(h, Items.STONE, 16);
		h.onEachTick(() -> eq(count(h, BACK, Items.STONE), 64, "stone taken from the source"));
		h.startSequence()
		.thenIdle(6 * cooldown())
		.thenExecute(() -> {
			GameTestUtil.assertTrue(h, x.isIdle(), "a target that refuses: the Exporter must be idle, not loop");
			eq(count(h, FRONT, Items.STONE), 0, "stone in the furnace");
		})
		.thenSucceed();
	}
}
