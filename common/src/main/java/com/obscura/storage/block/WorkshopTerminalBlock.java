package com.obscura.storage.block;

import com.obscura.storage.item.ListTooltip;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.mojang.serialization.MapCodec;

import com.obscura.storage.block.entity.WorkshopTerminalBlockEntity;
import com.obscura.storage.client.ClientUtil;

/** A Crafting Terminal that also holds an anvil, smithing table, stonecutter, grindstone, enchanting table and ender chest. */
public class WorkshopTerminalBlock extends CraftingTerminalBlock implements ListTooltip {
	public static final MapCodec<WorkshopTerminalBlock> CODEC = ChestBlock.simpleCodec(properties -> new WorkshopTerminalBlock());

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new WorkshopTerminalBlockEntity(pos, state);
	}

	@Override
	public void appendTooltip(ItemStack itemStack, TooltipContext tooltipContext, List<Component> tooltip,
			TooltipFlag tooltipFlag) {
		ClientUtil.tooltip("workshop_terminal", tooltip);
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}
}
