package com.obscura.storage.block;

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
public class WorkshopTerminalBlock extends CraftingTerminalBlock {
	public static final MapCodec<WorkshopTerminalBlock> CODEC = ChestBlock.simpleCodec(properties -> new WorkshopTerminalBlock());

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new WorkshopTerminalBlockEntity(pos, state);
	}

	@Override
	public void appendHoverText(ItemStack itemStack, TooltipContext tooltipContext, List<Component> tooltip,
			TooltipFlag tooltipFlag) {
		ClientUtil.tooltip("workshop_terminal", tooltip);
	}

	@Override
	public void onRemove(BlockState state, Level world, BlockPos pos, BlockState state2, boolean flag) {
		if (!state.is(state2.getBlock()) && world.getBlockEntity(pos) instanceof WorkshopTerminalBlockEntity te) {
			Containers.dropContents(world, pos, te.getUpgrades());
			Containers.dropContents(world, pos, te.getBookshelves());
		}
		super.onRemove(state, world, pos, state2, flag);
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}
}
