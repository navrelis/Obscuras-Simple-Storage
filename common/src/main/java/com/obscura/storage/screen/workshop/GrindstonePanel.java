package com.obscura.storage.screen.workshop;

import com.obscura.storage.screen.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.GrindstoneMenu;

/** The grindstone: vanilla's cross when the inputs give no result. */
public class GrindstonePanel implements WorkshopPanel {
	/** Vanilla's grindstone texture, the cross at u 176. */
	private static final ResourceLocation BG = new ResourceLocation("textures/gui/container/grindstone.png");
	private final GrindstoneMenu grindstone;

	public GrindstonePanel(GrindstoneMenu grindstone) {
		this.grindstone = grindstone;
	}

	@Override
	public void render(GuiGraphics st, int x, int y, int mouseX, int mouseY) {
		if ((grindstone.getSlot(0).hasItem() || grindstone.getSlot(1).hasItem()) && !grindstone.getSlot(2).hasItem())
			st.blit(BG, x + 92, y + 129, 176, 0, 28, 21);
	}
}
