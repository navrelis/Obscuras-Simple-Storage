package com.obscura.storage.oldstorage;

import com.obscura.storage.util.InventoryConnectorConfigUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Set;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.obscura.storage.block.entity.ExporterBlockEntity;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.InventoryProxyBlockEntity;
import com.obscura.storage.util.ItemLocator.Location;

/**
 * Which slots of a source physically belong to a target inventory (Fabric twin). The Exporter must
 * never pull from the inventory it inserts into: when its target chest (or Shulker Dock) is also
 * connected to the source network, the items it just moved would be found again and moved forever.
 *
 * <p>A source inventory counts as the target when any of these is the same:
 * <ul>
 * <li>the storage behind proxies, filters and frame labels;</li>
 * <li>the block it stands for, as the Item Locator knows it (the other half of a double chest, a proxy
 * pointing at the target, another face of the same block);</li>
 * <li>the slot itself: the slot views of the target, which every route to the same inventory hands
 * out (also through a nested network or an Inventory Link).</li>
 * </ul>
 * Built for one transfer attempt, nothing is cached: the members of a network and what a block face
 * resolves to can change at any time.
 */
public final class TargetExclusion {
	private static final TargetExclusion NONE = new TargetExclusion(false, null);
	private static final TargetExclusion ALL = new TargetExclusion(true, null);
	/** Networks nested in the target that are still resolved to their members. */
	private static final int MAX_DEPTH = 4;

	private final boolean all;
	/** Dimension of the source. */
	private final ResourceKey<Level> dimension;
	/** The storages of the target, the storages they resolve to and their slot views, compared by identity. */
	private final Set<Object> identity = Collections.newSetFromMap(new IdentityHashMap<>());
	private final Set<Location> blocks = new HashSet<>();
	/** Set by {@link #forFilterBlock}: members of a network source standing on a machine are excluded too. */
	private Level machineLevel;

	private TargetExclusion(boolean all, ResourceKey<Level> dimension) {
		this.all = all;
		this.dimension = dimension;
	}

	/**
	 * @param level the level of the block that moves the items, source and target are looked up in it
	 * @param targetPos the block {@code target} was found at
	 */
	public static TargetExclusion of(Storage<ItemVariant> source, Storage<ItemVariant> target, Level level, BlockPos targetPos) {
		if (source == null || target == null)return NONE;
		Storage<ItemVariant> sourceRoot = IProxy.resolve(source);
		if (source == target || sourceRoot != null && sourceRoot == IProxy.resolve(target))return ALL;
		TargetExclusion ex = new TargetExclusion(false, level.dimension());
		ex.addTarget(target, targetPos, level, level.dimension(), 0);
		// The whole source is one of the inventories of the target
		if (ex.identity.contains(source) || sourceRoot != null && ex.identity.contains(sourceRoot))return ALL;
		return ex;
	}

	/**
	 * What a filter block (Exporter, Ejector, Disposal, Extractor) must not take from: the target
	 * ({@code null} for none), and every member of a network source whose block is a machine (tag
	 * {@code #simple_storage_remastered:not_storage} or config {@code notStorageBlocks}), however the network
	 * reached it. A Cable Connector or Inventory Proxy facing a furnace still makes it a member, so that
	 * terminals and players can use it, but two Exporters feeding two such furnaces would pass the fuel
	 * between them for ever. A source that is a single inventory is never excluded for being a machine:
	 * the block was put on it on purpose.
	 */
	public static TargetExclusion forFilterBlock(Storage<ItemVariant> source, Storage<ItemVariant> target, Level level, BlockPos targetPos) {
		if (source == null)return NONE;
		TargetExclusion ex = target != null ? of(source, target, level, targetPos) : new TargetExclusion(false, level.dimension());
		if (!ex.all)ex.machineLevel = level;
		return ex;
	}

	private void addTarget(Storage<ItemVariant> storage, BlockPos pos, Level level, ResourceKey<Level> dim, int depth) {
		if (!identity.add(storage))return;
		Storage<ItemVariant> root = IProxy.resolve(storage);
		if (root == null)return;
		identity.add(root);
		if (root instanceof MergedStorage m) {
			// The target is (or leads into) a network: every inventory of it is the target
			if (depth < MAX_DEPTH) {
				for (Storage<ItemVariant> part : new ArrayList<>(m.getStorages())) {
					if (part != InfoHandler.INSTANCE)addTarget(part, m.getPosition(part), level, dimensionOf(m, part, dim), depth + 1);
				}
			}
			return;
		}
		pos = blockOf(storage, pos);
		if (pos != null) {
			// The other half of a double chest is the same inventory
			if (dim == level.dimension() && level.isLoaded(pos)) {
				for (BlockPos p : ExporterBlockEntity.blocksOf(level, pos))blocks.add(new Location(p, dim));
			} else {
				blocks.add(new Location(pos.immutable(), dim));
			}
		}
		for (StorageView<ItemVariant> view : root)identity.add(view.getUnderlyingView());
	}

	/** A proxy stands for the block it points at. */
	private static BlockPos blockOf(Storage<ItemVariant> storage, BlockPos pos) {
		if (storage instanceof InventoryProxyBlockEntity proxy) {
			BlockPos pointedAt = proxy.getPointedAtPos();
			if (pointedAt != null)return pointedAt;
		}
		return pos;
	}

	/** The dimension the block of {@code part} is in: the one of the block entity a link or proxy goes through. */
	static ResourceKey<Level> dimensionOf(MergedStorage owner, Object part, ResourceKey<Level> def) {
		Level member = owner.levelOf(part);
		if (member != null)return member.dimension();
		if (part instanceof InventoryConnectorBlockEntity.LocalView v)part = v.getOwner();
		if (part instanceof BlockEntity be && be.getLevel() != null)return be.getLevel().dimension();
		return def;
	}

	/** Whether the block at {@code pos} is loaded and a machine, never network storage; only asked for a filter block. */
	private boolean isMachine(BlockPos pos, ResourceKey<Level> dim) {
		if (machineLevel == null)return false;
		Level bl = dim == machineLevel.dimension() ? machineLevel : machineLevel.getServer() == null ? null : machineLevel.getServer().getLevel(dim);
		return bl != null && bl.isLoaded(pos) && InventoryConnectorConfigUtil.isNotStorage(bl.getBlockState(pos));
	}

	/** The whole source is the target: there is nothing to move. */
	public boolean isAll() {
		return all;
	}

	/**
	 * Whether {@code part}, an inventory of the source network {@code owner}, is the target.
	 *
	 * @param dim the dimension the members of {@code owner} are in
	 */
	public boolean excludes(MergedStorage owner, Storage<ItemVariant> part, ResourceKey<Level> dim) {
		if (all || identity.contains(part))return true;
		Storage<ItemVariant> root = IProxy.resolve(part);
		if (root == null)return false;
		if (identity.contains(root))return true;
		// A nested network is no single block, its slots are told apart one by one
		if (root instanceof MergedStorage)return false;
		BlockPos pos = blockOf(part, owner.getPosition(part));
		if (pos == null)return false;
		ResourceKey<Level> d = dimensionOf(owner, part, dim);
		return blocks.contains(new Location(pos, d)) || isMachine(pos, d);
	}

	/** Whether {@code view}, a slot of the source, is a slot of the target. */
	public boolean excludes(StorageView<ItemVariant> view) {
		return all || identity.contains(view) || identity.contains(view.getUnderlyingView());
	}

	/** The inventories of {@code source} that are the target, for tests and diagnostics. */
	public int excludedMembers(MergedStorage source) {
		int n = 0;
		for (Storage<ItemVariant> part : new ArrayList<>(source.getStorages())) {
			if (excludes(source, part, dimension))n++;
		}
		return n;
	}
}
