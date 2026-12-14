package com.obscura.storage.block.entity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.Config;
import com.obscura.storage.Content;
import com.obscura.storage.StorageTags;
import com.obscura.storage.block.IInventoryCable;
import com.obscura.storage.fluid.FluidNetwork;
import com.obscura.storage.inventory.InventoryCableNetwork;
import com.obscura.storage.platform.PlatformBlockEntity;
import com.obscura.storage.util.InventoryConnectorConfigUtil;
import com.obscura.storage.util.TickerUtil.TickableServer;

/**
 * Fluid Connector: the fluid twin of the Inventory Connector. Finds the fluid tanks touching it (through trims and
 * from tank to tank, same range and block rules as items, never a not_storage machine), joins the other Fluid
 * Connectors on its cable network and exposes all their tanks as one fluid storage. Saves nothing; it rescans on load.
 */
public class FluidConnectorBlockEntity extends PlatformBlockEntity implements TickableServer {
	private final FluidNetwork network = FluidNetwork.create();
	/** This connector's own tanks by position, each once. */
	private Map<BlockPos, FluidNetwork.Tank> tanks = new LinkedHashMap<>();
	private final Set<FluidConnectorBlockEntity> linked = new HashSet<>();
	private List<FluidNetwork.Tank> lastAll = List.of();
	private boolean rescanRequested = true;
	private boolean announced;
	private long lastCableGeneration = -1;

	public FluidConnectorBlockEntity(BlockPos pos, BlockState state) {
		super(Content.fluidConnectorBE.get(), pos, state);
	}

	public void requestRescan() {
		rescanRequested = true;
	}

	/** Every 5 ticks: rescans its tanks on a neighbour update or the 20-tick heartbeat, its cable links when the cables changed. */
	@Override
	public void updateServer() {
		long time = level.getGameTime();
		int phase = (worldPosition.hashCode() & 0x7FFFFFFF) % 20;
		if (time % 5 != phase % 5)return;
		if (!announced) {
			announced = true;
			InventoryCableNetwork.getNetwork(level).markNodeInvalid(worldPosition);
		}
		if (rescanRequested || time % 20 == phase) {
			rescanRequested = false;
			scanTanks();
		}
		long gen = InventoryCableNetwork.getNetwork(level).getGeneration();
		if (gen != lastCableGeneration || time % 100 == phase) {
			lastCableGeneration = gen;
			linked.clear();
			for (BlockPos p : InventoryCableNetwork.getNetwork(level).getNetworkNodes(worldPosition)) {
				if (level.isLoaded(p) && level.getBlockEntity(p) instanceof FluidConnectorBlockEntity c && c != this)linked.add(c);
			}
		} else {
			linked.removeIf(BlockEntity::isRemoved);
		}
		Map<BlockPos, FluidNetwork.Tank> all = new LinkedHashMap<>(tanks);
		for (FluidConnectorBlockEntity c : linked)c.tanks.forEach(all::putIfAbsent);
		List<FluidNetwork.Tank> l = new ArrayList<>(all.values());
		if (!l.equals(lastAll)) {
			lastAll = l;
			network.setTanks(l);
		}
	}

	private void scanTanks() {
		Map<BlockPos, FluidNetwork.Tank> found = new LinkedHashMap<>();
		ArrayDeque<BlockPos> toCheck = new ArrayDeque<>();
		Set<BlockPos> checked = new HashSet<>();
		toCheck.push(worldPosition);
		checked.add(worldPosition);
		int maxRange = Config.get().invConnectorScanRange;
		maxRange *= maxRange;
		boolean onlyTrims = Config.get().onlyTrims;
		while (!toCheck.isEmpty()) {
			BlockPos cp = toCheck.pop();
			for (Direction d : Direction.values()) {
				BlockPos p = cp.relative(d);
				if (checked.contains(p) || p.distSqr(worldPosition) >= maxRange)continue;
				checked.add(p);
				if (!level.isLoaded(p))continue;
				BlockState state = level.getBlockState(p);
				if (state.is(StorageTags.TRIMS)) {
					toCheck.push(p);
				} else if (!(state.getBlock() instanceof IInventoryCable) && InventoryConnectorConfigUtil.canConnect(state)
						&& FluidNetwork.hasTankAt(level, p, state, d.getOpposite())) {
					FluidNetwork.Tank t = tanks.get(p);
					found.put(p, t != null ? t : FluidNetwork.tank((ServerLevel) level, p, d.getOpposite()));
					if (!onlyTrims)toCheck.push(p);
				}
			}
		}
		tanks = found;
	}

	/** All tanks of this connector's network (its own and those of the Fluid Connectors on its cables). */
	public FluidNetwork getNetwork() {
		return network;
	}

	/** This connector's own tanks. */
	public int getTankCount() {
		return tanks.size();
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		tanks = new LinkedHashMap<>();
		network.setTanks(List.of());
	}
}
