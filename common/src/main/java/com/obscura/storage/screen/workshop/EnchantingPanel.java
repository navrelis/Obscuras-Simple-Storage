package com.obscura.storage.screen.workshop;

import com.obscura.storage.client.Draw;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.EnchantmentNames;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.enchantment.Enchantment;

import com.obscura.storage.client.GuiStyle;
import com.obscura.storage.fluid.XpMath;
import com.obscura.storage.fluid.XpTransfer;
import com.obscura.storage.menu.WorkshopTerminalMenu;
import com.obscura.storage.menu.workshop.EnchantingArea;

/** The enchanting table's three offers (like vanilla's screen) and the bookshelf count. */
public class EnchantingPanel implements WorkshopPanel {
	private static final Identifier SLOT_DISABLED = Identifier.withDefaultNamespace("container/enchanting_table/enchantment_slot_disabled");
	private static final Identifier SLOT_HIGHLIGHTED = Identifier.withDefaultNamespace("container/enchanting_table/enchantment_slot_highlighted");
	private static final Identifier SLOT = Identifier.withDefaultNamespace("container/enchanting_table/enchantment_slot");
	private static final Identifier[] ENABLED = new Identifier[3], DISABLED = new Identifier[3];
	static {
		for (int i = 0; i < 3; i++) {
			ENABLED[i] = Identifier.withDefaultNamespace("container/enchanting_table/level_" + (i + 1));
			DISABLED[i] = Identifier.withDefaultNamespace("container/enchanting_table/level_" + (i + 1) + "_disabled");
		}
	}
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
	public void extractRenderState(GuiGraphicsExtractor st, int x, int y, int mouseX, int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		int n = area.getShelfSlot().getItem().isEmpty() ? 0 : EnchantingArea.shelfCount(area.getShelfSlot().container);
		st.text(font, Integer.toString(n), x + 35, y + 117, GuiStyle.labelColor(), false);// the "n/15" is in the tooltip: the offers start at x + 60
		EnchantmentNames.getInstance().initSeed(table.getEnchantmentSeed());
		int lapis = table.getGoldCount();
		for (int i = 0; i < 3; i++) {
			int bx = x + OX, by = y + OY + OH * i;
			int cost = table.costs[i];
			// The slots are vanilla art, so dark mode tints them
			int shade = GuiStyle.color(0xFFFFFFFF, 0xFF737373);
			if (cost == 0) {
				Draw.sprite(st, SLOT_DISABLED, bx, by, 108, 19, shade);
				continue;
			}
			String text = cost + "";
			int w = 86 - font.width(text);
			FormattedText name = EnchantmentNames.getInstance().getRandomName(font, w);
			int color;
			if ((lapis < i + 1 || !xpOk(mc, i)) && !mc.player.getAbilities().instabuild) {
				Draw.sprite(st, SLOT_DISABLED, bx, by, 108, 19, shade);
				Draw.sprite(st, DISABLED[i], bx + 1, by + 1, 16, 16);
				st.textWithWordWrap(font, name, bx + 20, by + 2, w, GuiStyle.color(0xFF000000 | (0x685E4A & 0xFEFEFE) >> 1, 0xFF8A8270));
				color = 0xFF407F10;
			} else {
				boolean over = offerAt(x, y, mouseX, mouseY) == i;
				Draw.sprite(st, over ? SLOT_HIGHLIGHTED : SLOT, bx, by, 108, 19, shade);
				Draw.sprite(st, ENABLED[i], bx + 1, by + 1, 16, 16);
				st.textWithWordWrap(font, name, bx + 20, by + 2, w, over ? 0xFFFFFF80 : GuiStyle.color(0xFF685E4A, 0xFFC8BC9A));
				color = 0xFF80FF20;
			}
			st.text(font, text, x + 166 - font.width(text), by + 9, color);
		}
	}

	@Override
	public void extractTooltip(GuiGraphicsExtractor st, int x, int y, int mouseX, int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		int sx = x + area.getShelfSlot().x, sy = y + area.getShelfSlot().y;
		boolean overSlot = mouseX >= sx - 1 && mouseX < sx + 17 && mouseY >= sy - 1 && mouseY < sy + 17;
		boolean overCount = mouseX >= sx + 18 && mouseX < x + OX - 1 && mouseY >= sy - 1 && mouseY < sy + 17;
		if ((overSlot && !area.getShelfSlot().hasItem()) || overCount) {
			int n = area.getShelfSlot().getItem().isEmpty() ? 0 : EnchantingArea.shelfCount(area.getShelfSlot().container);
			st.setTooltipForNextFrame(font, Component.translatable("tooltip.simple_storage_remastered.workshop_bookshelves", n, EnchantingArea.MAX_SHELVES), mouseX, mouseY);
			return;
		}
		int i = offerAt(x, y, mouseX, mouseY);
		if (i < 0)return;
		int cost = table.costs[i];
		Optional<Holder.Reference<Enchantment>> e = mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(table.enchantClue[i]);
		int lvl = table.levelClue[i];
		if (cost <= 0 || lvl < 0 || e.isEmpty())return;
		List<Component> list = new ArrayList<>();
		list.add(Component.translatable("container.enchant.clue", Enchantment.getFullname(e.get(), lvl)).withStyle(ChatFormatting.WHITE));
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
		st.setComponentTooltipForNextFrame(font, list, mouseX, mouseY);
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
