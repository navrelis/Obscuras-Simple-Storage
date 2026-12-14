package com.obscura.storage.block;

import com.obscura.storage.item.ListTooltip;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.mojang.serialization.MapCodec;

import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.client.ClientUtil;

public class StorageTerminalBlock extends AbstractStorageTerminalBlock implements ListTooltip {
	public static final MapCodec<StorageTerminalBlock> CODEC = ChestBlock.simpleCodec(properties -> new StorageTerminalBlock());

	public StorageTerminalBlock() {
		super();
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new StorageTerminalBlockEntity(pos, state);
	}

	@Override
	public void appendTooltip(ItemStack itemStack, TooltipContext tooltipContext, List<Component> tooltip,
			TooltipFlag tooltipFlag) {
		ClientUtil.tooltip("storage_terminal", tooltip);
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}
}
