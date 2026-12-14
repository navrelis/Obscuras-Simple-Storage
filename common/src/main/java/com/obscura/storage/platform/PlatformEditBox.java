package com.obscura.storage.platform;

import com.obscura.storage.screen.Tooltip;
import com.obscura.storage.screen.TooltipWidget;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class PlatformEditBox extends EditBox implements TooltipWidget {
	private Tooltip tooltip;

	public PlatformEditBox(Font font, int i, int j, int k, int l, Component component) {
		super(font, i, j, k, l, component);
	}

	public int getX() {
		return x;
	}

	public int getY() {
		return y;
	}

	public void setY(int y) {
		this.y = y;
	}

	public void setTooltip(Tooltip tooltip) {
		this.tooltip = tooltip;
	}

	@Override
	public Tooltip getTooltip() {
		return tooltip;
	}

	@Override
	public boolean isHovered(int mouseX, int mouseY) {
		return visible && mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
	}
}
