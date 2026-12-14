package com.obscura.storage.fluid;

import java.lang.ref.WeakReference;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import com.obscura.storage.block.entity.FluidConnectorBlockEntity;
import com.obscura.storage.inventory.InventoryCableNetwork;

/** A terminal's way to the fluids: the Fluid Connector on its cable network (one network for items and fluids). */
public class TerminalFluids {
	private WeakReference<FluidConnectorBlockEntity> connector = new WeakReference<>(null);
	private long lastScan = Long.MIN_VALUE;

	/** The fluid tanks of the network the terminal at {@code pos} is on, null when it has no Fluid Connector. */
	public FluidNetwork network(Level level, BlockPos pos) {
		FluidConnectorBlockEntity c = connector.get();
		long t = level.getGameTime();
		if (c == null || c.isRemoved() || t - lastScan >= 40) {
			lastScan = t;
			c = null;
			int best = -1;
			for (BlockPos p : InventoryCableNetwork.getNetwork(level).getNetworkNodes(pos)) {
				if (level.isLoaded(p) && level.getBlockEntity(p) instanceof FluidConnectorBlockEntity f && f.getNetwork().tankCount() > best) {
					c = f;
					best = f.getNetwork().tankCount();
				}
			}
			connector = new WeakReference<>(c);
		}
		return c == null ? null : c.getNetwork();
	}
}
