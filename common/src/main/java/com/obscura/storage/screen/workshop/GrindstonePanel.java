package com.obscura.storage.screen.workshop;

import com.obscura.storage.client.Draw;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.GrindstoneMenu;

/** The grindstone: vanilla's cross when the inputs give no result. */
public class GrindstonePanel implements WorkshopPanel {
	private static final Identifier ERROR = Identifier.withDefaultNamespace("container/grindstone/error");
	private final GrindstoneMenu grindstone;

	public GrindstonePanel(GrindstoneMenu grindstone) {
		this.grindstone = grindstone;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor st, int x, int y, int mouseX, int mouseY) {
		if ((grindstone.getSlot(0).hasItem() || grindstone.getSlot(1).hasItem()) && !grindstone.getSlot(2).hasItem())
			Draw.sprite(st, ERROR, x + 92, y + 129, 28, 21);
	}
}
