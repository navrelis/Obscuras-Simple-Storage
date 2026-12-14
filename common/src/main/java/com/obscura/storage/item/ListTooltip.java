package com.obscura.storage.item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** An item or block that writes its tooltip into a list, as vanilla asked for it up to 1.21.4. */
public interface ListTooltip {
	void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag);

	static void add(Object source, ItemStack stack, Item.TooltipContext context, Consumer<Component> out, TooltipFlag flag) {
		if (source instanceof ListTooltip t) {
			List<Component> lines = new ArrayList<>();
			t.appendTooltip(stack, context, lines, flag);
			lines.forEach(out);
		}
	}
}
