package com.obscura.storage.item;

import java.util.function.BooleanSupplier;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.util.BlockFaceReference;
import com.obscura.storage.inventory.filter.ItemFilter;

public interface IItemFilter {
	ItemFilter createFilter(BlockFaceReference from, ItemStack stack);

	default void openGui(ItemStack stack, Player player, BooleanSupplier isValid, Runnable refresh) {
	}
}
