package com.obscura.storage.forge.inventory;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.OpenCrateBlockEntity;

/**
 * The Open Crate as a vanilla container (wrapped in an InvWrapper capability, and seen as a container by vanilla,
 * e.g. /item). Dead entities are never handed out and a split stack is written back to the entity so clients see
 * the new count.
 */
public class ForgeCrateContainer extends OpenCrateBlockEntity implements Container {

	public ForgeCrateContainer(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	private ItemEntity entity(int index) {
		if(index >= 0 && items().size() > index){
			ItemEntity ent = items().get(index);
			if(ent.isAlive() && !ent.getItem().isEmpty())return ent;
		}
		return null;
	}

	@Override
	public int getContainerSize() {
		return items().size() + 1;
	}

	@Override
	public boolean isEmpty() {
		for (ItemEntity e : items()) {
			if (e.isAlive() && !e.getItem().isEmpty())return false;
		}
		return true;
	}

	@Override
	public ItemStack getItem(int index) {
		ItemEntity ent = entity(index);
		return ent != null ? ent.getItem() : ItemStack.EMPTY;
	}

	@Override
	public ItemStack removeItem(int index, int count) {
		ItemEntity ent = entity(index);
		if (ent == null || count < 1)return ItemStack.EMPTY;
		ItemStack rest = ent.getItem().copy();
		ItemStack s = rest.split(count);
		if(rest.isEmpty())discard(ent);
		else ent.setItem(rest);// marks the entity data dirty, clients see the new count
		return s;
	}

	@Override
	public ItemStack removeItemNoUpdate(int index) {
		ItemEntity ent = entity(index);
		if (ent == null)return ItemStack.EMPTY;
		ItemStack s = ent.getItem().copy();
		discard(ent);
		return s;
	}

	/** Removes an entity whose whole stack was taken. The stack is emptied first, so the items exist only once. */
	private void discard(ItemEntity ent) {
		ent.setItem(ItemStack.EMPTY);
		try {
			ent.remove(RemovalReason.KILLED);
		} catch (RuntimeException e) {
			// An entity listener failed. The items are already taken, the caller must get them
			StorageMod.LOGGER.error("Failed to remove {}, an Open Crate took its items", ent, e);
		}
	}

	@Override
	public void setItem(int index, ItemStack stack) {
		if (stack.isEmpty())return;
		ItemEntity ent = entity(index);
		if (ent != null) {
			// InvWrapper grows an existing slot through setItem
			ent.setItem(stack);
			return;
		}
		drop(stack);
	}

	@Override
	public int getMaxStackSize() {
		return 64;
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	@Override
	public void startOpen(ContainerUser user) {
	}

	@Override
	public void stopOpen(ContainerUser user) {
	}

	@Override
	public boolean canPlaceItem(int index, ItemStack stack) {
		return index == items().size() && !isBlocked();
	}

	@Override
	public void clearContent() {
	}
}
