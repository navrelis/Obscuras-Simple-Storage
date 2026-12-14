package com.obscura.storage.screen;

import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** The methods of 1.20's GuiGraphics that the mod uses, over the PoseStack of 1.19.2. */
public class GuiGraphics {
	private final PoseStack pose;

	public GuiGraphics(PoseStack pose) {
		this.pose = pose;
	}

	public PoseStack pose() {
		return pose;
	}

	public void setColor(float r, float g, float b, float a) {
		RenderSystem.setShaderColor(r, g, b, a);
	}

	public void fill(int x1, int y1, int x2, int y2, int color) {
		GuiComponent.fill(pose, x1, y1, x2, y2, color);
	}

	public void blit(ResourceLocation texture, int x, int y, int u, int v, int w, int h) {
		blit(texture, x, y, u, v, w, h, 256, 256);
	}

	public void blit(ResourceLocation texture, int x, int y, int u, int v, int w, int h, int texWidth, int texHeight) {
		RenderSystem.setShaderTexture(0, texture);
		GuiComponent.blit(pose, x, y, u, v, w, h, texWidth, texHeight);
	}

	public void blit(int x, int y, int z, int w, int h, TextureAtlasSprite sprite, float r, float g, float b, float a) {
		RenderSystem.setShaderTexture(0, sprite.atlas().location());
		RenderSystem.enableBlend();
		RenderSystem.setShaderColor(r, g, b, a);
		GuiComponent.blit(pose, x, y, z, w, h, sprite);
		RenderSystem.setShaderColor(1, 1, 1, 1);
		RenderSystem.disableBlend();
	}

	public void drawString(Font font, String text, int x, int y, int color) {
		drawString(font, text, x, y, color, true);
	}

	public void drawString(Font font, String text, int x, int y, int color, boolean shadow) {
		if (shadow)font.drawShadow(pose, text, x, y, color);
		else font.draw(pose, text, x, y, color);
	}

	public void drawString(Font font, Component text, int x, int y, int color) {
		drawString(font, text, x, y, color, true);
	}

	public void drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
		drawString(font, text.getVisualOrderText(), x, y, color, shadow);
	}

	public void drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
		if (shadow)font.drawShadow(pose, text, x, y, color);
		else font.draw(pose, text, x, y, color);
	}

	public void drawCenteredString(Font font, Component text, int x, int y, int color) {
		GuiComponent.drawCenteredString(pose, font, text, x, y, color);
	}

	public void drawWordWrap(Font font, FormattedText text, int x, int y, int width, int color) {
		for (FormattedCharSequence line : font.split(text, width)) {
			font.draw(pose, line, x, y, color);
			y += font.lineHeight;
		}
	}

	public void drawCenteredString(Font font, String text, int x, int y, int color) {
		GuiComponent.drawCenteredString(pose, font, text, x, y, color);
	}

	/** 1.20's button text: centered, scrolling back and forth when it does not fit. */
	public void drawScrollingString(Font font, Component text, int minX, int minY, int maxX, int maxY, int color) {
		int width = font.width(text), y = (minY + maxY - 9) / 2 + 1, space = maxX - minX;
		if (width <= space) {
			drawCenteredString(font, text, (minX + maxX) / 2, y, color);
			return;
		}
		int over = width - space;
		double seconds = Util.getMillis() / 1000.0, period = Math.max(over * 0.5, 3.0);
		double phase = Math.sin(Math.PI / 2 * Math.cos(Math.PI * 2 * seconds / period)) / 2 + 0.5;
		GuiComponent.enableScissor(minX, minY, maxX, maxY);
		drawString(font, text, minX - (int) (phase * over), y, color);
		GuiComponent.disableScissor();
	}

	public void renderOutline(int x, int y, int w, int h, int color) {
		fill(x, y, x + w, y + 1, color);
		fill(x, y + h - 1, x + w, y + h, color);
		fill(x, y + 1, x + 1, y + h - 1, color);
		fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	public void renderItem(ItemStack stack, int x, int y) {
		withPose(() -> Minecraft.getInstance().getItemRenderer().renderAndDecorateItem(stack, x, y));
	}

	public void renderItemDecorations(Font font, ItemStack stack, int x, int y) {
		renderItemDecorations(font, stack, x, y, null);
	}

	public void renderItemDecorations(Font font, ItemStack stack, int x, int y, String text) {
		withPose(() -> Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(font, stack, x, y, text));
	}

	/** The item renderer draws with the model view stack only, so the pose goes there for the call. */
	private void withPose(Runnable render) {
		PoseStack modelView = RenderSystem.getModelViewStack();
		modelView.pushPose();
		modelView.mulPoseMatrix(pose.last().pose());
		RenderSystem.applyModelViewMatrix();
		render.run();
		modelView.popPose();
		RenderSystem.applyModelViewMatrix();
		RenderSystem.enableDepthTest();
	}

	public void renderTooltip(Font font, ItemStack stack, int x, int y) {
		var screen = Minecraft.getInstance().screen;
		if (screen != null)screen.renderComponentTooltip(pose, screen.getTooltipFromItem(stack), x, y);
	}

	public void renderTooltip(Font font, Component text, int x, int y) {
		var screen = Minecraft.getInstance().screen;
		if (screen != null)screen.renderTooltip(pose, text, x, y);
	}

	public void renderTooltip(Font font, List<FormattedCharSequence> lines, int x, int y) {
		var screen = Minecraft.getInstance().screen;
		if (screen != null)screen.renderTooltip(pose, lines, x, y);
	}

	public void renderComponentTooltip(Font font, List<Component> lines, int x, int y) {
		Minecraft mc = Minecraft.getInstance();
		Screen screen = mc.screen;
		if (screen == null) {
			// 1.19.2 draws tooltips from a Screen only; this one serves the HUD.
			int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
			if (hudTooltips.width != w || hudTooltips.height != h)hudTooltips.init(mc, w, h);
			screen = hudTooltips;
		}
		screen.renderComponentTooltip(pose, lines, x, y);
	}

	private static final Screen hudTooltips = new Screen(Component.empty()) {};
}
