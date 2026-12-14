package com.obscura.storage.neoforge.inventory;

import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStackResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import com.google.common.collect.MapMaker;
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
public class NeoForgeCrateContainer extends OpenCrateBlockEntity implements Container {

	public NeoForgeCrateContainer(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	private final ResourceHandler<ItemResource> handler = new Handler();

	/** The crate as an item capability. */
	public ResourceHandler<ItemResource> handler() {
		return handler;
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

	/**
	 * The crate's slots with transactions. {@code VanillaContainerWrapper} cannot be used: it changes a slot through
	 * setItem only, which neither empties an entity's slot nor can take a dropped item back. Here a taken entity
	 * is removed, and an inserted stack dropped, when the outermost transaction commits.
	 */
	public final class Handler implements ResourceHandler<ItemResource> {
		private final Map<ItemEntity, EntitySlot> slots = new MapMaker().weakKeys().weakValues().makeMap();
		private final DropSlot drop = new DropSlot();

		public Container container() {
			return NeoForgeCrateContainer.this;
		}

		private ItemStackResourceHandler slot(int index) {
			Objects.checkIndex(index, size());
			if (index == items().size())return drop;
			return slots.computeIfAbsent(items().get(index), EntitySlot::new);
		}

		@Override
		public int size() {
			return getContainerSize();
		}

		@Override
		public ItemResource getResource(int index) {
			return slot(index).getResource(0);
		}

		@Override
		public long getAmountAsLong(int index) {
			return slot(index).getAmountAsLong(0);
		}

		@Override
		public long getCapacityAsLong(int index, ItemResource resource) {
			int limit = getMaxStackSize();
			if (resource.isEmpty())return limit;
			return isValid(index, resource) ? Math.min(limit, resource.getMaxStackSize()) : 0;
		}

		@Override
		public boolean isValid(int index, ItemResource resource) {
			return canPlaceItem(index, resource.toStack());
		}

		@Override
		public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
			if (!isValid(index, resource))return 0;
			return slot(index).insert(0, resource, Math.min(amount, getMaxStackSize()), transaction);
		}

		@Override
		public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
			return slot(index).extract(0, resource, amount, transaction);
		}
	}

	private final class EntitySlot extends ItemStackResourceHandler {
		private final ItemEntity ent;

		EntitySlot(ItemEntity ent) {
			this.ent = ent;
		}

		@Override
		protected ItemStack getStack() {
			return ent.isAlive() ? ent.getItem() : ItemStack.EMPTY;
		}

		@Override
		protected void setStack(ItemStack stack) {
			ent.setItem(stack);
		}

		@Override
		protected void onRootCommit(ItemStack original) {
			if (ent.isAlive() && ent.getItem().isEmpty())discard(ent);
		}
	}

	/** The slot that drops what is put into it; it holds the stack until the transaction commits. */
	private final class DropSlot extends ItemStackResourceHandler {
		private ItemStack pending = ItemStack.EMPTY;

		@Override
		protected ItemStack getStack() {
			return pending;
		}

		@Override
		protected void setStack(ItemStack stack) {
			pending = stack;
		}

		@Override
		protected void onRootCommit(ItemStack original) {
			ItemStack stack = pending;
			pending = ItemStack.EMPTY;
			if (!stack.isEmpty())NeoForgeCrateContainer.this.drop(stack);
		}
	}
}
