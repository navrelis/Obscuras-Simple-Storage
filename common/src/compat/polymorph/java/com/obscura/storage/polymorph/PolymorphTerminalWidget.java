package com.obscura.storage.polymorph;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import com.illusivesoulworks.polymorph.api.client.PolymorphWidgets;
import com.illusivesoulworks.polymorph.api.client.widgets.PlayerRecipesWidget;

import com.obscura.storage.menu.CraftingTerminalMenu;
import com.obscura.storage.screen.CraftingTerminalScreen;

public class PolymorphTerminalWidget extends PlayerRecipesWidget {
	protected final CraftingTerminalMenu menu;

	public PolymorphTerminalWidget(CraftingTerminalScreen containerScreen) {
		super(containerScreen, containerScreen.getMenu().getCraftingResultSlot());
		menu = containerScreen.getMenu();
	}

	@Override
	public void selectRecipe(Identifier resourceLocation) {
		super.selectRecipe(resourceLocation);
		var mc = Minecraft.getInstance();
		mc.level.getRecipeManager().byKey(resourceLocation).ifPresent(recipe -> {
			mc.gameMode.handleInventoryButtonClick((this.menu).containerId, 1);
		});
	}

	@Override
	public void initChildWidgets() {
		var mc = Minecraft.getInstance();
		mc.gameMode.handleInventoryButtonClick((this.menu).containerId, 1);
		super.initChildWidgets();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float renderPartialTicks) {
		resetWidgetOffsets();

		super.extractRenderState(guiGraphics, mouseX, mouseY, renderPartialTicks);
	}

	public static void register() {
		PolymorphWidgets.getInstance().registerWidget(screen -> {
			if (screen instanceof CraftingTerminalScreen s) {
				return new PolymorphTerminalWidget(s);
			}

			return null;
		});
	}
}
