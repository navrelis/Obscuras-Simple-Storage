package com.obscura.storage.fluid;

import java.lang.ref.WeakReference;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import com.obscura.storage.block.entity.FluidConnectorBlockEntity;

/** A terminal's way to the fluids: the Fluid Connector on the cables of the block the terminal is attached to. */
public class TerminalFluids {
	private WeakReference<FluidConnectorBlockEntity> connector = new WeakReference<>(null);
	private long lastScan = Long.MIN_VALUE;

	/** The fluid tanks of the network at {@code attached} (the terminal's connector), null when it has no Fluid Connector. */
	public FluidNetwork network(Level level, BlockPos attached) {
		FluidConnectorBlockEntity c = connector.get();
		long t = level.getGameTime();
		if (c == null || c.isRemoved() || t - lastScan >= 40) {
			lastScan = t;
			c = null;
			int best = -1;
			for (FluidConnectorBlockEntity f : FluidConnectorBlockEntity.onCables(level, attached)) {
				if (f.getNetwork().tankCount() > best) {
					c = f;
					best = f.getNetwork().tankCount();
				}
			}
			connector = new WeakReference<>(c);
		}
		return c == null ? null : c.getNetwork();
	}
}
