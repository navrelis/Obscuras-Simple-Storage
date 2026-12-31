package com.obscura.storage.screen;

import com.obscura.storage.client.Draw;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.obscura.storage.client.DarkMode;
import com.obscura.storage.client.GuiStyle;
import com.obscura.storage.components.ConditionFilterComponent;
import com.obscura.storage.menu.ConditionFilterMenu;
import com.obscura.storage.util.FilterCondition;

public class ConditionFilterScreen extends AbstractFilteredScreen<ConditionFilterMenu> {
	/** Vanilla dispenser background: a 3x3 slot grid at (61, 16) above the player inventory. */
	private static final Identifier GUI_TEXTURES = Identifier.withDefaultNamespace("textures/gui/container/dispenser.png");
	/** The filter sheet has the dispenser's layout, and the dark pack darkens it. */
	private static final Identifier DARK_TEXTURES = GuiStyle.sheet("item_filter");
	private static final int GRID_X = 61, GRID_Y = 16, CELL = 18;
	private static final int COLOR_REQUIRED = 0xFF3FBF3F, COLOR_EXCLUDED = 0xFFCF3F3F;

	private static List<ItemStack> icons;
	private final List<ConditionButton> buttons = new ArrayList<>();

	public ConditionFilterScreen(ConditionFilterMenu container, Inventory playerInventory, Component textComponent) {
		super(container, playerInventory, textComponent);
	}

	private static ItemStack icon(FilterCondition c) {
		if (icons == null) {
			List<ItemStack> l = new ArrayList<>();
			for (FilterCondition fc : FilterCondition.values()) {
				l.add(switch (fc) {
				case DAMAGED -> {
					ItemStack s = new ItemStack(Items.IRON_SWORD);
					s.setDamageValue(s.getMaxDamage() / 2);
					yield s;
				}
				case ENCHANTED -> new ItemStack(Items.ENCHANTED_BOOK);
				case RENAMED -> new ItemStack(Items.NAME_TAG);
				case STACKABLE -> new ItemStack(Items.COBBLESTONE);
				case FOOD -> new ItemStack(Items.BREAD);
				case FUEL -> new ItemStack(Items.COAL);
				case SMELTABLE -> new ItemStack(Items.FURNACE);
				case BLOCK -> new ItemStack(Items.GRASS_BLOCK);
				case HAS_CONTENTS -> new ItemStack(Items.SHULKER_BOX);
				});
			}
			icons = l;
		}
		return icons.get(c.ordinal());
	}

	@Override
	protected void init() {
		super.init();
		buttons.clear();
		for (FilterCondition c : FilterCondition.values()) {
			int i = c.ordinal();
			ConditionButton b = addRenderableWidget(new ConditionButton(leftPos + GRID_X + (i % 3) * CELL, topPos + GRID_Y + (i / 3) * CELL, c));
			buttons.add(b);
		}
	}

	private int stateOf(FilterCondition c) {
		return new ConditionFilterComponent(menu.required, menu.excluded).getState(c.ordinal());
	}

	private void click(FilterCondition c) {
		int next = ConditionFilterComponent.nextState(stateOf(c));
		this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, ConditionFilterComponent.encodeButton(c.ordinal(), next));
	}

	private List<Component> tooltipFor(FilterCondition c) {
		int state = stateOf(c);
		List<Component> tt = new ArrayList<>();
		tt.add(Component.translatable(c.nameKey()).withStyle(ChatFormatting.WHITE));
		tt.add(Component.translatable(c.descKey()).withStyle(ChatFormatting.GRAY));
		ChatFormatting color = state == ConditionFilterComponent.STATE_REQUIRED ? ChatFormatting.GREEN : state == ConditionFilterComponent.STATE_EXCLUDED ? ChatFormatting.RED : ChatFormatting.YELLOW;
		tt.add(Component.translatable("tooltip.simple_storage_remastered.condition_state", Component.translatable(stateKey(state))).withStyle(color));
		tt.add(Component.translatable("tooltip.simple_storage_remastered.condition_click").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		return tt;
	}

	private static String stateKey(int state) {
		return switch (state) {
		case ConditionFilterComponent.STATE_REQUIRED -> "tooltip.simple_storage_remastered.condition_state.required";
		case ConditionFilterComponent.STATE_EXCLUDED -> "tooltip.simple_storage_remastered.condition_state.excluded";
		default -> "tooltip.simple_storage_remastered.condition_state.ignore";
		};
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gr) {
		int mouseX = gr.mouseX(), mouseY = gr.mouseY();
		float partialTicks = gr.partialTicks();
		super.extractRenderState(gr);
		for (ConditionButton b : buttons) {
			if (b.isHovered()) {
				gr.setComponentTooltipForNextFrame(font, tooltipFor(b.condition), mouseX, mouseY);
				return;
			}
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor gr) {
		int x = gr.mouseX(), y = gr.mouseY();
		float partialTicks = gr.partialTicks();
		super.extractBackground(gr);
		int i = (this.width - this.imageWidth) / 2;
		int j = (this.height - this.imageHeight) / 2;
		Draw.blit(gr, DarkMode.active() ? DARK_TEXTURES : GUI_TEXTURES, i, j, 0, 0, this.imageWidth, this.imageHeight);
	}

	@Override
	public void getExclusionAreas(Consumer<Box> consumer) {
	}

	/** One 18x18 cell of the grid: the trait icon, framed green when Required and red when Excluded. */
	private class ConditionButton extends Button {
		private final FilterCondition condition;

		ConditionButton(int x, int y, FilterCondition condition) {
			super(x, y, CELL, CELL, Component.translatable(condition.nameKey()), b -> click(condition), Button.DEFAULT_NARRATION);
			this.condition = condition;
		}

		@Override
		public void extractContents(GuiGraphicsExtractor gr) {
			int mouseX = gr.mouseX(), mouseY = gr.mouseY();
			float pt = gr.partialTicks();
			int x = getX(), y = getY();
			int state = stateOf(condition);
			if (state != ConditionFilterComponent.STATE_IGNORE) {
				int col = state == ConditionFilterComponent.STATE_REQUIRED ? COLOR_REQUIRED : COLOR_EXCLUDED;
				gr.fill(x, y, x + CELL, y + CELL, (col & 0x00FFFFFF) | 0x66000000);
				gr.outline(x, y, CELL, CELL, col);
			}
			gr.item(icon(condition), x + 1, y + 1);
			gr.itemDecorations(font, icon(condition), x + 1, y + 1, "");
			if (state != ConditionFilterComponent.STATE_IGNORE) {
				boolean req = state == ConditionFilterComponent.STATE_REQUIRED;
				gr.pose().pushMatrix();
				gr.nextStratum();
				gr.text(font, req ? "✔" : "✘", x + CELL - 8, y + CELL - 9, req ? 0xFF55FF55 : 0xFFFF5555, true);
				gr.pose().popMatrix();
			}
			this.isHovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
			if (this.isHovered) {
				gr.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0x80FFFFFF);
			}
		}

		@Override
		public void updateWidgetNarration(NarrationElementOutput out) {
			defaultButtonNarrationText(out);
		}
	}
}
