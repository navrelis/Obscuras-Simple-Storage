package com.obscura.storage.screen.widget;

import com.obscura.storage.client.Draw;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import com.obscura.storage.client.GuiStyle;
import com.obscura.storage.StorageMod;
import com.obscura.storage.util.IAutoFillTerminal;
import com.obscura.storage.util.PopupMenuManager;
import com.obscura.storage.util.PopupMenuManager.ButtonElement;

public class TerminalSearchModeButton extends IconButton {
	private static final Identifier ICON = GuiStyle.sprite("icons/search_mode");
	private static final Identifier AUTO = GuiStyle.sprite("icons/search_mode_auto");
	private static final Identifier KEEP = GuiStyle.sprite("icons/search_mode_keep");
	private static final Identifier SYNC = GuiStyle.sprite("icons/search_mode_sync");
	private int searchType = -1;

	public TerminalSearchModeButton(int x, int y, PopupMenuManager menu, boolean canSync, Runnable sendUpdate) {
		super(x, y, Component.translatable(""), ICON, handleClick(menu, canSync, sendUpdate));
	}

	private static OnPress handleClick(PopupMenuManager menu, boolean canSync, Runnable sendUpdate) {
		return b0 -> {
			TerminalSearchModeButton b = (TerminalSearchModeButton) b0;
			String sh = IAutoFillTerminal.getHandlerNameOr(I18n.get("tooltip.simple_storage_remastered.recipe_book"));
			menu.open(b.getX() + 16, b.getY() + 16,
					new ButtonElement(
							() -> Component.translatable("tooltip.simple_storage_remastered.opt.search_auto", (b.searchType & 1) != 0 ? CommonComponents.GUI_YES : CommonComponents.GUI_NO),
							() -> {
								b.flipBit(1);
								sendUpdate.run();
							}),
					new ButtonElement(
							() -> Component.translatable("tooltip.simple_storage_remastered.opt.search_keep", (b.searchType & 2) != 0 ? CommonComponents.GUI_YES : CommonComponents.GUI_NO),
							() -> {
								b.flipBit(2);
								sendUpdate.run();
							}),
					new ButtonElement(
							() -> {
								return canSync ?
										Component.translatable("tooltip.simple_storage_remastered.opt.search_sync", sh, (b.searchType & 4) != 0 ? CommonComponents.GUI_YES : CommonComponents.GUI_NO) :
											Component.literal("").append(Component.translatable("tooltip.simple_storage_remastered.opt.search_sync", sh, CommonComponents.GUI_NO).withStyle(ChatFormatting.DARK_GRAY));
							},
							() -> {
								b.flipBit(4);
								sendUpdate.run();
							}),
					new ButtonElement(
							() -> {
								return canSync ?
										Component.translatable("tooltip.simple_storage_remastered.opt.search_smart", sh, (b.searchType & 8) == 0 ? CommonComponents.GUI_YES : CommonComponents.GUI_NO) :
											Component.literal("").append(Component.translatable("tooltip.simple_storage_remastered.opt.search_smart", sh, CommonComponents.GUI_NO).withStyle(ChatFormatting.DARK_GRAY));
							},
							() -> {
								b.flipBit(8);
								sendUpdate.run();
							})
					);
		};
	}

	private void flipBit(int i) {
		int s = searchType;
		if ((s & i) != 0)
			s &= ~i;
		else
			s |= i;
		setSearchType(s);
	}

	@Override
	protected void drawIcon(GuiGraphicsExtractor st, int mouseX, int mouseY, float pt) {
		int x = getX();
		int y = getY();
		Draw.sprite(st, ICON, x + 1, y + 1, 14, 14);
		if((searchType & 1) > 0)Draw.sprite(st, AUTO, x + 1, y + 1, 14, 14);
		if((searchType & 2) > 0)Draw.sprite(st, KEEP, x + 1, y + 1, 14, 14);
		if((searchType & 4) > 0)Draw.sprite(st, SYNC, x + 1, y + 1, 14, 14);
	}

	public void setSearchType(int searchType) {
		if (this.searchType != searchType) {
			StringBuilder sb = new StringBuilder("tooltip.simple_storage_remastered.search");
			if((searchType & 1) > 0)sb.append("_auto");
			if((searchType & 2) > 0)sb.append("_keep");
			if((searchType & 4) > 0)sb.append("_sync");
			setTooltip(Tooltip.create(Component.translatable(sb.toString(), IAutoFillTerminal.getHandlerNameOr(I18n.get("tooltip.simple_storage_remastered.recipe_book")))));
		}
		this.searchType = searchType;
	}

	public int getSearchType() {
		return searchType;
	}
}
