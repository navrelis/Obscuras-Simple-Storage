package com.obscura.storage.screen;

import com.obscura.storage.client.ClientUtil;
import com.obscura.storage.client.Draw;
import java.util.function.Consumer;


import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

import com.obscura.storage.client.DarkMode;
import com.obscura.storage.client.GuiStyle;
import com.obscura.storage.StorageMod;
import com.obscura.storage.menu.FilingCabinetMenu;

public class FilingCabinetScreen extends PlatformContainerScreen<FilingCabinetMenu> {
	private static final Identifier CONTAINER_BACKGROUND = Identifier.parse("textures/gui/container/generic_54.png");
	private static final Identifier SCROLLER_SPRITE = Identifier.parse("container/creative_inventory/scroller");
	private static final Identifier SIDE_SCROLLBAR = GuiStyle.sheet("side_scrollbar");
	/** Only in the dark pack, laid out like the chest sheet. */
	private static final Identifier DARK_BACKGROUND = GuiStyle.sheet("filing_cabinet");
	private final int containerRows;
	private int lastScroll;
	protected float currentScroll;
	protected boolean isScrolling;
	protected boolean wasClicking;

	public FilingCabinetScreen(FilingCabinetMenu inv, Inventory p_97742_, Component p_97743_) {
		super(inv, p_97742_, p_97743_);
		this.containerRows = inv.getRowCount();
		this.imageHeight = 114 + this.containerRows * 18;
		this.inventoryLabelY = this.imageHeight - 94;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor st, int mouseX, int mouseY, float p_281873_) {
		boolean flag = ClientUtil.isLeftMouseDown();
		int i = this.leftPos;
		int j = this.topPos;
		int k = i + 174;
		int l = j + 18;
		int i1 = k + 14;
		int j1 = l + containerRows * 18;

		if (!this.wasClicking && flag && mouseX >= k && mouseY >= l && mouseX < i1 && mouseY < j1) {
			this.isScrolling = true;
		}

		if (!flag) {
			this.isScrolling = false;
		}
		this.wasClicking = flag;

		if (this.isScrolling) {
			this.currentScroll = (mouseY - l - 7.5F) / (j1 - l - 15.0F);
			this.currentScroll = Mth.clamp(this.currentScroll, 0.0F, 1.0F);
		}
		super.extractRenderState(st, mouseX, mouseY, p_281873_);
		i = k;
		j = l;
		k = j1;
		Draw.sprite(st, SCROLLER_SPRITE, i, j + (int) ((k - j - 17) * this.currentScroll), 12, 15);
		this.extractTooltip(st, mouseX, mouseY);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor st, int p_282603_, int p_282158_, float p_282334_) {
		super.extractBackground(st, p_282603_, p_282158_, p_282334_);
		int i = (this.width - this.imageWidth) / 2;
		int j = (this.height - this.imageHeight) / 2;
		Identifier background = DarkMode.active() ? DARK_BACKGROUND : CONTAINER_BACKGROUND;
		Draw.blit(st, background, i, j, 0, 0, this.imageWidth, this.containerRows * 18 + 17);
		Draw.blit(st, background, i, j + this.containerRows * 18 + 17, 0, 126, this.imageWidth, 96);
		Draw.blit(st, SIDE_SCROLLBAR, i + 170, j, 0, 0, 24, 115, 24, 115);
	}

	@Override
	protected void containerTick() {
		int i = (this.menu.getContainerSize() + 9 - 1) / 9 - containerRows;
		if (i <= 0) {
			currentScroll = 0;
			if (lastScroll != 0) {
				scroll(0);
				this.lastScroll = 0;
			}
			return;
		}
		int scroll = (int) (currentScroll * i + 0.5D);

		if (lastScroll != scroll) {
			scroll(scroll);
			this.lastScroll = scroll;
		}
	}

	private void scroll(int id) {
		getMenu().setRow(id);
		this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
	}

	@Override
	public boolean mouseScrolled(double p_mouseScrolled_1_, double p_mouseScrolled_3_, double xd, double p_mouseScrolled_5_) {
		int i = (this.menu.getContainerSize() + 9 - 1) / 9 - containerRows;
		if (i <= 0) return true;
		this.currentScroll = (float)(this.currentScroll - p_mouseScrolled_5_ / i);
		this.currentScroll = Mth.clamp(this.currentScroll, 0.0F, 1.0F);
		return true;
	}

	@Override
	public void getExclusionAreas(Consumer<Box> consumer) {
	}
}
