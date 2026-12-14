package com.obscura.storage.platform;

import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.util.IValidInfo;
import com.obscura.storage.util.TickerUtil.OnLoadListener;

public class PlatformBlockEntity extends BlockEntity implements IValidInfo, OnLoadListener {

	public PlatformBlockEntity(BlockEntityType<?> p_155228_, BlockPos p_155229_, BlockState p_155230_) {
		super(p_155228_, p_155229_, p_155230_);
	}

	@Override
	public boolean isObjectValid() {
		return !isRemoved();
	}

	@Override
	public void onLoad() {
		Platform.onBlockEntityLoad(this);
	}

	protected void markCapsInvalid() {
		Platform.invalidateCapabilities(this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		Platform.readCrossLoaderData(this, input);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		Platform.writeCrossLoaderData(this, output);
	}
}
