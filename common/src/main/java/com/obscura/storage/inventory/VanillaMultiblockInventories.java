package com.obscura.storage.inventory;

import com.obscura.storage.Config;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.Direction;
import java.util.Set;
import java.util.HashSet;
import java.util.ArrayDeque;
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

	/** The configured multiblock inventories (multiblockInv): the connected blocks of the same type, within the connector's scan range. */
	public static void checkConfigured(Level level, BlockPos p, BlockState state, Consumer<BlockPos> extra) {
		Block block = state.getBlock();
		if (!Config.getMultiblockInvs().contains(block))return;
		double rangeSq = (double) Config.get().invConnectorScanRange * Config.get().invConnectorScanRange;
		Set<BlockPos> found = new HashSet<>();
		ArrayDeque<BlockPos> pending = new ArrayDeque<>();
		found.add(p);
		pending.push(p);
		while (!pending.isEmpty()) {
			BlockPos cp = pending.pop();
			for (Direction d : Direction.values()) {
				BlockPos next = cp.relative(d);
				if (next.distSqr(p) >= rangeSq || !level.isLoaded(next) || level.getBlockState(next).getBlock() != block || !found.add(next))continue;
				pending.push(next);
				extra.accept(next);
			}
		}
	}
}
