package com.obscura.storage.forge;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;

import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.migration.LegacyIds;

/**
 * The Inventory Configurator filter of any block entity (NeoForge: a data attachment, Forge has none). Saved in the
 * block entity's `ForgeCaps` under the same id; without a filter nothing is saved, see BlockEntityMixin. An empty entry
 * of older saves is dropped from chunk files, see {@link FabricDataCompat#onChunkSave}.
 */
public final class ForgeBlockFilters implements ICapabilitySerializable<CompoundTag> {
	private static final Capability<ForgeBlockFilters> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

	private final BlockEntity be;
	private BlockFilter filter;
	private LazyOptional<ForgeBlockFilters> lazy;

	private ForgeBlockFilters(BlockEntity be) {
		this.be = be;
	}

	public static void register(IEventBus forge) {
		forge.addGenericListener(BlockEntity.class, ForgeBlockFilters::attach);
	}

	private static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
		ForgeBlockFilters provider = new ForgeBlockFilters(event.getObject());
		event.addCapability(ResourceLocation.parse(LegacyIds.blockFilterKey()), provider);
		event.addListener(provider::invalidate);
	}

	private static ForgeBlockFilters of(BlockEntity be) {
		return be == null ? null : be.getCapability(CAPABILITY, null).orElse(null);
	}

	/** The block's filter; null when it has none and `make` is false. */
	public static BlockFilter get(BlockEntity be, boolean make) {
		ForgeBlockFilters f = of(be);
		if (f == null)return null;
		if (f.filter == null && make)f.filter = new BlockFilter(f.be);
		return f.filter;
	}

	public static void remove(BlockEntity be) {
		ForgeBlockFilters f = of(be);
		if (f != null)f.filter = null;
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
		if (capability != CAPABILITY)return LazyOptional.empty();
		if (lazy == null)lazy = LazyOptional.of(() -> this);
		return lazy.cast();
	}

	private void invalidate() {
		if (lazy != null)lazy.invalidate();
		lazy = null;
	}

	@Override
	public CompoundTag serializeNBT(HolderLookup.Provider provider) {
		return filter == null ? new CompoundTag() : filter.serializeNBT(provider);
	}

	@Override
	public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
		if (nbt.isEmpty())return;
		if (filter == null)filter = new BlockFilter(be);
		filter.deserializeNBT(provider, nbt);
	}
}
