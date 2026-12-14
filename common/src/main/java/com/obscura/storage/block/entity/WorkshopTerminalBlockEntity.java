package com.obscura.storage.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.Content;
import com.obscura.storage.menu.WorkshopTerminalMenu;
import com.obscura.storage.menu.workshop.WorkshopMode;

public class WorkshopTerminalBlockEntity extends CraftingTerminalBlockEntity {
	/** One block per mode, see {@link WorkshopMode#upgradeSlot()}. */
	private final SimpleContainer upgrades = new SimpleContainer(WorkshopMode.UPGRADES);
	/** The enchanting mode's bookshelf slot. */
	private final SimpleContainer bookshelves = new SimpleContainer(1);

	public WorkshopTerminalBlockEntity(BlockPos pos, BlockState state) {
		super(Content.workshopTerminalTile.get(), pos, state);
		upgrades.addListener(c -> setChanged());
		bookshelves.addListener(c -> setChanged());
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
	public void saveAdditional(CompoundTag compound) {
		super.saveAdditional(compound);
		compound.put("Upgrades", save(upgrades));
		compound.put("Bookshelves", save(bookshelves));
	}

	@Override
	public void load(CompoundTag compound) {
		super.load(compound);
		load(upgrades, compound.getCompound("Upgrades"));
		load(bookshelves, compound.getCompound("Bookshelves"));
	}

	/** Like 1.21.1's ContainerHelper on the container's item list (1.20.1's SimpleContainer does not expose it). */
	private static CompoundTag save(SimpleContainer c) {
		NonNullList<ItemStack> items = NonNullList.withSize(c.getContainerSize(), ItemStack.EMPTY);
		for (int i = 0; i < items.size(); i++)items.set(i, c.getItem(i));
		return ContainerHelper.saveAllItems(new CompoundTag(), items);
	}

	private static void load(SimpleContainer c, CompoundTag tag) {
		NonNullList<ItemStack> items = NonNullList.withSize(c.getContainerSize(), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, items);
		for (int i = 0; i < items.size(); i++)c.setItem(i, items.get(i));
	}
}
