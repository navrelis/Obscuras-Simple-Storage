package com.obscura.storage.block;

import com.obscura.storage.item.ListTooltip;
import com.obscura.storage.platform.RegistryIds;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import com.obscura.storage.Content;
import com.obscura.storage.client.ClientUtil;

public class TrimBlock extends Block implements IPaintable, ListTooltip {

	public TrimBlock() {
		super(RegistryIds.block().mapColor(MapColor.WOOD).sound(BlockSoundSets.WOOD).strength(3));
	}

	@Override
	public void appendTooltip(ItemStack itemStack, TooltipContext tooltipContext, List<Component> tooltip,
			TooltipFlag tooltipFlag) {
		tooltip.add(Component.translatable("tooltip.simple_storage_remastered.paintable"));
		ClientUtil.tooltip("trim", tooltip);
	}

	@Override
	public boolean paint(Level world, BlockPos pos, BlockState to) {
		world.setBlockAndUpdate(pos, Content.paintedTrim.get().defaultBlockState());
		return Content.paintedTrim.get().paint(world, pos, to);
	}
}
