package com.obscura.storage.screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.Minecraft;
import com.obscura.storage.client.Draw;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;


import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import com.obscura.storage.client.GuiStyle;
import com.obscura.storage.StorageMod;
import com.obscura.storage.inventory.ChannelVisibility;
import com.obscura.storage.menu.InventoryLinkMenu;
import com.obscura.storage.menu.InventoryLinkMenu.LinkChannel;
import com.obscura.storage.network.NetworkHandler;
import com.obscura.storage.screen.widget.IconButton;
import com.obscura.storage.screen.widget.ListWidget;
import com.obscura.storage.screen.widget.EnumCycleButton;
import com.obscura.storage.util.IDataReceiver;

public class InventoryLinkScreen extends PlatformContainerScreen<InventoryLinkMenu> implements IDataReceiver {
	private static final Identifier gui = GuiStyle.sheet("inventory_link");
	private static final Identifier privateChannel = GuiStyle.sprite("icons/lock_on");
	private static final Identifier publicChannel = GuiStyle.sprite("icons/lock_off");
	private static final Identifier partyChannel = GuiStyle.sprite("icons/lock_party");
	private EditBox textF;
	private Map<UUID, LinkChannel> connections = new HashMap<>();
	private IconButton createBtn, deleteBtn;
	private EnumCycleButton<ChannelVisibility> publicBtn;
	/** Whether the server offers party channels (Open Parties and Claims is loaded there). */
	private boolean partyAvailable;
	private List<LinkChannel> sortedList = new ArrayList<>();
	private ListHandler channelsList;
	protected float currentScroll;
	protected boolean isScrolling;
	protected boolean wasClicking;

	public InventoryLinkScreen(InventoryLinkMenu p_97741_, Inventory p_97742_, Component p_97743_) {
		super(p_97741_, p_97742_, p_97743_);
	}

	@Override
	public void receive(CompoundTag tag) {
		ListTag list = tag.getListOrEmpty("list");
		LinkChannel.loadAll(list, connections);
		partyAvailable = tag.getBooleanOr("party", false);
		if(tag.contains("selected")) {
			var sel = tag.read("selected", UUIDUtil.CODEC).orElseThrow();
			var selC = connections.get(sel);
			if (selC != null) {
				channelsList.setSelected(selC);
				textF.setValue(selC.displayName);
			} else {
				channelsList.setSelected(null);
			}
		} else {
			channelsList.setSelected(null);
		}
		Comparator<LinkChannel> cmp = Comparator.comparing(e -> e.visibility);
		cmp = cmp.thenComparing(e -> e.displayName);
		sortedList = connections.values().stream().sorted(cmp).collect(Collectors.toList());
		update();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor matrixStack) {
		int x = matrixStack.mouseX(), y = matrixStack.mouseY();
		float partialTicks = matrixStack.partialTicks();
		super.extractBackground(matrixStack);
		int i = (this.width - this.imageWidth) / 2;
		int j = (this.height - this.imageHeight) / 2;
		Draw.blit(matrixStack, gui, i, j, 0, 0, this.imageWidth, this.imageHeight);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor st) {
		int p_97809_ = st.mouseX(), p_97810_ = st.mouseY();
		st.text(font, this.title, this.titleLabelX, this.titleLabelY, GuiStyle.labelColor(), false);
		st.text(font, I18n.get("label.simple_storage_remastered.inventory_connector.beacon_level", menu.beaconLvl), this.titleLabelX, this.titleLabelY + 10, GuiStyle.labelColor(), false);
	}

	@Override
	protected void init() {
		clearWidgets();
		super.init();
		createBtn = addRenderableWidget(new IconButton(leftPos + 121, topPos + 24, Component.translatable(""), GuiStyle.sprite("icons/add"), b -> {
			String name = textF.getValue().trim();
			if (!name.isEmpty()) {
				sendEdit(null, new LinkChannel(publicBtn.getState(), name));
			}
		}));
		deleteBtn = addRenderableWidget(new IconButton(leftPos + 138, topPos + 24, Component.translatable(""), GuiStyle.sprite("icons/deny"), b -> {
			sendEdit(channelsList.getSelected(), null);
		}));
		publicBtn = addRenderableWidget(new EnumCycleButton<>(leftPos + 155, topPos + 24, Component.translatable("narrator.simple_storage_remastered.inv_link_visibility"), "", ChannelVisibility.VALUES, s -> {
			// Party is skipped when the server has no party mod
			ChannelVisibility next = publicBtn.getState().next(partyAvailable, Minecraft.getInstance().hasShiftDown());
			var sel = channelsList.getSelected();
			if(sel == null) {
				publicBtn.setState(next);
			} else if(sel.owner.equals(minecraft.player.getUUID())) {
				sel.visibility = next;
				publicBtn.setState(next);
				sendEdit(sel, sel);
			}
		}));
		publicBtn.icon = InventoryLinkScreen::visibilityIcon;
		publicBtn.tooltipFactory = v -> Tooltip.create(visibilityName(v));

		channelsList = new ListHandler(leftPos + 12, topPos + 42);
		channelsList.setList(() -> sortedList);
		addRenderableWidget(channelsList);

		textF = new EditBox(font, leftPos + 13, topPos + 28, 105, font.lineHeight, Component.translatable("narrator.simple_storage_remastered.inventory_link_channel"));
		textF.setMaxLength(50);
		textF.setBordered(false);
		textF.setVisible(true);
		textF.setTextColor(0xFFFFFFFF);
		textF.setValue("");
		textF.setResponder(t -> {
			channelsList.setSelected(null);
			for (Entry<UUID, LinkChannel> e : connections.entrySet()) {
				if(e.getValue().displayName.equals(t)) {
					channelsList.setSelected(e.getValue());
					break;
				}
			}
			update();
		});
		addRenderableWidget(textF);
		update();
	}

	private static Identifier visibilityIcon(ChannelVisibility v) {
		return switch (v) {
		case PUBLIC -> publicChannel;
		case PARTY -> partyChannel;
		case PRIVATE -> privateChannel;
		};
	}

	private static Component visibilityName(ChannelVisibility v) {
		return Component.translatable("tooltip.simple_storage_remastered.inv_link." + v.name().toLowerCase(Locale.ROOT));
	}

	private void sendEdit(LinkChannel id, LinkChannel ch) {
		CompoundTag tag = new CompoundTag();
		if(id != null)tag.store("id", UUIDUtil.CODEC, id.id);
		if(ch != null)ch.saveToServer(tag);
		NetworkHandler.sendDataToServer(tag);
	}

	private void sendSelect(UUID id) {
		CompoundTag tag = new CompoundTag();
		tag.store("id", UUIDUtil.CODEC, id);
		tag.putBoolean("select", true);
		NetworkHandler.sendDataToServer(tag);
	}

	private void update() {
		var sel = channelsList.getSelected();
		if(sel != null) {
			deleteBtn.active = true;
			publicBtn.setState(sel.visibility);
			boolean owner = sel.owner.equals(minecraft.player.getUUID());
			publicBtn.active = owner;
			createBtn.active = false;
		} else {
			deleteBtn.active = false;
			publicBtn.setState(ChannelVisibility.PRIVATE);
			createBtn.active = !textF.getValue().trim().isEmpty();
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor st) {
		int mouseX = st.mouseX(), mouseY = st.mouseY();
		float partialTicks = st.partialTicks();
		channelsList.preRender(mouseX, mouseY);
		super.extractRenderState(st);
		channelsList.tooltip(st, mouseX, mouseY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int p_keyPressed_1_ = event.key(), p_keyPressed_2_ = event.keycode(), p_keyPressed_3_ = event.modifiers();
		if (p_keyPressed_1_ == 256) {
			this.onClose();
			return true;
		}
		if(p_keyPressed_1_ == InputConstants.KEY_TAB)return super.keyPressed(event);
		return !this.textF.keyPressed(event) && !this.textF.canConsumeInput() ? super.keyPressed(event) : true;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		char p_charTyped_1_ = (char) event.codepoint();
		int p_charTyped_2_ = 0;
		if(textF.charTyped(event))return true;
		return super.charTyped(event);
	}

	public class ListHandler extends ListWidget<LinkChannel> {

		public ListHandler(int x, int y) {
			super(x, y, 114, 100, 16, Component.empty());
		}

		@Override
		protected Font getFont() {
			return font;
		}

		@Override
		protected void addButton(AbstractWidget btn) {
			addRenderableWidget(btn);
		}

		@Override
		protected Component toComponent(LinkChannel data) {
			return Component.literal(data.displayName);
		}

		@Override
		protected void extractTooltip(GuiGraphicsExtractor graphics, LinkChannel data, int mouseX, int mouseY) {
			List<Component> tt = new ArrayList<>();
			if (!data.ownerName.isEmpty()) {
				boolean owner = data.owner.equals(minecraft.player.getUUID());
				tt.add(Component.translatable("tooltip.simple_storage_remastered.inventory_connector.channel.owner" + (owner ? ".self" : ""), data.ownerName));
			} else {
				tt.add(Component.translatable("tooltip.simple_storage_remastered.inventory_connector.channel.owner.unknown"));
			}
			tt.add(visibilityName(data.visibility));

			graphics.setTooltipForNextFrame(font, tt, Optional.empty(), mouseX, mouseY);
		}

		@Override
		protected void renderEntry(GuiGraphicsExtractor st, int x, int y, int width, int height, LinkChannel id, int mouseX,
				int mouseY, float pt) {
			Draw.sprite(st, visibilityIcon(id.visibility), x + width - 16, y, 16, 16);
		}

		@Override
		protected void selectionChanged(LinkChannel to) {
			sendSelect(to.id);
			update();
		}
	}

	@Override
	public void getExclusionAreas(Consumer<Box> consumer) {
	}
}
