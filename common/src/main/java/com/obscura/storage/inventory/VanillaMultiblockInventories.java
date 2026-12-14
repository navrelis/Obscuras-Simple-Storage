package com.obscura.storage.inventory;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.util.DoubleChests;

public class VanillaMultiblockInventories {

	/** Double chests, also those of other mods that use the game's chest properties, see {@link DoubleChests}. */
	public static void checkChest(Level level, BlockPos p, BlockState state, Consumer<BlockPos> extra) {
		BlockPos other = DoubleChests.partner(level, p, state);
		if (other != null)extra.accept(other);
	}
}
