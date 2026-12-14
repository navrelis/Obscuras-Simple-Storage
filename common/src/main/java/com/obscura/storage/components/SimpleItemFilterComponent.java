package com.obscura.storage.components;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/** Stored state of the Item Filter. {@code matchComp}: entries also match by NBT. */
public record SimpleItemFilterComponent(List<ItemStack> stacks, boolean matchComp, boolean allowList) {
}
