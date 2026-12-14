package com.obscura.storage.screen;

import com.obscura.storage.client.ClientUtil;
import net.minecraft.client.input.MouseButtonEvent;
import com.obscura.storage.client.Draw;
import java.util.Locale;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import com.obscura.storage.client.GuiStyle;
import com.obscura.storage.StorageMod;
import com.obscura.storage.item.IItemFilter;
import com.obscura.storage.menu.InventoryConfiguratorMenu;
import net.minecraft.world.inventory.Slot;
import com.obscura.storage.menu.slot.ItemFilterSlot;
import com.obscura.storage.screen.widget.EnumCycleButton;
import com.obscura.storage.screen.widget.IconButton;
import com.obscura.storage.screen.widget.ToggleButton;
import com.obscura.storage.util.Priority;

public class InventoryConfiguratorScreen extends PlatformContainerScreen<InventoryConfiguratorMenu> {
	private static final Identifier GUI_TEXTURES = GuiStyle.sheet("inventory_configurator");
	protected EnumCycleButton<Priority> buttonPriority;
	protected EnumCycleButton<Direction> buttonSide;
	protected IconButton buttonAddConnected, buttonRemoveAll, buttonRemoveFilter;
	protected ToggleButton buttonSkip, buttonKeepLast;

	public InventoryConfiguratorScreen(InventoryConfiguratorMenu menu, Inventory p_97742_, Component p_97743_) {
		super(menu, p_97742_, p_97743_);
	}

	@Override
	protected void init() {
		super.init();

		buttonPriority = addRenderableWidget(new EnumCycleButton<>(leftPos - 18, topPos + 5, Component.translatable("narrator.simple_storage_remastered.priority"), "priority", Priority.VALUES, n -> {
			buttonPriority.setState(n);
			click(n.ordinal() << 3);
		}));

		buttonAddConnected = addRenderableWidget(new IconButton(leftPos - 18, topPos + 5 + 18, Component.translatable("narrator.simple_storage_remastered.add"), GuiStyle.sprite("icons/add"), b -> {
			click(1);
		}));
		buttonAddConnected.setTooltip(Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.inv_config.add_connected")));

		buttonRemoveAll = addRenderableWidget(new IconButton(leftPos - 18, topPos + 5 + 18 * 2, Component.translatable("narrator.simple_storage_remastered.removeAll"), GuiStyle.sprite("icons/deny"), b -> {
			click(2);
		}));
		buttonRemoveAll.setTooltip(Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.inv_config.remove_all_connected")));

		buttonSide = addRenderableWidget(new EnumCycleButton<>(leftPos - 18, topPos + 5 + 18 * 3, Component.translatable("narrator.simple_storage_remastered.side"), "side", Direction.values(), n -> {
			buttonSide.setState(n);
			click((n.ordinal() << 3) | 3);
		}));

		buttonSkip = addRenderableWidget(ToggleButton.builder(leftPos - 18, topPos + 5 + 18 * 4).
				name(Component.translatable("narrator.simple_storage_remastered.skip")).
				iconOff(GuiStyle.sprite("icons/include_inv")).
				iconOn(GuiStyle.sprite("icons/skip_inv")).
				build(s -> {
					click(((s ? 1 : 0) << 3) | 4);
				}));
		buttonSkip.setTooltip(
				Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.inv_config.include")),
				Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.inv_config.skip")));

		buttonKeepLast = addRenderableWidget(ToggleButton.builder(leftPos - 18, topPos + 5 + 18 * 5).
				name(Component.translatable("narrator.simple_storage_remastered.skip")).
				iconOff(GuiStyle.sprite("icons/keep_last_off")).
				iconOn(GuiStyle.sprite("icons/keep_last_1")).
				build(s -> {
					click(((s ? 1 : 0) << 3) | 5);
				}));
		buttonKeepLast.setTooltip(
				Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.keepLast_off")),
				Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.keepLast_on")));

		buttonPriority.tooltipFactory = s -> Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.priority_" + s.name().toLowerCase(Locale.ROOT)));
		buttonSide.tooltipFactory = s -> Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.side_" + s.name().toLowerCase(Locale.ROOT)));

		buttonRemoveFilter = addRenderableWidget(new IconButton(leftPos + imageWidth - 22, topPos - 22, Component.translatable("narrator.simple_storage_remastered.removeFilter"), GuiStyle.sprite("icons/deny"), b -> {
			click(7);
		}));
		buttonRemoveFilter.setTooltip(Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.inv_config.remove_filter")));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor matrixStack) {
		int mouseX = matrixStack.mouseX(), mouseY = matrixStack.mouseY();
		float partialTicks = matrixStack.partialTicks();
		buttonPriority.setState(menu.priority);
		buttonSide.setState(menu.side);
		buttonSkip.setState(menu.skip);
		buttonKeepLast.setState(menu.keepLast);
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

	private void click(int id) {
		this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double x = event.x(), y = event.y();
		int btn = ClientUtil.button(event.button());
		Slot hoveredSlot = hoveredSlot();
		if (btn == 1 && hoveredSlot instanceof ItemFilterSlot && hoveredSlot.getItem().getItem() instanceof IItemFilter) {
			click((hoveredSlot.index << 3) | 6);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void getExclusionAreas(Consumer<Box> consumer) {
		consumer.accept(new Box(leftPos - 20, topPos, 25, 110));
	}
}
