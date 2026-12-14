package com.obscura.storage.screen;

/** A widget with a {@link Tooltip}; {@link PlatformContainerScreen} draws it after everything else. */
public interface TooltipWidget {
	Tooltip getTooltip();

	boolean isHovered(int mouseX, int mouseY);
}
