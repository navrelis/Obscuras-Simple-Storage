package com.obscura.storage.client;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** The GUI drawing calls, which name a render pipeline since 1.21.6. */
public final class Draw {
	private Draw() {}

	/** A part of a 256x256 texture. */
	public static void blit(GuiGraphicsExtractor st, Identifier texture, int x, int y, int u, int v, int width, int height) {
		blit(st, texture, x, y, u, v, width, height, 256, 256);
	}

	public static void blit(GuiGraphicsExtractor st, Identifier texture, int x, int y, int u, int v, int width, int height, int textureWidth, int textureHeight) {
		st.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight);
	}

	public static void sprite(GuiGraphicsExtractor st, Identifier sprite, int x, int y, int width, int height) {
		st.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
	}

	public static void sprite(GuiGraphicsExtractor st, Identifier sprite, int x, int y, int width, int height, int color) {
		st.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, color);
	}

	/** The highlight of a slot that is no container slot, as vanilla drew it up to 1.21.1. */
	public static void slotHighlight(GuiGraphicsExtractor st, int x, int y) {
		st.fillGradient(x, y, x + 16, y + 16, 0x80FFFFFF, 0x80FFFFFF);
	}
}
