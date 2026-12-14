package com.obscura.storage.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.util.IValidInfo;
import com.obscura.storage.util.TickerUtil.OnLoadListener;

public class PlatformBlockEntity extends BlockEntity implements IValidInfo, OnLoadListener {

	public PlatformBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public boolean isObjectValid() {
		return !isRemoved();
	}

	@Override
	public void onLoad() {
		Platform.onBlockEntityLoad(this);
	}
}
