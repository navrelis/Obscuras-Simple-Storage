package com.obscura.storage.block;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;


import com.obscura.storage.block.entity.DisposalBlockEntity;

/** Disposal: destroys matching items from the source for good and counts them. Starts paused, a redstone signal stops it. */
public class DisposalBlock extends AbstractFilterBlock {
	public DisposalBlock() {
		super("disposal");
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new DisposalBlockEntity(pos, state);
	}

	@Override
	public void appendTooltip(ItemStack itemStack, TooltipContext tooltipContext, List<Component> tooltip,
			TooltipFlag tooltipFlag) {
		// Always visible, not only with Shift held
		tooltip.add(Component.translatable("tooltip.simple_storage_remastered.disposal.warning").withStyle(ChatFormatting.RED));
		super.appendTooltip(itemStack, tooltipContext, tooltip, tooltipFlag);
	}
}
