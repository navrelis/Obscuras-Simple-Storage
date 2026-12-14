package com.obscura.storage.fabric.inventory;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SidedStorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.block.entity.OpenCrateBlockEntity;

public class FabricOpenCrateBlockEntity extends OpenCrateBlockEntity implements SidedStorageBlockEntity {
	private final FabricCrateStorage storage = new FabricCrateStorage(this);

	public FabricOpenCrateBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	@Override
	public Storage<ItemVariant> getItemStorage(Direction side) {
		return storage;
	}
}
