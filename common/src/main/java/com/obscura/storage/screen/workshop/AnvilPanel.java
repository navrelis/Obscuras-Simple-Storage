package com.obscura.storage.screen.workshop;

import net.minecraft.client.input.KeyEvent;
import java.util.function.Consumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.menu.WorkshopTerminalMenu;

/** The anvil's name field and cost, like vanilla's screen. */
public class AnvilPanel implements WorkshopPanel {
	private final WorkshopTerminalMenu menu;
	private final AnvilMenu anvil;
	private final Font font;
	private EditBox name;
	private ItemStack lastInput = ItemStack.EMPTY;

	public AnvilPanel(WorkshopTerminalMenu menu, AnvilMenu anvil, Font font) {
		this.menu = menu;
		this.anvil = anvil;
		this.font = font;
	}

	@Override
	public void addWidgets(int x, int y, Consumer<AbstractWidget> add) {
		String old = name != null ? name.getValue() : "";
		name = new EditBox(font, x + 62, y + 115, 103, 12, Component.translatable("container.repair"));
		name.setCanLoseFocus(true);
		name.setTextColor(-1);
		name.setTextColorUneditable(-1);
		name.setBordered(false);
		name.setMaxLength(50);
		name.setValue(old);
		name.setResponder(this::onNameChanged);
		name.setEditable(anvil.getSlot(0).hasItem());
		add.accept(name);
	}

	private void onNameChanged(String text) {
		Slot slot = anvil.getSlot(0);
		if (!slot.hasItem())return;
		String s = text;
		if (!slot.getItem().has(DataComponents.CUSTOM_NAME) && s.equals(slot.getItem().getHoverName().getString()))s = "";
		if (anvil.setItemName(s)) {
			CompoundTag tag = new CompoundTag();
			tag.putString(WorkshopTerminalMenu.ANVIL_NAME, s);
			menu.sendMessage(tag);
		}
	}

	@Override
	public void tick() {
		ItemStack in = anvil.getSlot(0).getItem();
		if (!ItemStack.matches(in, lastInput)) {
			lastInput = in.copy();
			if (name != null) {
				name.setValue(in.isEmpty() ? "" : in.getHoverName().getString());
				name.setEditable(!in.isEmpty());
			}
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor st, int x, int y, int mouseX, int mouseY) {
		int cost = anvil.getCost();
		if (cost <= 0)return;
		Minecraft mc = Minecraft.getInstance();
		Component text;
		int color = 0xFF80FF20;
		if (cost >= 40 && !mc.player.getAbilities().instabuild) {
			text = Component.translatable("container.repair.expensive");
			color = 0xFFFF6060;
		} else if (!anvil.getSlot(2).hasItem()) {
			return;
		} else {
			text = Component.translatable("container.repair.cost", cost);
			if (!anvil.getSlot(2).mayPickup(mc.player))color = 0xFFFF6060;
		}
		st.text(font, text, x + 168 - font.width(text), y + 157, color);
	}

	@Override
	public boolean isTyping() {
		return name != null && name.isFocused();
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		return name != null && name.keyPressed(new KeyEvent(key, scan, mods, false));
	}
}
