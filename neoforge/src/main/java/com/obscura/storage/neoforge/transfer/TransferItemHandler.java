package com.obscura.storage.neoforge.transfer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import com.obscura.storage.neoforge.inventory.NeoForgeCrateContainer;

/**
 * A block's item capability as the {@link IItemHandler} the mod works with. Unlike
 * {@link IItemHandler#of} it also works while a transaction is open (the mod's blocks forward to
 * other blocks from inside their caller's transaction): every change nests in it, so it is rolled
 * back with it.
 */
public final class TransferItemHandler implements IItemHandler {
	private final ResourceHandler<ItemResource> handler;
	/** The container behind the handler when it is a vanilla one (a new {@link CompoundContainer} for a double chest), else null. */
	private final Container container;
	/** The sided container behind the handler when it is a vanilla sided one, else null. */
	private final WorldlyContainer worldly;
	private final Direction side;

	private TransferItemHandler(ResourceHandler<ItemResource> handler, Container container, WorldlyContainer worldly, Direction side) {
		this.handler = handler;
		this.container = container;
		this.worldly = worldly;
		this.side = side;
	}

	/**
	 * The handler for {@code handler}, the capability of the block at {@code pos} seen from
	 * {@code side}; null for null. A handler of this mod's blocks is returned as it is.
	 */
	public static IItemHandler of(Level level, BlockPos pos, Direction side, ResourceHandler<ItemResource> handler) {
		if (handler == null)return null;
		if (handler instanceof LegacyItemHandler l)return l.handler();
		if (handler instanceof ContainerResourceHandler c)return new TransferItemHandler(handler, c.container(), null, null);
		if (handler instanceof NeoForgeCrateContainer.Handler c)return new TransferItemHandler(handler, c.container(), null, null);
		BlockEntity be = level.getBlockEntity(pos);
		if (handler instanceof WorldlyContainerWrapper && side != null && be instanceof WorldlyContainer w)
			return new TransferItemHandler(handler, null, w, side);
		if (be instanceof Container c && handler instanceof VanillaContainerWrapper && handler == VanillaContainerWrapper.of(c))
			return new TransferItemHandler(handler, c, null, null);
		BlockState state = level.getBlockState(pos);
		if (handler instanceof CombinedResourceHandler && state.getBlock() instanceof ChestBlock chest)
			return new TransferItemHandler(handler, ChestBlock.getContainer(chest, state, level, pos, true), null, null);
		return new TransferItemHandler(handler, null, null, null);
	}

	public Container container() {
		return container;
	}

	public WorldlyContainer worldly() {
		return worldly;
	}

	public Direction side() {
		return side;
	}

	@Override
	public int getSlots() {
		return handler.size();
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return ItemUtil.getStack(handler, slot);
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		return ItemUtil.insertItemReturnRemaining(handler, slot, stack, simulate, Transaction.getCurrentOpenedTransaction());
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		if (amount <= 0)return ItemStack.EMPTY;
		ItemResource resource = handler.getResource(slot);
		if (resource.isEmpty())return ItemStack.EMPTY;
		amount = Math.min(amount, resource.getMaxStackSize());
		try (Transaction tx = Transaction.open(Transaction.getCurrentOpenedTransaction())) {
			int extracted = handler.extract(slot, resource, amount, tx);
			if (!simulate)tx.commit();
			return extracted > 0 ? resource.toStack(extracted) : ItemStack.EMPTY;
		}
	}

	@Override
	public int getSlotLimit(int slot) {
		return handler.getCapacityAsInt(slot, ItemResource.EMPTY);
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return handler.isValid(slot, ItemResource.of(stack));
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)return true;
		if (!(obj instanceof TransferItemHandler o))return false;
		if (worldly != null)return o.worldly == worldly && o.side == side;
		return o.handler.equals(handler);
	}

	@Override
	public int hashCode() {
		return worldly != null ? System.identityHashCode(worldly) * 31 + side.ordinal() : handler.hashCode();
	}
}
