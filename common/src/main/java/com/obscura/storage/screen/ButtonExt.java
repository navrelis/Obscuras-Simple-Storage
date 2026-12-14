package com.obscura.storage.screen;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class ButtonExt extends Button implements TooltipWidget {
	private Tooltip tooltip;

	public ButtonExt(int x, int y, int w, int h, Component text, OnPress onPress) {
		super(x, y, w, h, text, onPress);
	}

	public int getYImage(boolean hov) {
		int i = 1;
		if (!this.active) {
			i = 0;
		} else if (this.isHoveredOrFocused()) {
			i = 2;
		}
		return i;
	}

	@Override
	public void renderButton(PoseStack pose, int mouseX, int mouseY, float pt) {
		renderWidget(new GuiGraphics(pose), mouseX, mouseY, pt);
	}

	protected void renderWidget(GuiGraphics st, int mouseX, int mouseY, float pt) {
		super.renderButton(st.pose(), mouseX, mouseY, pt);
	}

	public int getX() {
		return x;
	}

	public int getY() {
		return y;
	}

	public void setX(int x) {
		this.x = x;
	}

	public void setY(int y) {
		this.y = y;
	}

	public void setPosition(int x, int y) {
		this.x = x;
		this.y = y;
	}

	public boolean isHovered() {
		return isHovered;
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
