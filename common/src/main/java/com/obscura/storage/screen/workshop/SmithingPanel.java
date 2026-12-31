package com.obscura.storage.screen.workshop;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.client.GuiStyle;

/** The smithing table's label and a large preview of the result. */
public class SmithingPanel implements WorkshopPanel {
	private static final Component LABEL = Component.translatable("container.upgrade");
	private final SmithingMenu smithing;
	private final Font font;

	public SmithingPanel(SmithingMenu smithing, Font font) {
		this.smithing = smithing;
		this.font = font;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor st, int x, int y, int mouseX, int mouseY) {
		st.text(font, LABEL, x + 26, y + 114, GuiStyle.labelColor(), false);
		ItemStack result = smithing.getSlot(3).getItem();
		if (result.isEmpty())return;
		st.pose().pushMatrix();
		st.pose().translate(x + 120 + 24.5F - 16, y + 111 + 28 - 16);
		st.pose().scale(2, 2);
		st.item(result, 0, 0);
		st.pose().popMatrix();
	}
}
