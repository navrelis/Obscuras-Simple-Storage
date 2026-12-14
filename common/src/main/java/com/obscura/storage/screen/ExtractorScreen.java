package com.obscura.storage.screen;

import java.util.Locale;
import com.obscura.storage.menu.ExtractorMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import com.obscura.storage.util.FilterAmount;

public class ExtractorScreen extends AbstractFilterBlockScreen<ExtractorMenu> {
	private GuiButton amountBtn;

	public ExtractorScreen(ExtractorMenu screenContainer, Inventory inv, Component titleIn) {
		super(screenContainer, inv, titleIn, "extractor");
	}

	@Override
	protected void initButtons() {
		amountBtn = addButton("filter_amount", b -> {
			menu.amount = FilterAmount.VALUES[(menu.amount.ordinal() + 1) % FilterAmount.VALUES.length];
			send(ExtractorMenu.MSG_AMOUNT, menu.amount);
		});
		amountBtn.iconFactory = s -> iconTex("amount_" + lower(FilterAmount.byId(s, FilterAmount.STACK)));
		amountBtn.tooltipFactory = s -> tooltip("filter_block.amount_" + lower(FilterAmount.byId(s, FilterAmount.STACK)));
		amountBtn.setState(menu.amount.ordinal());
		amountBtn.narrationState = s -> FilterAmount.values()[s].name().toLowerCase(Locale.ROOT);
	}

	@Override
	protected void updateButtons() {
		show(amountBtn, menu.amount.ordinal());
	}
}
