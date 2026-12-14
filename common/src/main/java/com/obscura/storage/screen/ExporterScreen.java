package com.obscura.storage.screen;

import java.util.Locale;
import com.obscura.storage.menu.ExporterMenu;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import com.obscura.storage.network.NetworkHandler;
import com.obscura.storage.util.FilterAmount;
import com.obscura.storage.util.FilterBlockLogic;

public class ExporterScreen extends AbstractFilterBlockScreen<ExporterMenu> {
	private GuiButton amountBtn;
	/** Keep N, shown below the amount button while the amount is Keep N. */
	private com.obscura.storage.platform.PlatformEditBox keepF;

	public ExporterScreen(ExporterMenu screenContainer, Inventory inv, Component titleIn) {
		super(screenContainer, inv, titleIn, "exporter");
	}

	@Override
	protected void initButtons() {
		amountBtn = addButton("filter_amount", b -> {
			menu.amount = FilterAmount.EXPORTER[(menu.amount.ordinal() + 1) % FilterAmount.EXPORTER.length];
			send(ExporterMenu.MSG_AMOUNT, menu.amount);
		});
		amountBtn.iconFactory = s -> iconTex("amount_" + lower(FilterAmount.byId(FilterAmount.EXPORTER, s, FilterAmount.STACK)));
		amountBtn.tooltipFactory = s -> tooltip("filter_block.amount_" + lower(FilterAmount.byId(FilterAmount.EXPORTER, s, FilterAmount.STACK)));
		amountBtn.setState(menu.amount.ordinal());
		amountBtn.narrationState = s -> FilterAmount.values()[s].name().toLowerCase(Locale.ROOT);
		keepF = addRenderableWidget(new com.obscura.storage.platform.PlatformEditBox(font, leftPos - 30, amountBtn.getY() + 20, 28, 14, Component.translatable("narrator.simple_storage_remastered.exporter_keep")));
		keepF.setMaxLength(4);
		keepF.setFilter(t -> t.chars().allMatch(Character::isDigit));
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
	}

	@Override
	protected void updateButtons() {
		show(amountBtn, menu.amount.ordinal());
		keepF.visible = menu.amount == FilterAmount.KEEP;
		// The server's value (clamped, or changed by another player) unless the player is typing
		if (!keepF.isFocused() && !keepF.getValue().equals(Integer.toString(menu.keep)))keepF.setValue(Integer.toString(menu.keep));
	}

	@Override
	public boolean keyPressed(int key, int scanCode, int modifiers) {
		// Digits typed into the field must not close the screen (inventory key) or reach the slots
		if (keepF.visible && keepF.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
			keepF.keyPressed(key, scanCode, modifiers);
			return true;
		}
		return super.keyPressed(key, scanCode, modifiers);
	}
}
