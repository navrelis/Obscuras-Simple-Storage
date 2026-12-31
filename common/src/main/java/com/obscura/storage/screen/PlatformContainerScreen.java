package com.obscura.storage.screen;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import com.obscura.storage.client.DarkMode;
import com.obscura.storage.client.GuiStyle;

public abstract class PlatformContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {

	public PlatformContainerScreen(T p_97741_, Inventory p_97742_, Component p_97743_) {
		super(p_97741_, p_97742_, p_97743_);
	}

	// 1.19.2 repeats held keys in text fields only while a screen asks for it.
	@Override
	protected void init() {
		super.init();
		this.minecraft.keyboardHandler.setSendRepeatsToGui(true);
	}

	@Override
	public void removed() {
		super.removed();
		this.minecraft.keyboardHandler.setSendRepeatsToGui(false);
	}

	public int getGuiLeft() {
		return leftPos;
	}

	public int getGuiTop() {
		return topPos;
	}

	public Slot getSlotUnderMouse() {
		return this.hoveredSlot;
	}

	// 1.19.2 draws with a PoseStack; the screens of this mod keep 1.20's GuiGraphics signatures.
	@Override
	public void render(PoseStack pose, int mouseX, int mouseY, float partialTicks) {
		GuiGraphics st = new GuiGraphics(pose);
		render(st, mouseX, mouseY, partialTicks);
		for (var child : children()) {
			if (child instanceof TooltipWidget w && w.getTooltip() != null && w.isHovered(mouseX, mouseY)) {
				st.renderTooltip(font, font.split(w.getTooltip().text(), 170), mouseX, mouseY);
			}
		}
	}

	public void render(GuiGraphics st, int mouseX, int mouseY, float partialTicks) {
		super.render(st.pose(), mouseX, mouseY, partialTicks);
	}

	@Override
	protected void renderBg(PoseStack pose, float partialTicks, int mouseX, int mouseY) {
		renderBg(new GuiGraphics(pose), partialTicks, mouseX, mouseY);
	}

	protected abstract void renderBg(GuiGraphics st, float partialTicks, int mouseX, int mouseY);

	@Override
	protected void renderLabels(PoseStack pose, int mouseX, int mouseY) {
		renderLabels(new GuiGraphics(pose), mouseX, mouseY);
	}

	protected void renderLabels(GuiGraphics st, int mouseX, int mouseY) {
		// Light mode stays vanilla, so that mods and packs which recolour the labels still do
		if (!DarkMode.active()) {
			super.renderLabels(st.pose(), mouseX, mouseY);
			return;
		}
		st.drawString(font, title, titleLabelX, titleLabelY, GuiStyle.labelColor(), false);
		st.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, GuiStyle.labelColor(), false);
	}

	public void renderTooltip(GuiGraphics st, int mouseX, int mouseY) {
		super.renderTooltip(st.pose(), mouseX, mouseY);
	}

	public void renderBackground(GuiGraphics st) {
		super.renderBackground(st.pose());
	}

	public void renderBackground(GuiGraphics guiGraphics, int i, int j, float f) {
		renderBackground(guiGraphics);
	}

	protected static final ResourceLocation creativeInventoryTabs = new ResourceLocation("textures/gui/container/creative_inventory/tabs.png");
	public void drawScroll(GuiGraphics gr, int x, int y, boolean en) {
		gr.blit(creativeInventoryTabs, x, y, 232 + (en ? 0 : 12), 0, 12, 15);
	}
}
