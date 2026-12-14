package com.obscura.storage.screen.widget;

import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.util.ARGB;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import com.obscura.storage.client.GuiStyle;
import com.obscura.storage.StorageMod;

public class IconButton extends Button {
	protected static final WidgetSprites SPRITES = new WidgetSprites(
			GuiStyle.sprite("widget/slot_button"),
			GuiStyle.sprite("widget/slot_button_disabled"),
			GuiStyle.sprite("widget/slot_button_hovered")
			);

	protected Component name;
	protected Identifier icon;

	public IconButton(int x, int y, Component name, Identifier icon, OnPress pressable) {
		super(x, y, 16, 16, Component.empty(), pressable, Button.DEFAULT_NARRATION);
		this.name = name;
		this.icon = icon;
	}

	/**
	 * Draws this button to the screen.
	 */
	@Override
	public void extractContents(GuiGraphicsExtractor st) {
		int mouseX = st.mouseX(), mouseY = st.mouseY();
		float pt = st.partialTicks();
		if (this.visible) {
			int x = getX();
			int y = getY();
			this.isHovered = mouseX >= x && mouseY >= y && mouseX < x + this.width && mouseY < y + this.height;
			st.blitSprite(GuiPipeline.TEXTURED, SPRITES.get(this.active, this.isHighlighted()), this.getX(), this.getY(), this.getWidth(), this.getHeight(), ARGB.white(this.alpha));
			drawIcon(st, mouseX, mouseY, pt);
		}
	}

	protected void drawIcon(GuiGraphicsExtractor st, int mouseX, int mouseY, float pt) {
		st.blitSprite(GuiPipeline.TEXTURED, getIcon(), this.getX(), this.getY(), this.getWidth(), this.getHeight(), iconColor());
	}

	protected int iconColor() {
		return ARGB.white(this.alpha);
	}

	public Identifier getIcon() {
		return icon;
	}
}
