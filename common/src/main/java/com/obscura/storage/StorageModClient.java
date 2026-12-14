package com.obscura.storage;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

/** Client state both loaders share; only client code may load this class. */
public class StorageModClient {
	public static KeyMapping openTerm;
	public static KeyMapping toggleRestock;
	public static KeyMapping highlightNetwork;

	/** Lines the loader adds below every item tooltip. */
	public static Component[] tooltipExt = new Component[0];

	public static void setTooltip(Component... string) {
		tooltipExt = string;
	}

	public static void tooltip(String key, List<Component> tooltip, Object... args) {
		tooltip(key, true, tooltip, args);
	}

	public static void tooltip(String key, boolean shift, List<Component> tooltip, Object... args) {
		if(Screen.hasShiftDown()) {
			String[] sp = I18n.get("tooltip.simple_storage_remastered." + key, args).split("\\\\");
			for (int i = 0; i < sp.length; i++) {
				tooltip.add(Component.literal(sp[i]));
			}
		} else if(shift) {
			tooltip.add(Component.translatable("tooltip.simple_storage_remastered.hold_shift_for_info").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
		}
	}

	/**
	 * Contents of a filter item while CTRL (CMD on macOS) is held, otherwise the hint to hold it.
	 *
	 * @param entries one line per filtered item or tag
	 * @param warnEmptyAllow warn when an allow list is empty (it lets nothing through)
	 */
	public static void filterContentsTooltip(List<Component> tooltip, List<Component> entries, boolean allow, boolean warnEmptyAllow) {
		if(Screen.hasControlDown()) {
			tooltip.add(Component.translatable("tooltip.simple_storage_remastered.item_filter.contents"));
			if (entries.isEmpty()) {
				tooltip.add(Component.translatable("tooltip.simple_storage_remastered.item_filter.no_items"));
			} else {
				for (Component e : entries) {
					tooltip.add(Component.translatable("tooltip.simple_storage_remastered.item_filter.prefix", e));
				}
			}
			tooltip.add(Component.translatable(allow ? "tooltip.simple_storage_remastered.allowList_1" : "tooltip.simple_storage_remastered.allowList_0"));
			if (warnEmptyAllow && allow && entries.isEmpty()) {
				tooltip.add(Component.translatable("tooltip.simple_storage_remastered.empty_whitelist_warning").withStyle(ChatFormatting.RED));
			}
		} else {
			tooltip.add(Component.translatable("tooltip.simple_storage_remastered.hold_control_for_details", Minecraft.ON_OSX ? "CMD" : "CTRL").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
		}
	}
}
