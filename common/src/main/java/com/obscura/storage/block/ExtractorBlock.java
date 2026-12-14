package com.obscura.storage.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.mojang.serialization.MapCodec;

import com.obscura.storage.block.entity.ExtractorBlockEntity;

/** Extractor: pulls matching items from the inventory in front into the network behind, a redstone signal stops it. */
public class ExtractorBlock extends AbstractFilterBlock {
	public static final MapCodec<ExtractorBlock> CODEC = ChestBlock.simpleCodec(properties -> new ExtractorBlock());

	public ExtractorBlock() {
		super("extractor");
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ExtractorBlockEntity(pos, state);
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}
}
