package com.obscura.storage.item;

import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.obscura.storage.platform.RegistryIds;
import java.util.List;
import java.util.function.BooleanSupplier;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import com.obscura.storage.client.ClientUtil;
import com.obscura.storage.inventory.filter.ItemFilter;
import com.obscura.storage.inventory.filter.PolyFilter;
import com.obscura.storage.util.BlockFaceReference;

public class PolyFilterItem extends Item implements IItemFilter, ListTooltip {

	public PolyFilterItem() {
		super(RegistryIds.item().stacksTo(1));
	}

	@Override
	public void appendTooltip(ItemStack itemStack, TooltipContext tooltipContext, List<Component> tooltip,
			TooltipFlag tooltipFlag) {
		ClientUtil.tooltip("poly_item_filter", tooltip);
	}

	@Override
	public ItemFilter createFilter(BlockFaceReference face, ItemStack stack) {
		return new PolyFilter(face);
	}

	@Override
	public void openGui(ItemStack is, Player player, BooleanSupplier isValid, Runnable refresh) {
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
		ListTooltip.add(this, stack, context, out, flag);
	}
}
