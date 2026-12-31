package com.obscura.storage.screen;

import com.obscura.storage.menu.InventoryLinkMenu;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.stream.Collectors;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;

import com.obscura.storage.client.GuiStyle;
import com.obscura.storage.screen.GuiButton.CompositeButton;
import com.obscura.storage.network.NetworkHandler;
import com.obscura.storage.util.IDataReceiver;
import com.obscura.storage.inventory.ChannelVisibility;
import com.obscura.storage.inventory.RemoteConnections;
import com.obscura.storage.inventory.RemoteConnections.Channel;

public class InventoryLinkScreen extends PlatformContainerScreen<InventoryLinkMenu> implements IDataReceiver {
	private static final ResourceLocation gui = GuiStyle.sheet("inventory_link");
	private static ResourceLocation iconTex(String id) {
		return GuiStyle.sprite("icons/" + id);
	}

	private static final int LINES = 7;
	private EditBox textF;
	private Map<UUID, Channel> connections = new HashMap<>();
	private UUID selected;
	/** Whether the server offers party channels (Open Parties and Claims is loaded there). */
	private boolean partyAvailable;
	private int beaconLvl;
	private GuiButton createBtn, deleteBtn, publicBtn;
	private List<ListEntry> listEntries = new ArrayList<>();
	private List<UUID> sortedList = new ArrayList<>();
	protected float currentScroll;
	protected boolean isScrolling;
	protected boolean wasClicking;

	public InventoryLinkScreen(InventoryLinkMenu p_97741_, Inventory p_97742_, Component p_97743_) {
		super(p_97741_, p_97742_, p_97743_);
	}

	@Override
	public void receive(CompoundTag tag) {
		ListTag list = tag.getList("list", Tag.TAG_COMPOUND);
		RemoteConnections.load(list, connections);
		partyAvailable = tag.getBoolean("party");
		if(tag.contains("selected")) {
			selected = tag.getUUID("selected");
			Channel ch = connections.get(selected);
			if(ch != null)textF.setValue(ch.displayName);
		} else {
			selected = null;
		}
		beaconLvl = tag.getInt("lvl");
		Comparator<Entry<UUID, Channel>> cmp = Comparator.comparing(e -> e.getValue().visibility());
		cmp = cmp.thenComparing(e -> e.getValue().displayName);
		sortedList = connections.entrySet().stream().sorted(cmp).map(Entry::getKey).collect(Collectors.toList());
		update();
	}

	@Override
	protected void renderBg(GuiGraphics matrixStack, float partialTicks, int x, int y) {
		int i = (this.width - this.imageWidth) / 2;
		int j = (this.height - this.imageHeight) / 2;
		matrixStack.blit(gui, i, j, 0, 0, this.imageWidth, this.imageHeight);
	}

	@Override
	protected void renderLabels(GuiGraphics st, int p_97809_, int p_97810_) {
		st.drawString(font, this.title, this.titleLabelX, this.titleLabelY, GuiStyle.labelColor(), false);
		st.drawString(font, I18n.get("label.simple_storage_remastered.inventory_connector.beacon_level", beaconLvl), this.titleLabelX, this.titleLabelY + 10, GuiStyle.labelColor(), false);
	}

	@Override
	protected void init() {
		clearWidgets();
		super.init();
		createBtn = makeCompositeButton(leftPos + 121, topPos + 24, 0, b -> {
			String name = textF.getValue().trim();
			if (!name.isEmpty()) {
				sendEdit(null, new Channel(null, "", ChannelVisibility.byId(publicBtn.getState()), name));
			}
		});
		deleteBtn = makeCompositeButton(leftPos + 138, topPos + 24, 1, b -> {
			sendEdit(selected, null);
		});
		publicBtn = makeCompositeButton(leftPos + 155, topPos + 24, 2, b -> {
			// Party is skipped when the server has no party mod
			ChannelVisibility next = ChannelVisibility.byId(publicBtn.getState()).next(partyAvailable, hasShiftDown());
			if(selected != null && connections.containsKey(selected)) {
				Channel ch = connections.get(selected);
				if(ch.owner.equals(minecraft.player.getUUID())) {
					ch.setVisibility(next);
					publicBtn.setState(next.ordinal());
					sendEdit(selected, ch);
				}
			} else
				publicBtn.setState(next.ordinal());
		});
		publicBtn.tooltipFactory = s -> Tooltip.create(visibilityName(ChannelVisibility.byId(s)));
		publicBtn.narrate("inv_link_visibility");
		publicBtn.narrationState = s -> ChannelVisibility.byId(s).name().toLowerCase(Locale.ROOT);
		textF = new EditBox(font, leftPos + 13, topPos + 28, 105, font.lineHeight, Component.translatable("narrator.simple_storage_remastered.inventory_link_channel"));
		textF.setMaxLength(50);
		textF.setBordered(false);
		textF.setVisible(true);
		textF.setTextColor(16777215);
		textF.setValue("");
		textF.setResponder(t -> {
			selected = null;
			for (Entry<UUID, Channel> e : connections.entrySet()) {
				if(e.getValue().displayName.equals(t)) {
					selected = e.getKey();
					break;
				}
			}
			update();
		});
		addRenderableWidget(textF);
		listEntries.clear();
		for(int i = 0;i<LINES;i++) {
			listEntries.add(new ListEntry(leftPos + 12, topPos + 42 + i * 16, i));
		}
		update();
	}

	public CompositeButton makeCompositeButton(int x, int y, int tile, OnPress pressable) {
		CompositeButton btn = new CompositeButton(x, y, tile, pressable);
		btn.texX = 176;
		btn.texY = 0;
		btn.texture = gui;
		btn.iconFactory = s -> switch (tile) {
		case 0 -> iconTex("add");
		case 1 -> iconTex("deny");
		case 2 -> visibilityIcon(ChannelVisibility.byId(s));
		default -> null;
		};
		addRenderableWidget(btn);
		return btn;
	}

	private static ResourceLocation visibilityIcon(ChannelVisibility v) {
		return switch (v) {
		case PUBLIC -> iconTex("lock_off");
		case PARTY -> iconTex("lock_party");
		case PRIVATE -> iconTex("lock_on");
		};
	}

	private static Component visibilityName(ChannelVisibility v) {
		return Component.translatable("tooltip.simple_storage_remastered.inv_link." + v.name().toLowerCase(Locale.ROOT));
	}

	private void sendEdit(UUID id, Channel ch) {
		CompoundTag tag = new CompoundTag();
		if(id != null)tag.putUUID("id", id);
		if(ch != null)ch.saveNet(tag);
		NetworkHandler.sendDataToServer(tag);
	}

	private void sendSelect(UUID id) {
		CompoundTag tag = new CompoundTag();
		tag.putUUID("id", id);
		tag.putBoolean("select", true);
		NetworkHandler.sendDataToServer(tag);
	}

	private void update() {
		if(selected != null && connections.containsKey(selected)) {
			deleteBtn.active = true;
			Channel ch = connections.get(selected);
			publicBtn.setState(ch.visibility().ordinal());
			boolean owner = ch.owner.equals(minecraft.player.getUUID());
			publicBtn.active = owner;
			createBtn.active = false;
		} else {
			deleteBtn.active = false;
			publicBtn.setState(0);
			createBtn.active = !textF.getValue().trim().isEmpty();
		}
	}

	public class ListEntry extends ButtonExt {
		private int id;

		public ListEntry(int x, int y, int id) {
			super(x, y, 106, 16, Component.empty(), null);
			this.id = id;
			addRenderableWidget(this);
		}

		/**
		 * Draws this button to the screen.
		 */
		@Override
		public void renderWidget(GuiGraphics st, int mouseX, int mouseY, float pt) {
			if (this.visible) {
				UUID id = getId();
				if(id != null) {
					int x = getX();
					int y = getY();
					Channel chn = connections.get(id);
					RenderSystem.setShader(GameRenderer::getPositionTexShader);
					RenderSystem.setShaderTexture(0, gui);
					RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, this.alpha);
					RenderSystem.enableBlend();
					RenderSystem.defaultBlendFunc();
					RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
					this.isHovered = mouseX >= x && mouseY >= y && mouseX < x + this.width && mouseY < y + this.height;
					int i = this.getYImage(this.isHoveredOrFocused());
					st.blit(gui, x, y, id.equals(selected) ? 106 : 0, 166 + i * 16, this.width, this.height);
					if(chn.visibility() == ChannelVisibility.PARTY)
						st.blit(visibilityIcon(ChannelVisibility.PARTY), x + this.width - 16, y, 0, 0, 16, 16, 16, 16);
					else
						st.blit(gui, x + this.width - 16, y, 208 + (chn.publicChannel ? 16 : 0), 0, 16, 16);
					int j = 0xffffffff;
					st.drawCenteredString(font, chn.displayName, x + this.width / 2, y + (this.height - 8) / 2, j | Mth.ceil(this.alpha * 255.0F) << 24);
				}
			}
		}

		@Override
		public void onPress() {
			UUID id = getId();
			if(id != null) {
				sendSelect(id);
			}
		}

		private UUID getId() {
			int i = sortedList.size() - LINES;
			int j = (int) (currentScroll * i + 0.5D);
			if (j < 0) {
				j = 0;
			}
			if(this.id + j < sortedList.size()) {
				return sortedList.get(this.id + j);
			}
			return null;
		}
	}

	private boolean needsScrollBars() {
		return sortedList.size() > LINES;
	}

	@Override
	public void render(GuiGraphics st, int mouseX, int mouseY, float partialTicks) {
		this.renderBackground(st, mouseX, mouseY, partialTicks);
		boolean flag = GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT) != GLFW.GLFW_RELEASE;
		int i = this.leftPos;
		int j = this.topPos;
		int k = i + 122;
		int l = j + 42;
		int i1 = k + 14;
		int j1 = l + sortedList.size() * 16;

		if (!this.wasClicking && flag && mouseX >= k && mouseY >= l && mouseX < i1 && mouseY < j1) {
			this.isScrolling = this.needsScrollBars();
		}

		if (!flag) {
			this.isScrolling = false;
		}
		this.wasClicking = flag;

		if (this.isScrolling) {
			this.currentScroll = (mouseY - l - 7.5F) / (j1 - l - 15.0F);
			this.currentScroll = Mth.clamp(this.currentScroll, 0.0F, 1.0F);
		}
		super.render(st, mouseX, mouseY, partialTicks);

		i = k;
		j = l;
		k = j1;
		drawScroll(st, i, j + (int) ((k - j - 17) * this.currentScroll), this.needsScrollBars());

		this.renderTooltip(st, mouseX, mouseY);
		for (ListEntry e : listEntries) {
			if (e.isHovered()) {
				UUID id = e.getId();
				Channel chn = id != null ? connections.get(id) : null;
				if (chn != null)st.renderComponentTooltip(font, channelTooltip(chn), mouseX, mouseY);
				break;
			}
		}
	}

	/** Owner and visibility of a channel in the list. */
	private List<Component> channelTooltip(Channel chn) {
		List<Component> tt = new ArrayList<>();
		if (chn.ownerName != null && !chn.ownerName.isEmpty()) {
			boolean owner = chn.owner != null && chn.owner.equals(minecraft.player.getUUID());
			tt.add(Component.translatable("tooltip.simple_storage_remastered.inventory_connector.channel.owner" + (owner ? ".self" : ""), chn.ownerName));
		} else {
			tt.add(Component.translatable("tooltip.simple_storage_remastered.inventory_connector.channel.owner.unknown"));
		}
		tt.add(visibilityName(chn.visibility()));
		return tt;
	}

	@Override
	public boolean keyPressed(int p_keyPressed_1_, int p_keyPressed_2_, int p_keyPressed_3_) {
		if (p_keyPressed_1_ == 256) {
			this.onClose();
			return true;
		}
		if(p_keyPressed_1_ == GLFW.GLFW_KEY_TAB)return super.keyPressed(p_keyPressed_1_, p_keyPressed_2_, p_keyPressed_3_);
		return !this.textF.keyPressed(p_keyPressed_1_, p_keyPressed_2_, p_keyPressed_3_) && !this.textF.canConsumeInput() ? super.keyPressed(p_keyPressed_1_, p_keyPressed_2_, p_keyPressed_3_) : true;
	}

	@Override
	public boolean charTyped(char p_charTyped_1_, int p_charTyped_2_) {
		if(textF.charTyped(p_charTyped_1_, p_charTyped_2_))return true;
		return super.charTyped(p_charTyped_1_, p_charTyped_2_);
	}

	@Override
	public boolean mouseScrolled(double p_mouseScrolled_1_, double p_mouseScrolled_3_, double p_mouseScrolled_5_) {
		if (!this.needsScrollBars()) {
			return false;
		} else {
			int i = sortedList.size() - LINES;
			this.currentScroll = (float)(this.currentScroll - p_mouseScrolled_5_ / i);
			this.currentScroll = Mth.clamp(this.currentScroll, 0.0F, 1.0F);
			return true;
		}
	}
}
