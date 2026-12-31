package com.obscura.storage.screen.workshop;

import com.obscura.storage.menu.workshop.EnchantingArea;
import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EnchantmentNames;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.enchantment.Enchantment;

import com.obscura.storage.client.DarkMode;
import com.obscura.storage.client.GuiStyle;
import com.obscura.storage.fluid.XpMath;
import com.obscura.storage.fluid.XpTransfer;
import com.obscura.storage.menu.WorkshopTerminalMenu;

/** The enchanting table's three offers (like vanilla's screen) and the bookshelf count. */
public class EnchantingPanel implements WorkshopPanel {
	/** Vanilla's enchanting table texture: the offer (normal, disabled, highlighted) at v 166/185/204, the level icons at v 223 (disabled 239). */
	private static final ResourceLocation BG = new ResourceLocation("textures/gui/container/enchanting_table.png");
	private static final int OX = 60, OY = 110, OW = 109, OH = 19;
	private final WorkshopTerminalMenu menu;
	private final EnchantingArea area;
	private final EnchantmentMenu table;
	private final Font font;

	public EnchantingPanel(WorkshopTerminalMenu menu, EnchantingArea area, Font font) {
		this.menu = menu;
		this.area = area;
		this.table = area.getMenu();
		this.font = font;
	}

	/** Whether the player's level or the network's XP (as synced to the menu) allows offer {@code i}; always in creative. */
	private boolean xpOk(Minecraft mc, int i) {
		return mc.player.getAbilities().instabuild || XpMath.enchantUsable(mc.player.experienceLevel, XpTransfer.playerPoints(mc.player),
				XpTransfer.storedPoints(menu.fluidsClient), table.costs[i], i);
	}

	private int offerAt(int x, int y, double mouseX, double mouseY) {
		for (int i = 0; i < 3; i++)
			if (mouseX >= x + OX && mouseX < x + OX + OW && mouseY >= y + OY + OH * i && mouseY < y + OY + OH * (i + 1))return i;
		return -1;
	}

	@Override
	public void render(GuiGraphics st, int x, int y, int mouseX, int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		int n = area.getShelfSlot().getItem().isEmpty() ? 0 : EnchantingArea.shelfCount(area.getShelfSlot().container);
		st.drawString(font, Integer.toString(n), x + 35, y + 117, GuiStyle.labelColor(), false);// the "n/15" is in the tooltip: the offers start at x + 60
		EnchantmentNames.getInstance().initSeed(table.getEnchantmentSeed());
		int lapis = table.getGoldCount();
		for (int i = 0; i < 3; i++) {
			int bx = x + OX, by = y + OY + OH * i;
			int cost = table.costs[i];
			RenderSystem.enableBlend();
			// The slots are vanilla art, so dark mode tints them
			float shade = DarkMode.active() ? 0.45f : 1;
			st.setColor(shade, shade, shade, 1);
			if (cost == 0) {
				st.blit(BG, bx, by, 0, 185, 108, 19);
				st.setColor(1, 1, 1, 1);
				RenderSystem.disableBlend();
				continue;
			}
			String text = cost + "";
			int w = 86 - font.width(text);
			FormattedText name = EnchantmentNames.getInstance().getRandomName(font, w);
			int color;
			if ((lapis < i + 1 || !xpOk(mc, i)) && !mc.player.getAbilities().instabuild) {
				st.blit(BG, bx, by, 0, 185, 108, 19);
				st.setColor(1, 1, 1, 1);
				st.blit(BG, bx + 1, by + 1, 16 * i, 239, 16, 16);
				RenderSystem.disableBlend();
				st.drawWordWrap(font, name, bx + 20, by + 2, w, GuiStyle.color((0x685E4A & 0xFEFEFE) >> 1, 0x8A8270));
				color = 0x407F10;
			} else {
				boolean over = offerAt(x, y, mouseX, mouseY) == i;
				st.blit(BG, bx, by, 0, over ? 204 : 166, 108, 19);
				st.setColor(1, 1, 1, 1);
				st.blit(BG, bx + 1, by + 1, 16 * i, 223, 16, 16);
				RenderSystem.disableBlend();
				st.drawWordWrap(font, name, bx + 20, by + 2, w, over ? 0xFFFF80 : GuiStyle.color(0x685E4A, 0xC8BC9A));
				color = 0x80FF20;
			}
			st.drawString(font, text, x + 166 - font.width(text), by + 9, color);
		}
	}

	@Override
	public void renderTooltip(GuiGraphics st, int x, int y, int mouseX, int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		int sx = x + area.getShelfSlot().x, sy = y + area.getShelfSlot().y;
		boolean overSlot = mouseX >= sx - 1 && mouseX < sx + 17 && mouseY >= sy - 1 && mouseY < sy + 17;
		boolean overCount = mouseX >= sx + 18 && mouseX < x + OX - 1 && mouseY >= sy - 1 && mouseY < sy + 17;
		if ((overSlot && !area.getShelfSlot().hasItem()) || overCount) {
			int n = area.getShelfSlot().getItem().isEmpty() ? 0 : EnchantingArea.shelfCount(area.getShelfSlot().container);
			st.renderTooltip(font, Component.translatable("tooltip.simple_storage_remastered.workshop_bookshelves", n, EnchantingArea.MAX_SHELVES), mouseX, mouseY);
			return;
		}
		int i = offerAt(x, y, mouseX, mouseY);
		if (i < 0)return;
		int cost = table.costs[i];
		Enchantment e = BuiltInRegistries.ENCHANTMENT.byId(table.enchantClue[i]);
		int lvl = table.levelClue[i];
		if (cost <= 0 || lvl < 0 || e == null)return;
		List<Component> list = new ArrayList<>();
		list.add(Component.translatable("container.enchant.clue", e.getFullname(lvl)).withStyle(ChatFormatting.WHITE));
		if (!mc.player.getAbilities().instabuild) {
			list.add(CommonComponents.EMPTY);
			int o = i + 1;
			if (!xpOk(mc, i)) {
				list.add(Component.translatable("container.enchant.level.requirement", cost).withStyle(ChatFormatting.RED));
			} else {
				list.add((o == 1 ? Component.translatable("container.enchant.lapis.one") : Component.translatable("container.enchant.lapis.many", o))
						.withStyle(table.getGoldCount() >= o ? ChatFormatting.GRAY : ChatFormatting.RED));
				list.add((o == 1 ? Component.translatable("container.enchant.level.one") : Component.translatable("container.enchant.level.many", o)).withStyle(ChatFormatting.GRAY));
			}
		}
		st.renderComponentTooltip(font, list, mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(int x, int y, double mouseX, double mouseY, int button) {
		int i = offerAt(x, y, mouseX, mouseY);
		Minecraft mc = Minecraft.getInstance();
		if (i >= 0 && table.costs[i] > 0 && !table.getSlot(0).getItem().isEmpty()
				&& (mc.player.getAbilities().instabuild || table.getGoldCount() >= i + 1) && xpOk(mc, i)) {
			mc.gameMode.handleInventoryButtonClick(menu.containerId, WorkshopTerminalMenu.AREA_BUTTON + i);
			return true;
		}
		return false;
	}
}
