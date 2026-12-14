package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;

import com.obscura.storage.Content;
import com.obscura.storage.block.LevelEmitterBlock;
import com.obscura.storage.block.entity.LevelEmitterBlockEntity;

/** Level Emitter, Filing Cabinet and Open Crate, in a real world. */
public final class DeviceChecks {
	private DeviceChecks() {}

	public static void levelEmitterFollowsThreshold(GameTestHelper h) {
		BlockPos chest = new BlockPos(1, 2, 3);
		BlockPos connector = new BlockPos(2, 2, 3);
		BlockPos emitter = new BlockPos(3, 2, 3);
		BlockPos lamp = new BlockPos(4, 2, 3);
		chest(h, chest, new ItemStack(Items.IRON_INGOT, 10));
		h.setBlock(connector, Content.connector.get());
		// Reads the block behind it (west, the connector) and powers the block in front of it (east)
		h.setBlock(emitter, facing(Content.levelEmitter.get(), Direction.EAST));
		h.setBlock(lamp, Blocks.REDSTONE_LAMP);
		LevelEmitterBlockEntity be = blockEntity(h, emitter);
		be.setFilter(new ItemStack(Items.IRON_INGOT));
		be.setCount(15);
		be.setLessThan(false);
		h.startSequence()
		.thenIdle(30)
		.thenExecute(() -> {
			assertFalse(h, h.getBlockState(emitter).getValue(LevelEmitterBlock.POWERED), "10 iron is not more than 15: must be off");
			assertFalse(h, h.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "lamp must be off");
			fill(h, chest, new ItemStack(Items.IRON_INGOT, 10), new ItemStack(Items.IRON_INGOT, 10));
		})
		.thenWaitUntil(() -> {
			assertTrue(h, h.getBlockState(emitter).getValue(LevelEmitterBlock.POWERED), "20 iron is more than 15: must be on");
			assertTrue(h, h.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "lamp must be lit");
		})
		.thenExecute(() -> container(h, chest).removeItem(1, 10))
		.thenWaitUntil(() -> {
			assertFalse(h, h.getBlockState(emitter).getValue(LevelEmitterBlock.POWERED), "back to 10 iron: must be off");
			assertFalse(h, h.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "lamp must be off again");
		})
		// Less-than mode inverts it
		.thenExecute(() -> be.setLessThan(true))
		.thenWaitUntil(() -> assertTrue(h, h.getBlockState(emitter).getValue(LevelEmitterBlock.POWERED), "less than 15 with 10 iron: must be on"))
		.thenSucceed();
	}

	static Set<Integer> damages(Container c) {
		Set<Integer> set = new HashSet<>();
		for (int i = 0; i < c.getContainerSize(); i++) {
			ItemStack s = c.getItem(i);
			if (s.is(Items.DIAMOND_SWORD))set.add(s.getDamageValue());
		}
		return set;
	}
}
