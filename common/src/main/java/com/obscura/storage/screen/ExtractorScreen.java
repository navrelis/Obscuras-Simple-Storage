package com.obscura.storage.screen;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import com.obscura.storage.menu.ExtractorMenu;
import com.obscura.storage.screen.widget.EnumCycleButton;
import com.obscura.storage.util.FilterAmount;

public class ExtractorScreen extends AbstractFilterBlockScreen<ExtractorMenu> {
	private EnumCycleButton<FilterAmount> amountBtn;

	public ExtractorScreen(ExtractorMenu screenContainer, Inventory inv, Component titleIn) {
		super(screenContainer, inv, titleIn, "extractor");
	}

	@Override
	protected void initButtons() {
		amountBtn = addRenderableWidget(new EnumCycleButton<>(leftPos - 18, nextButtonY(), Component.translatable("narrator.simple_storage_remastered.filter_amount"), "amount", FilterAmount.VALUES, n -> {
			menu.amount = n;
			send(ExtractorMenu.MSG_AMOUNT, n);
		}));
		amountBtn.tooltipFactory = s -> tooltip("filter_block.amount_" + lower(s));
		updateButtons();
	}

	@Override
	protected void updateButtons() {
		amountBtn.setState(menu.amount);
	}
}
