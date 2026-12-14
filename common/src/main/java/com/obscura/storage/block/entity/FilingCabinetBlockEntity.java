package com.obscura.storage.block.entity;

import net.minecraft.core.HolderGetter;
import net.minecraft.world.item.ItemStack;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.FilingCabinetBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.Content;
import com.obscura.storage.menu.FilingCabinetMenu;
import com.obscura.storage.platform.Platform;
import com.obscura.storage.util.ComparatorOutput;
import com.obscura.storage.util.ValueTags;
import com.obscura.storage.util.FilingCabinetContainer;

public class FilingCabinetBlockEntity extends BlockEntity implements MenuProvider, Nameable, ComparatorOutput.Source {
	private FilingCabinetContainer inv = new FilingCabinetContainer(512, this::setChanged, this::canInteractWith);
	private Component name;
	/** Cached comparator signal, -1 after a change until it is read again. */
	private int comparator = -1;

	public FilingCabinetBlockEntity(BlockPos p_155229_, BlockState p_155230_) {
		super(Content.filingCabinetBE.get(), p_155229_, p_155230_);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		inv.save(output.list("inventory", ItemStack.CODEC));
		if (this.name != null) {
			HolderGetter.Provider provider = level != null ? level.registryAccess() : RegistryAccess.EMPTY;
			output.putString("CustomName", ComponentSerialization.CODEC.encodeStart(provider.createSerializationContext(JsonOps.INSTANCE), this.name).getOrThrow().toString());
		}
		// Not a PlatformBlockEntity: let the platform keep loader specific data (block filter) portable
		Platform.writeCrossLoaderData(this, output);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		CompoundTag tag = ValueTags.read(input);
		HolderGetter.Provider provider = input.lookup();
		super.loadAdditional(input);
		if (tag.getCompound("inventory").isPresent()) {
			// Saved by the 1.20.1 builds: a compound with 1.20.1 item stacks, see fromLegacyTag
			inv.fromLegacyTag(tag.getCompoundOrEmpty("inventory"), provider);
		} else {
			inv.load(input.listOrEmpty("inventory", ItemStack.CODEC));
		}
		if (tag.getString("CustomName").isPresent()) {
			// Still the JSON string of 1.21.4 (vanilla block entities store the component as NBT since 1.21.5)
			try {
				this.name = ComponentSerialization.CODEC.parse(provider.createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(tag.getStringOr("CustomName", ""))).getOrThrow();
			} catch (Exception e) {
				StorageMod.LOGGER.warn("Failed to parse custom name", e);
				this.name = null;
			}
		}
		Platform.readCrossLoaderData(this, input);
	}

	@Override
	public AbstractContainerMenu createMenu(int p_39954_, Inventory p_39955_, Player p_39956_) {
		return new FilingCabinetMenu(p_39954_, p_39955_, inv);
	}

	public Component getDefaultName() {
		return Component.translatable("menu.simple_storage_remastered.filing_cabinet");
	}

	public Container getInv() {
		return inv;
	}

	/**
	 * The vanilla container formula over the 512 slots (one item each). Computed when a comparator
	 * reads it after a change, not on every change: vanilla's {@code setChanged} already updates the
	 * neighbours, this only makes sure they read the new value once.
	 */
	@Override
	public int getComparatorSignal() {
		if (comparator < 0)comparator = AbstractContainerMenu.getRedstoneSignalFromContainer(inv);
		return comparator;
	}

	@Override
	public void setChanged() {
		comparator = -1;
		super.setChanged();
	}

	private boolean canInteractWith(Player player) {
		if(level.getBlockEntity(worldPosition) != this)return false;
		return player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D, this.worldPosition.getZ() + 0.5D) < 64;
	}

	@Override
	public Component getName() {
		return this.name != null ? this.name : this.getDefaultName();
	}

	@Override
	public Component getDisplayName() {
		return this.getName();
	}

	@Override
	public Component getCustomName() {
		return this.name;
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		FilingCabinetBlock.dropContentsBatched(level, pos, getInv());
		level.updateNeighbourForOutputSignal(pos, state.getBlock());
	}
}
