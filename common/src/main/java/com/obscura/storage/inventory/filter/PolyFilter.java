package com.obscura.storage.inventory.filter;

import java.util.Set;

import net.minecraft.world.item.ItemStack;

import com.obscura.storage.Content;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.platform.services.IStorageHelper;
import com.obscura.storage.util.BlockFaceReference;

public class PolyFilter implements ItemFilter {
	private BlockFaceReference face;
	/** Item + NBT of every stack in the watched inventory; published as a whole, test() may run off-thread. */
	private volatile Set<StoredItemStack> filter = Set.of();
	private long lastCheck;

	public PolyFilter(BlockFaceReference face) {
		this.face = face;
	}

	private void updateFilter() {
		long time = face.level().getGameTime();
		if(time - lastCheck >= 10) {
			lastCheck = time;
			Set<StoredItemStack> set = IStorageHelper.INSTANCE.contents(face.level(), face.pos(), face.from());
			filter = set == null ? Set.of() : set;
		}
	}

	@Override
	public boolean test(StoredItemStack stack) {
		return test(stack.getStack());
	}

	@Override
	public boolean test(ItemStack stack) {
		updateFilter();
		// A key of its own: the caller's wrapper may carry a hash of its own
		return filter.contains(new StoredItemStack(stack, 1));
	}

	@Override
	public boolean configMatch(ItemStack stack) {
		return stack.getItem() == Content.polyItemFliter.get();
	}
}
