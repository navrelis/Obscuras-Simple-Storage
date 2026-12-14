package com.obscura.storage.block.entity;

import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.platform.PlatformBlockEntity;
import com.obscura.storage.util.ComparatorOutput;
import com.obscura.storage.util.RedstoneSignals;
import com.obscura.storage.util.ValueTags;
import com.obscura.storage.util.TickerUtil.TickableServer;

/**
 * The item entities in front of it are its inventory. The loader's subclass hands them out through its item API;
 * it is created by {@code IStorageHelper.crate}. The scanned box is cached per facing and the tick phase cannot go
 * negative.
 */
public abstract class OpenCrateBlockEntity extends PlatformBlockEntity implements TickableServer, ComparatorOutput.Source {
	private List<ItemEntity> items = new ArrayList<>();
	private AABB cachedAABB;
	private Direction cachedFacing;
	private final ComparatorOutput comparator = new ComparatorOutput();
	/** Inserted items that could not be added to the world because of an exception: saved, and tried again later. */
	private final List<ItemStack> unspawned = new ArrayList<>();

	protected OpenCrateBlockEntity(BlockPos pos, BlockState state) {
		super(Content.openCrateBE.get(), pos, state);
	}

	@Override
	public void onLoad() {
		super.onLoad();
		if (level != null && !level.isClientSide()) {
			refreshCachedAABB();
		}
	}

	private void refreshCachedAABB() {
		BlockState state = level.getBlockState(worldPosition);
		Direction f = state.hasProperty(BlockStateProperties.FACING) ? state.getValue(BlockStateProperties.FACING) : Direction.UP;
		if (f != cachedFacing || cachedAABB == null) {
			cachedFacing = f;
			cachedAABB = new AABB(worldPosition.relative(f));
		}
	}

	/** The dropped items in front of the crate like a chest: every item entity is a slot, out of 27. */
	@Override
	public int getComparatorSignal() {
		return RedstoneSignals.entityFill(items);
	}

	@Override
	public void updateServer() {
		// Math.abs(Integer.MIN_VALUE) is negative, which would never match the tick phase
		if(level.getGameTime() % 5 == (worldPosition.hashCode() & 0x7FFFFFFF) % 5){
			refreshCachedAABB();
			items = level.getEntitiesOfClass(ItemEntity.class, cachedAABB, ItemEntity::isAlive);
			comparator.tick(level, worldPosition, this::getComparatorSignal);
		}
		if(!unspawned.isEmpty() && level.getGameTime() % 100 == 0 && unspawned.removeIf(this::spawn))setChanged();
	}

	/** The item entities of the last scan and those dropped since; some may be dead or empty by now. */
	public List<ItemEntity> items() {
		return items;
	}

	/** Whether a stack still waits to be dropped; nothing more is accepted then. */
	public boolean isBlocked() {
		return !unspawned.isEmpty();
	}

	/** Drops an inserted stack in front of the crate, or keeps it for later when that fails. */
	public void drop(ItemStack stack) {
		if(!spawn(stack)) {
			unspawned.add(stack.copy());
			setChanged();
		}
	}

	/**
	 * @return false when that failed with an exception and the entity is not in the world, the stack still has to be dropped
	 */
	private boolean spawn(ItemStack stack) {
		BlockState state = level.getBlockState(worldPosition);
		Direction f = Direction.UP;
		if(state.getBlock() == Content.openCrate.get())f = state.getValue(BlockStateProperties.FACING);
		BlockPos p = worldPosition.relative(f);
		ItemEntity entityitem = new ItemEntity(level, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, stack);
		entityitem.setDefaultPickUpDelay();
		entityitem.setDeltaMovement(Vec3.ZERO);
		try {
			level.addFreshEntity(entityitem);
		} catch (RuntimeException e) {
			StorageMod.LOGGER.error("Failed to drop {} in front of the Open Crate at {}", stack, worldPosition, e);
			// Entity listeners run after the entity was added: it is there (or already used up again)
			if(!stack.isEmpty() && !entityitem.isRemoved() && level.getEntity(entityitem.getId()) != entityitem)return false;
		}
		items.add(entityitem);
		return true;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if(!unspawned.isEmpty()) {
			ValueOutput.TypedOutputList<ItemStack> list = output.list("unspawned", ItemStack.CODEC);
			unspawned.forEach(list::add);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		CompoundTag tag = ValueTags.read(input);
		HolderGetter.Provider provider = input.lookup();
		super.loadAdditional(input);
		unspawned.clear();
		for (Tag t : tag.getListOrEmpty("unspawned"))
			ValueTags.parseStack(provider, t).ifPresent(unspawned::add);
	}
}
