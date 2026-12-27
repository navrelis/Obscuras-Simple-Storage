package com.obscura.storage.screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import com.obscura.storage.platform.Platform;
import com.obscura.storage.client.Draw;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;


import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.client.GuiStyle;
import com.obscura.storage.StorageMod;
import com.obscura.storage.menu.CraftingTerminalMenu;
import com.obscura.storage.screen.widget.ToggleButton;
import com.obscura.storage.util.IAutoFillTerminal;

public class CraftingTerminalScreen extends AbstractStorageTerminalScreen<CraftingTerminalMenu> implements RecipeUpdateListener {
	private static final Identifier gui = GuiStyle.sheet("crafting_terminal");
	private final TerminalRecipeBookComponent recipeBookGui;
	private boolean widthTooNarrow;
	private ToggleButton buttonPullFromInv;
	protected ButtonClear btnClr;
	protected ImageButton recipeBookButton;
	/** Left edge of the leftmost button column, and the lowest y the columns reach, see {@link #setButtonsPos}. */
	private int buttonColumnsLeft, buttonColumnsBottom;

	public CraftingTerminalScreen(CraftingTerminalMenu screenContainer, Inventory inv, Component titleIn) {
		super(screenContainer, inv, titleIn, 5, 256, 7, 17);
		recipeBookGui = new TerminalRecipeBookComponent(screenContainer);
	}

	@Override
	public Identifier getGui() {
		return gui;
	}

	@Override
	protected void onUpdateSearch(String text) {
		if(IAutoFillTerminal.hasSync() || (buttonSearchType.getSearchType() & 4) > 0) {
			if(recipeBookGui.searchBox != null)recipeBookGui.searchBox.setValue(text);
			recipeBookGui.recipesUpdated();
		}
	}

	@Override
	protected void init() {
		imageWidth = 194;
		imageHeight = 256;
		super.init();
		this.widthTooNarrow = this.width < 379;
		this.recipeBookGui.init(this.width, this.height, this.minecraft);
		updateScreenPositions();
		addWidget(recipeBookGui);
		this.setInitialFocus(this.recipeBookGui);
		btnClr = new ButtonClear(leftPos + 80, topPos + 20 + rowCount * 18, b -> clearGrid());
		addRenderableWidget(btnClr);
		buttonPullFromInv = addRenderableWidget(ToggleButton.builder(leftPos - 18, topPos + 5 + 18*6).
				iconOff(GuiStyle.sprite("icons/refill_off")).
				iconOn(GuiStyle.sprite("icons/refill_on")).
				build(s -> {
					buttonPullFromInv.setState(s);
					sendUpdate();
				}));
		buttonPullFromInv.setTooltip(Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.crafting_pull_off")), Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.crafting_pull_on")));
		recipeBookButton = addRenderableWidget(new RecipeBookButton(recipeButtonX(), recipeButtonY(), (p_214076_1_) -> {
			this.recipeBookGui.toggleVisibility();
			updateScreenPositions();
			((ImageButton)p_214076_1_).setPosition(recipeButtonX(), recipeButtonY());
			setButtonsPos();
		}));
		setButtonsPos();
		onPacket();
	}

	/** As vanilla's recipe book screens, with the width of the terminal without its scroll bar. */
	@Override
	public void updateScreenPositions() {
		int width = this.imageWidth - 16;
		this.leftPos = this.recipeBookGui.isVisible() && !this.widthTooNarrow ? 177 + (this.width - width - 200) / 2 : (this.width - width) / 2;
		super.updateScreenPositions();
	}

	@Override
	protected void updateSlotWidgets() {
		List<SlotWidget> widgets = new java.util.ArrayList<>();
		for (Slot slot : this.menu.slots) {
			widgets.add(new SlotWidget(slot, this.minecraft, this.imageWidth, this.leftPos, this.topPos,
					SlotWidget.defaultTooltipWithCustomEmpty(this.minecraft, this.recipeBookGui::getGhostSlotTooltip)));
		}
		setSlotWidgets(widgets);
	}

	/** The open recipe book covers the slots on a narrow screen. */
	@Override
	protected SlotWidget getHoveredSlot() {
		return this.widthTooNarrow && this.recipeBookGui.isVisible() ? null : super.getHoveredSlot();
	}

	// Crafting Tweaks puts its buttons left of the grid, where the recipe book button sits: it moves under the arrow then
	private int recipeButtonX() {
		return this.leftPos + (Platform.craftingtweaks ? 84 : 4);
	}

	private int recipeButtonY() {
		return this.topPos + (Platform.craftingtweaks ? 58 : 38) + rowCount * 18;
	}

	private void setButtonsPos() {
		searchField.setX(this.leftPos + 82);
		btnClr.setX(this.leftPos + 80);
		int space = recipeBookGui.isVisible() ? recipeBookGui.searchBox.getY() - 16 : topPos + imageHeight;
		List<AbstractWidget> buttons = new java.util.ArrayList<>(Arrays.asList(buttonSortingType, buttonDirection, buttonSearchType, buttonCtrlMode, buttonGhostMode, buttonPullFromInv, buttonTallMode, buttonTidy, buttonHighlight));
		buttons.addAll(fluidView.columnButtons());
		int y = topPos + 5;
		int x = leftPos - 18;
		int bottom = y;
		for (int i = 0; i < buttons.size(); i++) {
			AbstractWidget b = buttons.get(i);
			if(y + 18 > space) {
				y = topPos + 5;
				x -= x == leftPos - 18 && menu.armorOn ? 52 : 18;
			}
			b.setX(x);
			b.setY(y);
			bottom = Math.max(bottom, y + 16);
			y += 18;
		}
		buttonColumnsLeft = x;
		buttonColumnsBottom = bottom;
	}

	@Override
	protected boolean isTyping() {
		return super.isTyping() || (recipeBookGui.isVisible() && recipeBookGui.searchBox != null && recipeBookGui.searchBox.isFocused());
	}

	/** The first column as in the other terminals, plus the columns the buttons wrap into while the recipe book is open. */
	@Override
	public void getExclusionAreas(Consumer<Box> consumer) {
		super.getExclusionAreas(consumer);
		if (buttonColumnsLeft < leftPos - 18)consumer.accept(new Box(buttonColumnsLeft - 12, topPos, leftPos - 30 - (buttonColumnsLeft - 12), buttonColumnsBottom - topPos));
	}

	@Override
	protected void onPacket() {
		super.onPacket();
		boolean pullFromInv = (menu.modes & 0x20) != 0;
		buttonPullFromInv.setState(pullFromInv);
	}

	@Override
	protected int writeModes() {
		int d = super.writeModes();
		d |= (buttonPullFromInv.getState() ? 0x20 : 0);
		return d;
	}

	@Override
	public void containerTick() {
		super.containerTick();
		this.recipeBookGui.tick();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor st) {
		int mouseX = st.mouseX(), mouseY = st.mouseY();
		float partialTicks = st.partialTicks();
		if (this.recipeBookGui.isVisible() && this.widthTooNarrow) {
			st.extractWithoutMouse(() -> super.extractRenderState(st));
			st.nextStratum();// The recipe book covers the terminal
			this.recipeBookGui.extractRenderState(st);
		} else {
			super.extractRenderState(st);
			st.nextStratum();
			this.recipeBookGui.extractRenderState(st);
		}

		this.setInitialFocus(this.recipeBookGui);
	}

	@Override
	protected void extractSlots(GuiGraphicsExtractor st) {
		int mouseX = st.mouseX(), mouseY = st.mouseY();
		super.extractSlots(st);
		if (!this.recipeBookGui.isVisible() || !this.widthTooNarrow)this.recipeBookGui.extractGhostRecipe(st, this.leftPos, this.topPos, true);
	}

	@Override
	protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
		return (!this.widthTooNarrow || !this.recipeBookGui.isVisible()) && super.isHovering(x, y, width, height, mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double x = event.x(), y = event.y();
		if (this.recipeBookGui.mouseClicked(event, doubleClick)) {
			this.setFocused(this.recipeBookGui);
			return true;
		}
		if (this.widthTooNarrow && this.recipeBookGui.isVisible()) {
			if (this.recipeBookGui.hasClickedOutside(x, y, this.leftPos, this.topPos, this.imageWidth, this.imageHeight))
				this.recipeBookGui.toggleVisibility();
			return false;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY) {
		int guiLeftIn = this.leftPos, guiTopIn = this.topPos;
		boolean flag = mouseX < guiLeftIn || mouseY < guiTopIn || mouseX >= guiLeftIn + this.imageWidth || mouseY >= guiTopIn + this.imageHeight;
		return this.recipeBookGui.hasClickedOutside(mouseX, mouseY, this.leftPos, this.topPos, this.imageWidth, this.imageHeight) && flag;
	}

	/**
	 * Called when the mouse is clicked over a slot or outside the gui.
	 */
	@Override
	protected void slotClicked(SlotWidget slotIn, int slotId, int mouseButton, ContainerInput type) {
		super.slotClicked(slotIn, slotId, mouseButton, type);
		this.recipeBookGui.slotClicked(slotIn);
	}

	@Override
	public void recipesUpdated() {
		this.recipeBookGui.recipesUpdated();
	}

	protected TerminalRecipeBookComponent getRecipeBookComponent() {
		return this.recipeBookGui;
	}

	@Override
	public void fillGhostRecipe(RecipeDisplay recipeDisplay) {
		this.recipeBookGui.fillGhostRecipe(recipeDisplay);
	}

	private void clearGrid() {
		this.minecraft.gameMode.handleInventoryButtonClick((this.menu).containerId, 0);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int code = event.key();
		Slot hoveredSlot = hoveredSlot();
		if(code == InputConstants.KEY_S && hoveredSlot != null) {
			ItemStack itemstack = null;

			var ghost = this.recipeBookGui.ghostSlots.ingredients.get(hoveredSlot);
			if (ghost != null)itemstack = ghost.getItem(0);
			if(itemstack != null) {
				searchField.setValue(itemstack.getHoverName().getString());
				searchField.setFocused(false);
				return true;
			}
		}
		if(code == InputConstants.KEY_ESCAPE && this.recipeBookGui.isVisible() && this.widthTooNarrow) {
			this.recipeBookGui.toggleVisibility();
			return true;
		}
		return super.keyPressed(event);
	}

	public static class ButtonClear extends Button {
		private static final WidgetSprites SPRITES = new WidgetSprites(
				GuiStyle.sprite("widget/clear_button"),
				GuiStyle.sprite("widget/clear_button_disabled"),
				GuiStyle.sprite("widget/clear_button_hovered")
				);

		public ButtonClear(int x, int y, OnPress pressable) {
			super(x, y, 11, 11, Component.empty(), pressable, DEFAULT_NARRATION);
		}

		/**
		 * Draws this button to the screen.
		 */
		@Override
		public void extractContents(GuiGraphicsExtractor st) {
			int mouseX = st.mouseX(), mouseY = st.mouseY();
			float pt = st.partialTicks();
			if (this.visible) {
				int x = getX();
				int y = getY();
				this.isHovered = mouseX >= x && mouseY >= y && mouseX < x + this.width && mouseY < y + this.height;
				Draw.sprite(st, SPRITES.get(this.active, this.isHighlighted()), x, y, this.width, this.height);
			}
		}
	}
}
