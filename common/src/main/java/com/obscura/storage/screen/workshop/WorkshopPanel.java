package com.obscura.storage.screen.workshop;

import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;

/** The drawn parts of one mode's work area (the slots are the menu's). Coordinates are relative to the panel's top left. */
public interface WorkshopPanel {
	/** Called when the screen is laid out; x/y is the panel's top left (tall mode moves it down). */
	default void init(int x, int y) {}

	/** Adds the panel's widgets (text fields) to the screen, called on every layout. */
	default void addWidgets(int x, int y, Consumer<AbstractWidget> add) {}

	/** A key while {@link #isTyping()}. */
	default boolean keyPressed(int key, int scan, int mods) {
		return false;
	}

	void extractRenderState(GuiGraphicsExtractor st, int x, int y, int mouseX, int mouseY);

	default void extractTooltip(GuiGraphicsExtractor st, int x, int y, int mouseX, int mouseY) {}

	default boolean mouseClicked(int x, int y, double mouseX, double mouseY, int button) {
		return false;
	}

	default boolean mouseScrolled(int x, int y, double mouseX, double mouseY, double delta) {
		return false;
	}

	default boolean mouseDragged(int x, int y, double mouseX, double mouseY) {
		return false;
	}

	default void tick() {}

	/** Whether the panel takes the key presses (a text field has focus). */
	default boolean isTyping() {
		return false;
	}
}
