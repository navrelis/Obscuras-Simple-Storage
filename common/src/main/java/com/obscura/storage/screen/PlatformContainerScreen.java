package com.obscura.storage.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

public abstract class PlatformContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> implements IScreen {

	public PlatformContainerScreen(T p_97741_, Inventory p_97742_, Component p_97743_) {
		super(p_97741_, p_97742_, p_97743_);
	}

	public int getGuiLeft() {
		return leftPos;
	}

	public int getGuiTop() {
		return topPos;
	}

	public Slot getSlotUnderMouse() {
		return hoveredSlot();
	}

	/** The menu slot under the mouse, without the stand-ins {@link #getSlotUnderMouse()} may add. */
	protected Slot hoveredSlot() {
		SlotWidget widget = getHoveredSlot();
		return widget != null ? widget.slot() : null;
	}

	/** Slot widgets take their position once, but the terminals move their slots afterwards. */
	@Override
	protected void extractSlots(GuiGraphicsExtractor st) {
		for (GuiEventListener child : children()) {
			if (child instanceof SlotGroup group) {
				for (SlotWidget widget : group.children())widget.setPosition(leftPos + widget.slot().x - 1, topPos + widget.slot().y - 1);
			}
		}
		super.extractSlots(st);
	}
}
