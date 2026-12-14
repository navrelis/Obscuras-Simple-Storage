package com.obscura.storage.gametest;

import net.minecraft.world.entity.EntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.platform.services.IStorageHelper;

/** Which things on a position are an inventory. */
@GameTestNamespace(StorageMod.modid)
public class ContainerLookupGameTests {

	@GameTest(structure = GameTestUtil.EMPTY_STRUCTURE, maxTicks = 40)
	public void chestMinecartIsNoInventory(GameTestHelper h) {
		BlockPos pos = new BlockPos(3, 2, 3);
		h.setBlock(pos.below(), Blocks.STONE);
		h.spawn(EntityTypes.CHEST_MINECART, pos).setNoGravity(true);
		BlockInventoryAccess a = IStorageHelper.INSTANCE.blockAccess();
		a.onLoad(h.getLevel(), h.absolutePos(pos), Direction.UP, () -> true);
		GameTestHelpers.assertTrue(h, !a.exists(), "a chest minecart was found as the inventory of its position");
		h.succeed();
	}
}
