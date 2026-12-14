package com.obscura.storage.screen;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

/** An AbstractWidget with 1.20's methods. */
public abstract class PlatformWidget extends AbstractWidget implements TooltipWidget {
	private Tooltip tooltip;

	public PlatformWidget(int x, int y, int w, int h, Component text) {
		super(x, y, w, h, text);
	}

	@Override
	public void renderButton(PoseStack pose, int mouseX, int mouseY, float pt) {
		renderWidget(new GuiGraphics(pose), mouseX, mouseY, pt);
	}

	protected abstract void renderWidget(GuiGraphics st, int mouseX, int mouseY, float pt);

	public int getX() {
		return x;
	}

	public int getY() {
		return y;
	}

	public void setPosition(int x, int y) {
		this.x = x;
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
