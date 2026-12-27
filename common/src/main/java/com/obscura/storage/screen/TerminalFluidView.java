package com.obscura.storage.screen;

import com.obscura.storage.client.ClientUtil;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import com.obscura.storage.client.GuiStyle;
import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.fluid.FluidNetwork;
import com.obscura.storage.fluid.FluidRender;
import com.obscura.storage.fluid.XpMath;
import com.obscura.storage.fluid.XpTransfer;
import com.obscura.storage.menu.StorageTerminalMenu;
import com.obscura.storage.screen.widget.IconButton;
import com.obscura.storage.screen.widget.ToggleButton;

/**
 * v6.0 FLUID: the fluids as cells after the items in the terminal grid, the "fluids only" toggle, bucket clicks and the
 * XP buttons in the left button column. The screen calls in from a few places; all state is here.
 */
public class TerminalFluidView {
	private static final Identifier XP_DEPOSIT = GuiStyle.sprite("icons/xp_deposit");
	private static final Identifier XP_WITHDRAW = GuiStyle.sprite("icons/xp_withdraw");

	private final AbstractStorageTerminalScreen<?> screen;
	private final StorageTerminalMenu menu;
	private boolean fluidsOnly;
	private List<Map.Entry<FluidKey, Long>> shown = List.of();
	private int hovered = -1;
	private XpButton deposit, withdraw;
	private ToggleButton fluidsOnlyButton;
	private Object tooltipFor;

	public TerminalFluidView(AbstractStorageTerminalScreen<?> screen, StorageTerminalMenu menu) {
		this.screen = screen;
		this.menu = menu;
	}

	/** Adds the "fluids only" toggle and the XP buttons; they go below the 8 buttons of the left column. */
	public void init(Consumer<AbstractWidget> add) {
		int x = screen.getGuiLeft(), y = screen.getGuiTop();
		add.accept(fluidsOnlyButton = ToggleButton.builder(x - 18, y + 5 + 18 * 8).
				name(Component.translatable("narrator.simple_storage_remastered.terminal_fluids_only")).
				iconOff(GuiStyle.sprite("icons/fluids_only_off")).
				iconOn(GuiStyle.sprite("icons/fluids_only_on")).
				build(n -> {
					fluidsOnly = n;
					fluidsOnlyButton.setState(n);
					screen.currentScroll = 0;
					update();
				}));
		fluidsOnlyButton.setTooltip(Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.fluidsOnly_off")), Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.fluidsOnly_on")));
		fluidsOnlyButton.setState(fluidsOnly);
		add.accept(deposit = new XpButton(x - 18, y + 5 + 18 * 9, true));
		add.accept(withdraw = new XpButton(x - 18, y + 5 + 18 * 10, false));
		tooltipFor = null;
	}

	/** The extra buttons, for screens that lay out the left button column themselves. */
	public List<AbstractWidget> columnButtons() {
		return List.of(fluidsOnlyButton, deposit, withdraw);
	}

	private void updateButtons() {
		deposit.visible = withdraw.visible = fluidsOnly && menu.fluidNetworkClient;
		if (tooltipFor == menu.fluidsClient)return;
		tooltipFor = menu.fluidsClient;
		Map<FluidKey, Long> m = new java.util.HashMap<>();
		menu.fluidsClient.forEach(e -> m.merge(e.getKey(), e.getValue(), Long::sum));
		long points = XpTransfer.storedPoints(m);
		Component stored = Component.translatable("tooltip.simple_storage_remastered.xp_stored", points, XpMath.levelForPoints(points)).withStyle(ChatFormatting.GREEN);
		deposit.setTooltip(Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.xp_deposit").append("\n").append(stored)));
		withdraw.setTooltip(Tooltip.create(Component.translatable("tooltip.simple_storage_remastered.xp_withdraw").append("\n").append(stored)));
	}

	/** Every frame before the grid is used: the fluids matching the search become the cells after the items. */
	public void update() {
		String search = screen.searchField.getValue().toLowerCase(Locale.ROOT);
		List<Map.Entry<FluidKey, Long>> l = new ArrayList<>();
		for (Map.Entry<FluidKey, Long> e : menu.fluidsClient) {
			if (search.isEmpty() || FluidNetwork.name(e.getKey()).getString().toLowerCase(Locale.ROOT).contains(search))l.add(e);
		}
		shown = l;
		if (menu.fluidCells != l.size() || menu.itemsHidden != fluidsOnly) {
			menu.fluidCells = l.size();
			menu.itemsHidden = fluidsOnly;
			menu.scrollTo(screen.currentScroll);
		}
	}

	/** Whether the item slots are hidden and the grid shows fluids only. */
	public boolean isFluidsOnly() {
		return fluidsOnly;
	}

	/** Draws the fluid cells (in the screen's label pass, relative to the panel); item cells are drawn by the screen. */
	public void drawSlots(GuiGraphicsExtractor st, int mouseX, int mouseY) {
		int rows = screen.getRowCount();
		int items = fluidsOnly ? 0 : menu.itemListClientSorted.size();
		hovered = -1;
		Font font = screen.getFont();
		for (int i = 0; i < rows * 9; i++) {
			int x = screen.slotStartX + (i % 9) * 18, y = screen.slotStartY + (i / 9) * 18;
			int idx = TerminalGrid.fluidIndex(menu.firstRow * 9 + i, items, shown.size());
			if (idx >= 0) {
				FluidKey k = shown.get(idx).getKey();
				TextureAtlasSprite sprite = FluidRender.sprite(k);
				int c = FluidRender.color(k);
				if (sprite != null)st.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, 16, 16, c | 0xFF000000);
				drawAmount(st, font, XpMath.formatMb(shown.get(idx).getValue() / FluidNetwork.MB), x, y);
			}
			if (mouseX >= screen.getGuiLeft() + x - 1 && mouseY >= screen.getGuiTop() + y - 1 && mouseX < screen.getGuiLeft() + x + 17 && mouseY < screen.getGuiTop() + y + 17) {
				if (fluidsOnly)Draw.slotHighlight(st, x, y);
				if (idx >= 0)hovered = idx;
			}
		}
	}

	/** The fluid cell under the mouse as of the last draw, -1 for none. */
	public boolean isOverFluid() {
		return hovered >= 0;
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

	/**
	 * A click in the grid. Fluids only: a container on the cursor fills from the clicked fluid or empties into the network.
	 * Mixed: the same on a fluid cell (the server empties a full container), any other cell is left to the item grid.
	 */
	public boolean mouseClicked(double mouseX, double mouseY) {
		double x = mouseX - screen.getGuiLeft() - screen.slotStartX, y = mouseY - screen.getGuiTop() - screen.slotStartY;
		if (x < 0 || y < 0 || x >= 9 * 18 || y >= screen.getRowCount() * 18)return false;
		if (!fluidsOnly && hovered < 0)return false;
		if (menu.getCarried().isEmpty())return true;
		if (hovered >= 0 && hovered < shown.size())menu.fillCursor(shown.get(hovered).getKey());
		else menu.emptyCursor();
		return true;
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
