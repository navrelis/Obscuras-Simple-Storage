package com.obscura.storage.menu.workshop;

import java.util.function.Consumer;

import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

import com.obscura.storage.util.DataSlots;

/** Stonecutter mode: vanilla's {@link StonecutterMenu}. Button id = recipe index. */
public class StonecutterArea extends WorkArea {
	private final StonecutterMenu menu;

	public StonecutterArea(StonecutterMenu menu) {
		super(WorkshopMode.STONECUTTER, menu, 1, 20, 130, 143, 130);
		this.menu = menu;
	}

	public StonecutterMenu getMenu() {
		return menu;
	}

	@Override
	public void addDataSlots(Consumer<DataSlot> add) {
		add.accept(DataSlots.create(v -> menu.setData(0, v), menu::getSelectedRecipeIndex));
	}

	/** Like vanilla's shift-click: only items that can be cut. */
	@Override
	public boolean canFill(ItemStack stack, Level level) {
		return level.getRecipeManager().getRecipeFor(RecipeType.STONECUTTING, new SingleRecipeInput(stack), level).isPresent();
	}
}
