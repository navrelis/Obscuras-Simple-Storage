package com.obscura.storage.screen.workshop;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.StonecutterRecipe;

import com.obscura.storage.menu.WorkshopTerminalMenu;

/** The stonecutter's recipe list: 4x3 buttons with a scroll bar, like vanilla's screen. */
public class StonecutterPanel implements WorkshopPanel {
	private static final ResourceLocation RECIPE = ResourceLocation.withDefaultNamespace("container/stonecutter/recipe");
	private static final ResourceLocation RECIPE_SELECTED = ResourceLocation.withDefaultNamespace("container/stonecutter/recipe_selected");
	private static final ResourceLocation RECIPE_HIGHLIGHTED = ResourceLocation.withDefaultNamespace("container/stonecutter/recipe_highlighted");
	private static final ResourceLocation SCROLLER = ResourceLocation.withDefaultNamespace("container/stonecutter/scroller");
	private static final ResourceLocation SCROLLER_DISABLED = ResourceLocation.withDefaultNamespace("container/stonecutter/scroller_disabled");
	private static final int LIST_X = 53, LIST_Y = 112, COLS = 4, ROWS = 3, BW = 16, BH = 18;
	private static final int KNOB_X = 120, KNOB_Y = 112, KNOB_RANGE = 54 - 15;
	private final WorkshopTerminalMenu menu;
	private final StonecutterMenu cutter;
	private final Font font;
	private float scroll;
	private int startIndex;

	public StonecutterPanel(WorkshopTerminalMenu menu, StonecutterMenu cutter, Font font) {
		this.menu = menu;
		this.cutter = cutter;
		this.font = font;
	}

	private int hiddenRows() {
		return (cutter.getNumRecipes() + COLS - 1) / COLS - ROWS;
	}

	@Override
	public void render(GuiGraphics st, int x, int y, int mouseX, int mouseY) {
		if (hiddenRows() <= 0) {
			scroll = 0;
			startIndex = 0;
		}
		st.blitSprite(hiddenRows() > 0 ? SCROLLER : SCROLLER_DISABLED, x + KNOB_X, y + KNOB_Y + (int) (KNOB_RANGE * scroll), 12, 15);
		List<RecipeHolder<StonecutterRecipe>> recipes = cutter.getRecipes();
		for (int i = startIndex; i < Math.min(recipes.size(), startIndex + COLS * ROWS); i++) {
			int bx = x + LIST_X + (i - startIndex) % COLS * BW;
			int by = y + LIST_Y + (i - startIndex) / COLS * BH;
			boolean over = mouseX >= bx && mouseY >= by && mouseX < bx + BW && mouseY < by + BH;
			st.blitSprite(i == cutter.getSelectedRecipeIndex() ? RECIPE_SELECTED : over ? RECIPE_HIGHLIGHTED : RECIPE, bx, by, BW, BH);
			st.renderItem(recipes.get(i).value().getResultItem(Minecraft.getInstance().level.registryAccess()), bx, by + 1);
		}
	}

	private int recipeAt(int x, int y, double mouseX, double mouseY) {
		int c = (int) Math.floor((mouseX - x - LIST_X) / BW), r = (int) Math.floor((mouseY - y - LIST_Y) / BH);
		if (c < 0 || c >= COLS || r < 0 || r >= ROWS)return -1;
		int i = startIndex + r * COLS + c;
		return i < cutter.getNumRecipes() ? i : -1;
	}

	@Override
	public void renderTooltip(GuiGraphics st, int x, int y, int mouseX, int mouseY) {
		int i = recipeAt(x, y, mouseX, mouseY);
		if (i >= 0) {
			ItemStack result = cutter.getRecipes().get(i).value().getResultItem(Minecraft.getInstance().level.registryAccess());
			st.renderTooltip(font, result, mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(int x, int y, double mouseX, double mouseY, int button) {
		int i = recipeAt(x, y, mouseX, mouseY);
		Minecraft mc = Minecraft.getInstance();
		if (i >= 0 && cutter.clickMenuButton(mc.player, i)) {
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_STONECUTTER_SELECT_RECIPE, 1.0F));
			mc.gameMode.handleInventoryButtonClick(menu.containerId, WorkshopTerminalMenu.AREA_BUTTON + i);
			return true;
		}
		return mouseDragged(x, y, mouseX, mouseY);
	}

	@Override
	public boolean mouseDragged(int x, int y, double mouseX, double mouseY) {
		if (hiddenRows() <= 0 || mouseX < x + KNOB_X - 1 || mouseX >= x + KNOB_X + 13 || mouseY < y + KNOB_Y - 1 || mouseY >= y + KNOB_Y + 55)return false;
		setScroll((float) ((mouseY - y - KNOB_Y - 7.5F) / KNOB_RANGE));
		return true;
	}

	@Override
	public boolean mouseScrolled(int x, int y, double mouseX, double mouseY, double delta) {
		if (hiddenRows() <= 0 || mouseX < x + LIST_X || mouseX >= x + KNOB_X + 13 || mouseY < y + LIST_Y || mouseY >= y + LIST_Y + ROWS * BH)return false;
		setScroll(scroll - (float) delta / hiddenRows());
		return true;
	}

	private void setScroll(float s) {
		scroll = Mth.clamp(s, 0.0F, 1.0F);
		startIndex = (int) (scroll * hiddenRows() + 0.5) * COLS;
	}
}
