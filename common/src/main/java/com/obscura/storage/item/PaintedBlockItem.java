package com.obscura.storage.item;

import com.obscura.storage.platform.RegistryIds;
import com.obscura.storage.components.StackData;
import java.util.function.Function;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;


public class PaintedBlockItem extends TooltipBlockItem {

	public static Function<Block, Item> makeHidden() {
		return b -> new PaintedBlockItem(b, RegistryIds.blockItem());
	}

	public static Function<Block, Item> make() {
		return b -> new PaintedBlockItem(b, RegistryIds.blockItem());
	}

	private PaintedBlockItem(Block block, Item.Properties p) {
		super(block, p);
	}

	@Override
	public Component getName(ItemStack is) {
		MutableComponent tc = (MutableComponent) super.getName(is);
		BlockState st = StackData.get(is, StackData.PAINT);
		if (st != null) {
			tc.append(" (");
			tc.append(st.getBlock().getName().withStyle(ChatFormatting.GREEN));
			tc.append(")");
		}
		return tc;
	}

}
