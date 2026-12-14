package com.obscura.storage.screen;

import com.obscura.storage.client.ClientUtil;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPipeline;
import com.obscura.storage.client.Draw;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.obscura.storage.Content;
import com.obscura.storage.client.GuiStyle;
import com.obscura.storage.StorageMod;
import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.fluid.FluidNetwork;
import com.obscura.storage.fluid.FluidRender;
import com.obscura.storage.fluid.XpMath;
import com.obscura.storage.fluid.XpTransfer;
import com.obscura.storage.menu.StorageTerminalMenu;
import com.obscura.storage.screen.IScreen.Box;
import com.obscura.storage.screen.widget.IconButton;

/**
 * v6.0 FLUID: the terminal's Items/Fluids tabs, the fluid grid in place of the item grid, bucket clicks and the
 * XP buttons in the left button column. The screen calls in from a few places; all state is here.
 */
public class TerminalFluidView {
	private static final Identifier XP_DEPOSIT = GuiStyle.sprite("icons/xp_deposit");
	private static final Identifier XP_WITHDRAW = GuiStyle.sprite("icons/xp_withdraw");
	private static final Identifier TAB = GuiStyle.sprite("widget/side_tab");
	private static final Identifier TAB_SELECTED = GuiStyle.sprite("widget/side_tab_selected");
	private static final Identifier TAB_HOVERED = GuiStyle.sprite("widget/side_tab_hovered");
	private static final int TAB_X = 194, TAB_Y = 18, TAB_STEP = 28, TAB_SIZE = 26;

	private final AbstractStorageTerminalScreen<?> screen;
	private final StorageTerminalMenu menu;
	private boolean fluidsShown;
	private List<Map.Entry<FluidKey, Long>> shown = List.of();
	private int hovered = -1;
	private XpButton deposit, withdraw;
	private Tab itemsTab, fluidsTab;
	private Object tooltipFor;

	public TerminalFluidView(AbstractStorageTerminalScreen<?> screen, StorageTerminalMenu menu) {
		this.screen = screen;
		this.menu = menu;
	}

	public boolean isActive() {
		return fluidsShown;
	}

	/** Adds the tabs and the XP buttons; the XP buttons go below the 8 buttons of the left column. */
	public void init(Consumer<AbstractWidget> add) {
		int x = screen.getGuiLeft(), y = screen.getGuiTop();
		add.accept(itemsTab = new Tab(x + TAB_X, y + TAB_Y, false, new ItemStack(Content.terminal.get())));
		add.accept(fluidsTab = new Tab(x + TAB_X, y + TAB_Y + TAB_STEP, true, new ItemStack(Items.WATER_BUCKET)));
		add.accept(deposit = new XpButton(x - 18, y + 5 + 18 * 8, true));
		add.accept(withdraw = new XpButton(x - 18, y + 5 + 18 * 9, false));
		tooltipFor = null;
	}

	/** The XP buttons, for screens that lay out the left button column themselves. */
	public List<AbstractWidget> xpButtons() {
		return List.of(deposit, withdraw);
	}

	/** Puts the tabs on the panel's right edge again after the screen changed its leftPos (recipe book). */
	public void moveTabs() {
		int x = screen.getGuiLeft() + TAB_X, y = screen.getGuiTop() + TAB_Y;
		itemsTab.setPosition(x, y);
		fluidsTab.setPosition(x, y + TAB_STEP);
	}

	private void updateButtons() {
		boolean xpShown = fluidsShown && menu.fluidNetworkClient;
		deposit.setVisible(xpShown);
		withdraw.setVisible(xpShown);
		if (tooltipFor == menu.fluidsClient)return;
		tooltipFor = menu.fluidsClient;
		Map<FluidKey, Long> m = new java.util.HashMap<>();
		menu.fluidsClient.forEach(e -> m.merge(e.getKey(), e.getValue(), Long::sum));
		long points = XpTransfer.storedPoints(m);
		Component stored = Component.translatable("tooltip.simple_storage_remastered.xp_stored", points, XpMath.levelForPoints(points)).withStyle(ChatFormatting.GREEN);
		deposit.setTooltip(Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.xp_deposit").append("\n").append(stored)));
		withdraw.setTooltip(Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.xp_withdraw").append("\n").append(stored)));
	}

	/** Draws the fluid grid (in the screen's label pass, relative to the panel). */
	public void drawSlots(GuiGraphicsExtractor st, int mouseX, int mouseY) {
		String search = screen.searchField.getValue().toLowerCase(Locale.ROOT);
		List<Map.Entry<FluidKey, Long>> l = new ArrayList<>();
		for (Map.Entry<FluidKey, Long> e : menu.fluidsClient) {
			if (search.isEmpty() || FluidNetwork.name(e.getKey()).getString().toLowerCase(Locale.ROOT).contains(search))l.add(e);
		}
		shown = l;
		int rows = screen.getRowCount();
		int first = Math.max(0, (int) Math.ceil(l.size() / 9.0) - rows);
		first = Math.round(first * screen.currentScroll) * 9;
		hovered = -1;
		Font font = screen.getFont();
		for (int i = 0; i < rows * 9; i++) {
			int x = screen.slotStartX + (i % 9) * 18, y = screen.slotStartY + (i / 9) * 18;
			int idx = first + i;
			if (idx < l.size()) {
				FluidKey k = l.get(idx).getKey();
				TextureAtlasSprite sprite = FluidRender.sprite(k);
				int c = FluidRender.color(k);
				if (sprite != null)st.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, 16, 16, c | 0xFF000000);
				drawAmount(st, font, XpMath.formatMb(l.get(idx).getValue() / FluidNetwork.MB), x, y);
			}
			if (mouseX >= screen.getGuiLeft() + x - 1 && mouseY >= screen.getGuiTop() + y - 1 && mouseX < screen.getGuiLeft() + x + 17 && mouseY < screen.getGuiTop() + y + 17) {
				Draw.slotHighlight(st, x, y);
				if (idx < l.size())hovered = idx;
			}
		}
	}

	private static void drawAmount(GuiGraphicsExtractor st, Font fr, String s, int x, int y) {
		float scale = 0.6f;
		st.pose().pushMatrix();
		st.pose().scale(scale, scale);
		st.text(fr, s, (int) ((x + 16.0f - fr.width(s) * scale) / scale), (int) ((y + 16.0f - 7.0f * scale) / scale), 0xFFFFFFFF, true);
		st.pose().popMatrix();
	}

	/** After the screen rendered: the XP buttons follow the view and the stored XP, the fluid tooltip. */
	public void renderOverlay(GuiGraphicsExtractor st, int mouseX, int mouseY) {
		updateButtons();
		if (!fluidsShown)return;
		if (hovered < 0 || hovered >= shown.size() || !menu.getCarried().isEmpty())return;
		Map.Entry<FluidKey, Long> e = shown.get(hovered);
		long mb = e.getValue() / FluidNetwork.MB;
		List<Component> t = new ArrayList<>();
		t.add(FluidNetwork.name(e.getKey()));
		t.add(Component.translatable("tooltip.simple_storage_remastered.fluid.amount", String.format(Locale.ROOT, "%,d", mb / 1000), String.format(Locale.ROOT, "%,d", mb)).withStyle(ChatFormatting.GRAY));
		if (e.getKey().isExperience()) {
			long points = mb / XpMath.MB_PER_POINT;
			t.add(Component.translatable("tooltip.simple_storage_remastered.fluid.xp", points, XpMath.levelForPoints(points)).withStyle(ChatFormatting.GREEN));
		}
		for (String s : Component.translatable("tooltip.simple_storage_remastered.fluid.click").getString().split("\n"))t.add(Component.literal(s).withStyle(ChatFormatting.DARK_GRAY));
		st.setComponentTooltipForNextFrame(screen.getFont(), t, mouseX, mouseY);
	}

	/** A click in the fluid grid: a container on the cursor fills from the clicked fluid or empties into the network. */
	public boolean mouseClicked(double mouseX, double mouseY) {
		double x = mouseX - screen.getGuiLeft() - screen.slotStartX, y = mouseY - screen.getGuiTop() - screen.slotStartY;
		if (x < 0 || y < 0 || x >= 9 * 18 || y >= screen.getRowCount() * 18)return false;
		if (menu.getCarried().isEmpty())return true;
		if (hovered >= 0 && hovered < shown.size())menu.fillCursor(shown.get(hovered).getKey());
		else menu.emptyCursor();
		return true;
	}

	public void getExclusionAreas(Consumer<Box> consumer) {
		consumer.accept(new Box(screen.getGuiLeft() + TAB_X, screen.getGuiTop() + TAB_Y, TAB_SIZE, TAB_STEP + TAB_SIZE));
	}

	/** Items/Fluids side tab on the panel's right edge; the selected one is drawn lighter; both sit fully outside the panel. */
	private class Tab extends AbstractWidget {
		private final boolean fluids;
		private final ItemStack icon;

		Tab(int x, int y, boolean fluids, ItemStack icon) {
			super(x, y, TAB_SIZE, TAB_SIZE, Component.translatable("tooltip.simple_storage_remastered.terminal_tab." + (fluids ? "fluids" : "items")));
			this.fluids = fluids;
			this.icon = icon;
			setTooltip(Tooltip.create(getMessage()));
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor st) {
			int mouseX = st.mouseX(), mouseY = st.mouseY();
			float pt = st.partialTicks();
			boolean sel = fluidsShown == fluids;
			Draw.sprite(st, sel ? TAB_SELECTED : isHighlighted() ? TAB_HOVERED : TAB, getX(), getY(), TAB_SIZE, TAB_SIZE);
			st.item(icon, getX() + 4, getY() + 5);
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean doubleClick) {
			fluidsShown = fluids;
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput out) {
			defaultButtonNarrationText(out);
		}
	}

	/** Deposit or withdraw XP: click 1 level, right-click 10, Shift-click all. */
	private class XpButton extends IconButton {
		private final boolean deposit;

		XpButton(int x, int y, boolean deposit) {
			super(x, y, Component.translatable("tooltip.simple_storage_remastered." + (deposit ? "xp_deposit" : "xp_withdraw")), deposit ? XP_DEPOSIT : XP_WITHDRAW, b -> {});
			this.deposit = deposit;
			this.visible = false;
		}

		@Override
		protected boolean isValidClickButton(MouseButtonInfo button) {
			return ClientUtil.button(button.button()) == 0 || ClientUtil.button(button.button()) == 1;
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
			int button = ClientUtil.button(event.button());
			if (!active || !visible || !isValidClickButton(event.buttonInfo()) || !isMouseOver(event.x(), event.y()))return false;
			playDownSound(net.minecraft.client.Minecraft.getInstance().getSoundManager());
			menu.moveXp(deposit, Minecraft.getInstance().hasShiftDown() ? -1 : button == 1 ? 10 : 1);
			return true;
		}
	}
}
