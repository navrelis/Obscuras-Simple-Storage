package com.obscura.storage.screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import com.obscura.storage.menu.ExporterMenu;
import com.obscura.storage.network.NetworkHandler;
import com.obscura.storage.screen.widget.EnumCycleButton;
import com.obscura.storage.util.FilterAmount;
import com.obscura.storage.util.FilterBlockLogic;

public class ExporterScreen extends AbstractFilterBlockScreen<ExporterMenu> {
	private EnumCycleButton<FilterAmount> amountBtn;
	/** Keep N, shown below the amount button while the amount is Keep N. */
	private EditBox keepF;

	public ExporterScreen(ExporterMenu screenContainer, Inventory inv, Component titleIn) {
		super(screenContainer, inv, titleIn, "exporter");
	}

	@Override
	protected void initButtons() {
		amountBtn = addRenderableWidget(new EnumCycleButton<>(leftPos - 18, nextButtonY(), Component.translatable("narrator.simple_storage_remastered.filter_amount"), "amount", FilterAmount.EXPORTER, n -> {
			menu.amount = n;
			send(ExporterMenu.MSG_AMOUNT, n);
		}));
		amountBtn.tooltipFactory = s -> tooltip("filter_block.amount_" + lower(s));
		keepF = addRenderableWidget(new EditBox(font, leftPos - 30, nextButtonY() + 2, 28, 14, Component.translatable("narrator.simple_storage_remastered.exporter_keep")) {
			// Digits only
			@Override
			public void insertText(String input) {
				if (input.chars().allMatch(Character::isDigit))super.insertText(input);
			}
		});
		keepF.setMaxLength(4);
		keepF.setValue(Integer.toString(menu.keep));
		keepF.setTooltip(tooltip("exporter.keep"));
		keepF.setResponder(t -> {
			if (t.isEmpty())return;
			int n = FilterBlockLogic.clampKeep(Integer.parseInt(t));
			if (n == menu.keep)return;
			menu.keep = n;
			CompoundTag tag = new CompoundTag();
			tag.putInt(ExporterMenu.MSG_KEEP, n);
			NetworkHandler.sendDataToServer(tag);
		});
		updateButtons();
	}

	@Override
	protected void updateButtons() {
		amountBtn.setState(menu.amount);
		keepF.setVisible(menu.amount == FilterAmount.KEEP);
		// The server's value (clamped, or changed by another player) unless the player is typing
		if (!keepF.isFocused() && !keepF.getValue().equals(Integer.toString(menu.keep)))keepF.setValue(Integer.toString(menu.keep));
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key(), scanCode = event.keycode(), modifiers = event.modifiers();
		// Digits typed into the field must not close the screen (inventory key) or reach the slots
		if (keepF.isVisible() && keepF.isFocused() && key != InputConstants.KEY_ESCAPE) {
			keepF.keyPressed(event);
			return true;
		}
		return super.keyPressed(event);
	}
}
