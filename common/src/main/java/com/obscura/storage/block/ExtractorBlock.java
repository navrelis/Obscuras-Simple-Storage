package com.obscura.storage.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;


import com.obscura.storage.block.entity.ExtractorBlockEntity;

/** Extractor: pulls matching items from the inventory in front into the network behind, a redstone signal stops it. */
public class ExtractorBlock extends AbstractFilterBlock {
	public ExtractorBlock() {
		super("extractor");
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ExtractorBlockEntity(pos, state);
	}
}
