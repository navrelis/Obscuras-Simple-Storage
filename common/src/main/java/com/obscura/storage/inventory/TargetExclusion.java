package com.obscura.storage.inventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.platform.services.IStorageHelper;
import com.obscura.storage.util.InventoryConnectorConfigUtil;

/**
 * Which slots of a source inventory physically belong to a target inventory. The Exporter must never
 * pull from the inventory it inserts into: when its target chest (or Shulker Dock) is also connected
 * to the source network, the items it just moved would be found again and moved forever.
 *
 * <p>A source member counts as the target when any of these is the same:
 * <ul>
 * <li>the root handler (the block behind proxies, filters and frame labels);</li>
 * <li>the physical storage, by the identity the network uses to remove duplicates (the other half of
 * a double chest, the same container reached through another face);</li>
 * <li>the block position of the storage (any other face of one block).</li>
 * </ul>
 * Built for one transfer attempt, nothing is cached: the members of a network and what a block face
 * resolves to can change at any time.
 */
public final class TargetExclusion {
	private static final TargetExclusion NONE = new TargetExclusion(List.of(), false);
	private static final TargetExclusion ALL = new TargetExclusion(List.of(), true);
	/** Networks nested in the target that are still resolved to their members. */
	private static final int MAX_DEPTH = 4;

	private final List<IInventoryAccess> excluded;
	private final boolean all;

	private TargetExclusion(List<IInventoryAccess> excluded, boolean all) {
		this.excluded = excluded;
		this.all = all;
	}

	public static TargetExclusion of(IInventoryAccess source, IInventoryAccess target) {
		return of(source, target, null);
	}

	/**
	 * What a filter block (Exporter, Ejector, Disposal) must not take from: the target ({@code null} for
	 * none), and every member of a network source whose block is a machine (tag
	 * {@code #simple_storage_remastered:not_storage} or config {@code notStorageBlocks}), however the network
	 * reached it. A Cable Connector or Inventory Proxy facing a furnace still makes it a member, so that
	 * terminals and players can use it, but two Exporters feeding two such furnaces would pass the fuel
	 * between them for ever. A source that is a single inventory is never excluded for being a machine:
	 * the block was put on it on purpose.
	 */
	public static TargetExclusion forFilterBlock(IInventoryAccess source, IInventoryAccess target, Level level) {
		return of(source, target, level);
	}

	private static TargetExclusion of(IInventoryAccess source, IInventoryAccess target, Level level) {
		if (source == null || (target == null && level == null))return NONE;
		if (source == target)return ALL;
		Keys keys = new Keys();
		if (target != null)keys.addTarget(target, 0);
		if (source instanceof MultiInventoryAccess m) {
			if (keys.identity.contains(m))return ALL;
			List<IInventoryAccess> ex = null;
			for (IInventoryAccess a : m.getConnected()) {
				if (keys.matches(a) || (level != null && keys.isMachine(a, level))) {
					if (ex == null)ex = new ArrayList<>(2);
					ex.add(a);
				}
			}
			return ex == null ? NONE : new TargetExclusion(ex, false);
		}
		return target != null && keys.matches(source) ? ALL : NONE;
	}

	/** The whole source is the target: there is nothing to move. */
	public boolean isAll() {
		return all;
	}

	/** Source members that are the target, for tests and diagnostics. */
	public int excludedMembers() {
		return excluded.size();
	}

	/** Whether {@code slot}, handed out by the source's tracker, lies in an excluded member. */
	public boolean excludes(InventorySlot slot) {
		if (all)return true;
		for (int i = 0; i < excluded.size(); i++) {
			if (excluded.get(i).tracker().owns(slot))return true;
		}
		return false;
	}

	/** The block an inventory belongs to; 1.20.1 has no common ItemLocator. */
	private record Location(BlockPos pos, ResourceKey<Level> dimension) {}

	private static Location locateBlock(IInventoryAccess a, IInventoryAccess root) {
		Location l = blockLocation(root);
		if (l != null)return l;
		for (int i = 0; i < 8 && a != null; i++) {
			if (a instanceof BlockInventoryAccess)return blockLocation(a);
			if (a instanceof PlatformFilteredInventoryAccess f)a = f.getActualInventory();
			else a = MultiInventoryAccess.identityView(a) != a ? MultiInventoryAccess.identityView(a) : null;
		}
		return null;
	}

	private static Location blockLocation(IInventoryAccess a) {
		if (a instanceof BlockInventoryAccess b) {
			BlockPos p = b.getPos();
			Level l = b.getLevel();
			if (p != null && l != null)return new Location(p.immutable(), l.dimension());
		}
		return null;
	}

	private static final class Keys {
		/** Root handlers, networks and storage identities of the target, compared by identity. */
		final Set<Object> identity = Collections.newSetFromMap(new IdentityHashMap<>());
		final Set<Location> blocks = new HashSet<>();
		private final Set<IProxy> dejaVu = Collections.newSetFromMap(new IdentityHashMap<>());

		private IInventoryAccess rootOf(IInventoryAccess a) {
			dejaVu.clear();
			return a.getRootHandler(dejaVu);
		}

		void addTarget(IInventoryAccess a, int depth) {
			if (!identity.add(a))return;
			IInventoryAccess root = rootOf(a);
			identity.add(root);
			if (root instanceof MultiInventoryAccess m) {
				// The target is (or leads into) a network: every inventory of it is the target
				if (depth < MAX_DEPTH) {
					for (IInventoryAccess member : new ArrayList<>(m.getConnected()))addTarget(member, depth + 1);
				}
				return;
			}
			Object sid = IStorageHelper.INSTANCE.storageIdentity(root);
			if (sid != null)identity.add(sid);
			Location l = locateBlock(a, root);
			if (l != null)blocks.add(l);
		}

		boolean matches(IInventoryAccess a) {
			if (identity.contains(a))return true;
			IInventoryAccess root = rootOf(a);
			if (identity.contains(root))return true;
			if (root instanceof MultiInventoryAccess)return false;
			Location l = locateBlock(a, root);
			if (l != null && blocks.contains(l))return true;
			Object sid = IStorageHelper.INSTANCE.storageIdentity(root);
			return sid != null && identity.contains(sid);
		}

		/** Whether {@code a} is the inventory of a loaded block that is never network storage. */
		boolean isMachine(IInventoryAccess a, Level level) {
			IInventoryAccess root = rootOf(a);
			if (root instanceof MultiInventoryAccess)return false;
			Location l = locateBlock(a, root);
			if (l == null)return false;
			Level bl = l.dimension() == level.dimension() ? level : level.getServer() == null ? null : level.getServer().getLevel(l.dimension());
			return bl != null && bl.isLoaded(l.pos()) && InventoryConnectorConfigUtil.isNotStorage(bl.getBlockState(l.pos()));
		}
	}
}
