package com.obscura.storage.screen;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

import com.obscura.storage.client.DarkMode;
import com.obscura.storage.client.GuiStyle;

public abstract class PlatformContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> implements IScreen {

	public PlatformContainerScreen(T p_97741_, Inventory p_97742_, Component p_97743_) {
		super(p_97741_, p_97742_, p_97743_);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor st, int mouseX, int mouseY) {
		// Light mode stays vanilla, so that mods and packs which recolour the labels still do
		if (!DarkMode.active()) {
			super.extractLabels(st, mouseX, mouseY);
			return;
		}
		st.text(font, title, titleLabelX, titleLabelY, GuiStyle.labelColor(), false);
		st.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, GuiStyle.labelColor(), false);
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
}
