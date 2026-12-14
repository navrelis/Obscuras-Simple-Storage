package com.obscura.storage.screen;

import com.obscura.storage.client.Draw;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import com.obscura.storage.client.GuiStyle;
import com.obscura.storage.StorageMod;
import com.obscura.storage.menu.ItemFilterMenu;
import com.obscura.storage.screen.widget.ToggleButton;

public class ItemFilterScreen extends AbstractFilteredScreen<ItemFilterMenu> {
	private static final Identifier GUI_TEXTURES = GuiStyle.sheet("item_filter");

	private ToggleButton buttonAllowList, buttonMatchNBT;

	public ItemFilterScreen(ItemFilterMenu container, Inventory playerInventory, Component textComponent) {
		super(container, playerInventory, textComponent);
	}

	@Override
	protected void init() {
		super.init();
		//this.titleX = (this.xSize - this.font.getStringPropertyWidth(this.title)) / 2;

		buttonAllowList = addRenderableWidget(ToggleButton.builder(leftPos - 18, topPos + 5).
				iconOff(GuiStyle.sprite("icons/deny")).
				iconOn(GuiStyle.sprite("icons/allow")).
				build(s -> click(1, s)));
		buttonAllowList.setTooltip(Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.denyList")), Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.allowList")));

		buttonMatchNBT = addRenderableWidget(ToggleButton.builder(leftPos - 18, topPos + 5 + 18).
				iconOff(GuiStyle.sprite("icons/match_tag_off")).
				iconOn(GuiStyle.sprite("icons/match_tag_on")).
				build(s -> click(0, s)));
		buttonMatchNBT.setTooltip(Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.matchNBT_off")), Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.matchNBT_on")));
	}

	private void click(int id, boolean val) {
		this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, (id << 1) | (val ? 1 : 0));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor matrixStack) {
		int mouseX = matrixStack.mouseX(), mouseY = matrixStack.mouseY();
		float partialTicks = matrixStack.partialTicks();
		buttonMatchNBT.setState(menu.matchNBT);
		buttonAllowList.setState(menu.allowList);
		super.extractRenderState(matrixStack);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor matrixStack) {
		int x = matrixStack.mouseX(), y = matrixStack.mouseY();
		float partialTicks = matrixStack.partialTicks();
		super.extractBackground(matrixStack);
		int i = (this.width - this.imageWidth) / 2;
		int j = (this.height - this.imageHeight) / 2;
		Draw.blit(matrixStack, GUI_TEXTURES, i, j, 0, 0, this.imageWidth, this.imageHeight);
	}

	@Override
	public void getExclusionAreas(Consumer<Box> consumer) {
		consumer.accept(new Box(leftPos - 20, topPos, 25, 40));
	}
}
