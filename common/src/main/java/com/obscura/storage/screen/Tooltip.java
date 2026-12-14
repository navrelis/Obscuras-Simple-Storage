package com.obscura.storage.screen;

import net.minecraft.network.chat.Component;

/** 1.20's widget tooltip: the text a {@link TooltipWidget} shows while hovered. */
public record Tooltip(Component text) {

	public static Tooltip create(Component text) {
		return new Tooltip(text);
	}
}
