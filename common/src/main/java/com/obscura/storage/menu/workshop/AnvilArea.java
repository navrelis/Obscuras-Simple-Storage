package com.obscura.storage.menu.workshop;

import java.util.function.Consumer;

import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;

import com.obscura.storage.util.DataSlots;

/** Anvil mode: vanilla's {@link AnvilMenu}. The name comes from the client as a menu message. */
public class AnvilArea extends WorkArea {
	private final AnvilMenu menu;

	public AnvilArea(AnvilMenu menu) {
		super(WorkshopMode.ANVIL, menu, 2, 27, 135, 76, 135, 134, 135);
		this.menu = menu;
	}

	public AnvilMenu getMenu() {
		return menu;
	}

	@Override
	public void addDataSlots(Consumer<DataSlot> add) {
		add.accept(DataSlots.create(v -> menu.setData(0, v), menu::getCost));
	}
}
