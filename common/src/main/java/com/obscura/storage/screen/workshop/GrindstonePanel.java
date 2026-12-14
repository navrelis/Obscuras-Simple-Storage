package com.obscura.storage.screen.workshop;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.GrindstoneMenu;

/** The grindstone: vanilla's cross when the inputs give no result. */
public class GrindstonePanel implements WorkshopPanel {
	private static final ResourceLocation ERROR = ResourceLocation.withDefaultNamespace("container/grindstone/error");
	private final GrindstoneMenu grindstone;

	public GrindstonePanel(GrindstoneMenu grindstone) {
		this.grindstone = grindstone;
	}

	@Override
	public void render(GuiGraphics st, int x, int y, int mouseX, int mouseY) {
		if ((grindstone.getSlot(0).hasItem() || grindstone.getSlot(1).hasItem()) && !grindstone.getSlot(2).hasItem())
			st.blitSprite(ERROR, x + 92, y + 129, 28, 21);
	}
}
