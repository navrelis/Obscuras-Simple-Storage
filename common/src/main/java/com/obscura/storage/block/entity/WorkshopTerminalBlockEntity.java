package com.obscura.storage.block.entity;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.Containers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.Content;
import com.obscura.storage.menu.WorkshopTerminalMenu;
import com.obscura.storage.menu.workshop.WorkshopMode;

public class WorkshopTerminalBlockEntity extends CraftingTerminalBlockEntity {
	/** One block per mode, see {@link WorkshopMode#upgradeSlot()}. */
	private final SimpleContainer upgrades = listened(WorkshopMode.UPGRADES);
	/** The enchanting mode's bookshelf slot. */
	private final SimpleContainer bookshelves = listened(1);

	private SimpleContainer listened(int size) {
		return new SimpleContainer(size) {
			@Override
			public void setChanged() {
				WorkshopTerminalBlockEntity.this.setChanged();
			}
		};
	}

	public WorkshopTerminalBlockEntity(BlockPos pos, BlockState state) {
		super(Content.workshopTerminalBE.get(), pos, state);
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory plInv, Player arg2) {
		return new WorkshopTerminalMenu(id, plInv, this);
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("menu.simple_storage_remastered.workshop_terminal");
	}

	public SimpleContainer getUpgrades() {
		return upgrades;
	}

	public SimpleContainer getBookshelves() {
		return bookshelves;
	}

	public boolean isInstalled(WorkshopMode mode) {
		return mode == WorkshopMode.CRAFTING || mode.isUpgrade(upgrades.getItem(mode.upgradeSlot()));
	}

	@Override
	public void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output.child("Upgrades"), upgrades.getItems());
		ContainerHelper.saveAllItems(output.child("Bookshelves"), bookshelves.getItems());
	}

	@Override
	public void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		upgrades.getItems().clear();
		ContainerHelper.loadAllItems(input.childOrEmpty("Upgrades"), upgrades.getItems());
		bookshelves.getItems().clear();
		ContainerHelper.loadAllItems(input.childOrEmpty("Bookshelves"), bookshelves.getItems());
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		Containers.dropContents(level, pos, getUpgrades());
		Containers.dropContents(level, pos, getBookshelves());
		super.preRemoveSideEffects(pos, state);
	}
}
