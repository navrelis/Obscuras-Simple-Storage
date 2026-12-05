package com.obscura.storage.screen;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.menu.CraftingTerminalMenu;
import com.obscura.storage.menu.WorkshopTerminalMenu;
import com.obscura.storage.menu.workshop.UpgradeSlot;
import com.obscura.storage.menu.workshop.WorkshopMode;
import com.obscura.storage.menu.workshop.AnvilArea;
import com.obscura.storage.menu.workshop.EnchantingArea;
import com.obscura.storage.screen.workshop.EnchantingPanel;
import com.obscura.storage.screen.workshop.AnvilPanel;
import com.obscura.storage.screen.workshop.GrindstonePanel;
import com.obscura.storage.screen.workshop.SmithingPanel;
import com.obscura.storage.screen.workshop.StonecutterPanel;
import com.obscura.storage.screen.workshop.WorkshopPanel;

/** The Crafting Terminal's screen with mode tabs above the panel and the upgrade column below the scroll bar. */
public class WorkshopTerminalScreen extends CraftingTerminalScreen {
	private static final ResourceLocation TABS = ResourceLocation.tryBuild(StorageMod.modid, "textures/gui/workshop/tabs.png");
	private static final ResourceLocation[] GUIS = new ResourceLocation[WorkshopMode.VALUES.length];
	private static final ResourceLocation[] GHOSTS = new ResourceLocation[WorkshopMode.VALUES.length];
	static {
		for (WorkshopMode m : WorkshopMode.VALUES) {
			GUIS[m.ordinal()] = ResourceLocation.tryBuild(StorageMod.modid, "textures/gui/workshop/" + m.id() + ".png");
			GHOSTS[m.ordinal()] = ResourceLocation.tryBuild(StorageMod.modid, "icons/upgrade_" + m.id());
		}
	}
	private static final int TAB_W = 27;
	protected final WorkshopTerminalMenu workshop;
	private final WorkshopPanel[] panels = new WorkshopPanel[WorkshopMode.VALUES.length];

	public WorkshopTerminalScreen(WorkshopTerminalMenu menu, Inventory inv, Component title) {
		super(menu, inv, title);
		workshop = menu;
		panels[WorkshopMode.ANVIL.ordinal()] = new AnvilPanel(menu, ((AnvilArea) menu.getArea(WorkshopMode.ANVIL)).getMenu(), Minecraft.getInstance().font);
		panels[WorkshopMode.SMITHING.ordinal()] = new SmithingPanel((SmithingMenu) menu.getArea(WorkshopMode.SMITHING).vanilla(), Minecraft.getInstance().font);
		panels[WorkshopMode.STONECUTTER.ordinal()] = new StonecutterPanel(menu, (StonecutterMenu) menu.getArea(WorkshopMode.STONECUTTER).vanilla(), Minecraft.getInstance().font);
		panels[WorkshopMode.GRINDSTONE.ordinal()] = new GrindstonePanel((GrindstoneMenu) menu.getArea(WorkshopMode.GRINDSTONE).vanilla());
		panels[WorkshopMode.ENCHANTING.ordinal()] = new EnchantingPanel(menu, (EnchantingArea) menu.getArea(WorkshopMode.ENCHANTING), Minecraft.getInstance().font);
	}

	/** The open mode's panel, or null. */
	private WorkshopPanel panel() {
		return panels[workshop.getMode().ordinal()];
	}

	/** Top of the work area: tall mode moves it down with the player's inventory. */
	private int panelY() {
		return topPos + (rowCount - textureSlotCount) * 18;
	}

	/** The menu type as the Crafting Terminal's screens take it: this screen is one of them. */
	@SuppressWarnings("unchecked")
	public static MenuType<CraftingTerminalMenu> menuType() {
		return (MenuType<CraftingTerminalMenu>) (MenuType<?>) Content.workshopTerminalMenu.get();
	}

	public static CraftingTerminalScreen create(CraftingTerminalMenu menu, Inventory inv, Component title) {
		return new WorkshopTerminalScreen((WorkshopTerminalMenu) menu, inv, title);
	}

	@Override
	public ResourceLocation getGui() {
		return GUIS[workshop.getMode().ordinal()];
	}

	@Override
	protected void init() {
		super.init();
		workshop.onModeChange = this::onModeChange;
		boolean crafting = workshop.getMode() == WorkshopMode.CRAFTING;
		btnClr.visible = crafting;
		recipeBookButton.visible = crafting;
		if (panel() != null) {
			panel().init(leftPos, panelY());
			panel().addWidgets(leftPos, panelY(), this::addRenderableWidget);
		}
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (key != 256 && panel() != null && panel().isTyping()) {
			panel().keyPressed(key, scan, mods);
			return true;// the inventory key types into the field
		}
		return super.keyPressed(key, scan, mods);
	}

	@Override
	public void containerTick() {
		super.containerTick();
		if (panel() != null)panel().tick();
	}

	@Override
	protected boolean isTyping() {
		return super.isTyping() || panel() != null && panel().isTyping();
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double xd, double yd) {
		if (panel() != null && panel().mouseScrolled(leftPos, panelY(), mouseX, mouseY, yd))return true;
		return super.mouseScrolled(mouseX, mouseY, xd, yd);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
		if (panel() != null && button == 0 && panel().mouseDragged(leftPos, panelY(), mouseX, mouseY))return true;
		return super.mouseDragged(mouseX, mouseY, button, dx, dy);
	}

	private void onModeChange() {
		if (minecraft == null)return;
		if (workshop.getMode() != WorkshopMode.CRAFTING && getRecipeBookComponent().isVisible())
			getRecipeBookComponent().toggleVisibility();
		String search = searchField.getValue();
		init();
		searchField.setValue(search);
	}

	@Override
	protected boolean showBeaconIcon() {
		return false;// its place holds the upgrade column
	}

	@Override
	protected void renderBg(GuiGraphics st, float partialTicks, int mouseX, int mouseY) {
		List<WorkshopMode> modes = workshop.getAvailableModes();
		int selected = modes.indexOf(workshop.getMode());
		for (int i = 0; i < modes.size(); i++)
			if (i != selected)st.blit(TABS, leftPos + TAB_W * i, topPos - 26, 0, 0, 26, 28, 64, 32);
		super.renderBg(st, partialTicks, mouseX, mouseY);
		if (selected >= 0)st.blit(TABS, leftPos + TAB_W * selected, topPos - 28, 32, 0, 26, 32, 64, 32);
		for (int i = 0; i < modes.size(); i++)
			st.renderItem(new ItemStack(modes.get(i).icon), leftPos + TAB_W * i + 5, topPos - (i == selected ? 21 : 20));
		if (panel() != null)panel().render(st, leftPos, panelY(), mouseX, mouseY);
		for (Slot s : workshop.getUpgradeSlots())
			if (!s.hasItem())st.blitSprite(GHOSTS[((UpgradeSlot) s).mode.ordinal()], leftPos + s.x, topPos + s.y, 16, 16);
	}

	@Override
	public void render(GuiGraphics st, int mouseX, int mouseY, float partialTicks) {
		super.render(st, mouseX, mouseY, partialTicks);
		WorkshopMode tab = tabAt(mouseX, mouseY);
		if (tab != null)st.renderTooltip(font, new ItemStack(tab.icon).getHoverName(), mouseX, mouseY);
		else if (panel() != null && menu.getCarried().isEmpty())panel().renderTooltip(st, leftPos, panelY(), mouseX, mouseY);
	}

	private WorkshopMode tabAt(double mouseX, double mouseY) {
		if (mouseY < topPos - 28 || mouseY >= topPos || mouseX < leftPos)return null;
		List<WorkshopMode> modes = workshop.getAvailableModes();
		int i = (int) (mouseX - leftPos) / TAB_W;
		return i < modes.size() && (mouseX - leftPos) % TAB_W < 26 ? modes.get(i) : null;
	}

	@Override
	public boolean mouseClicked(double x, double y, int b) {
		WorkshopMode tab = tabAt(x, y);
		if (tab != null) {
			if (tab != workshop.getMode())minecraft.gameMode.handleInventoryButtonClick(menu.containerId, WorkshopTerminalMenu.MODE_BUTTON + tab.ordinal());
			return true;
		}
		if (panel() != null && panel().mouseClicked(leftPos, panelY(), x, y, b))return true;
		return super.mouseClicked(x, y, b);
	}

	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeftIn, int guiTopIn, int mouseButton) {
		return tabAt(mouseX, mouseY) == null && super.hasClickedOutside(mouseX, mouseY, guiLeftIn, guiTopIn, mouseButton);
	}
}
