package com.obscura.storage.forge;

import java.util.List;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.StorageMod;
import com.obscura.storage.migration.LegacyIds;

/**
 * Keeps Inventory Configurator filters when a world moves between the Forge build and the Fabric or NeoForge build.
 * All three store the same {@link BlockFilter} NBT under the id `simple_storage_remastered:block_filter`: Forge in
 * the block entity's `ForgeCaps`, NeoForge in `neoforge:attachments`, Fabric in
 * `cardinal_components: { id: { data: ... } }`. Forge also writes the Fabric entry on every save, which the other
 * two read, and reads both foreign entries when it has no filter of its own. Ids of older builds are accepted.
 */
public final class FabricDataCompat {
	private static final String CCA_KEY = "cardinal_components";
	private static final String FILTER_ID = LegacyIds.blockFilterKey();
	private static final List<String> LEGACY_FILTER_IDS = LegacyIds.oldBlockFilterKeys();
	private static final String DATA = "data";

	private FabricDataCompat() {}

	/** The block filter compound in {@code map} under the current key, else under the newest old key; null when none. */
	private static CompoundTag findFilter(CompoundTag map) {
		if (map.contains(FILTER_ID, Tag.TAG_COMPOUND))return map.getCompound(FILTER_ID);
		for (String old : LEGACY_FILTER_IDS) {
			if (map.contains(old, Tag.TAG_COMPOUND))return map.getCompound(old);
		}
		return null;
	}

	/** The BlockFilter NBT of the Cardinal Components entry in a block entity tag, or null. */
	private static CompoundTag findCcaFilterData(CompoundTag beTag) {
		if (!beTag.contains(CCA_KEY, Tag.TAG_COMPOUND))return null;
		CompoundTag comp = findFilter(beTag.getCompound(CCA_KEY));
		if (comp == null || !comp.contains(DATA, Tag.TAG_COMPOUND))return null;
		return comp.getCompound(DATA);
	}

	/** Must run after {@code super.loadAdditional}, which reads Forge's own capabilities. */
	public static void readFabricBlockFilter(BlockEntity be, CompoundTag tag, HolderLookup.Provider provider) {
		CompoundTag data = findCcaFilterData(tag);
		if (data == null)return;
		if (ForgeBlockFilters.get(be, false) != null)return;// Forge's own copy wins
		try {
			BlockFilter filter = ForgeBlockFilters.get(be, true);
			if (filter != null)filter.deserializeNBT(provider, data);
		} catch (RuntimeException e) {
			ForgeBlockFilters.remove(be);
			StorageMod.LOGGER.warn("Could not read the Fabric block filter of {} at {}", be.getType(), be.getBlockPos(), e);
		}
	}

	public static void writeFabricBlockFilter(BlockEntity be, CompoundTag tag, HolderLookup.Provider provider) {
		BlockFilter filter = ForgeBlockFilters.get(be, false);
		if (filter == null)return;
		CompoundTag data = filter.serializeNBT(provider);
		CompoundTag comp = new CompoundTag();
		comp.put(DATA, data);
		CompoundTag cca = tag.contains(CCA_KEY, Tag.TAG_COMPOUND) ? tag.getCompound(CCA_KEY) : new CompoundTag();
		LEGACY_FILTER_IDS.forEach(cca::remove);
		cca.put(FILTER_ID, comp);
		tag.put(CCA_KEY, cca);
	}

	private static final String ATTACHMENTS = "neoforge:attachments";
	private static final String FORGE_CAPS = "ForgeCaps";
	private static final String BLOCK_ENTITIES = "block_entities";

	/**
	 * Every block entity of a chunk that is written: a Forge filter is also written as the Fabric build's component,
	 * which NeoForge and Fabric read. The empty entry of a block without a filter is removed.
	 */
	public static void onChunkSave(CompoundTag chunk) {
		if (!chunk.contains(BLOCK_ENTITIES, Tag.TAG_LIST))return;
		ListTag list = chunk.getList(BLOCK_ENTITIES, Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag be = list.getCompound(i);
			if (!be.contains(FORGE_CAPS, Tag.TAG_COMPOUND))continue;
			CompoundTag caps = be.getCompound(FORGE_CAPS);
			CompoundTag filter = caps.getCompound(FILTER_ID);
			if (filter.isEmpty()) {
				caps.remove(FILTER_ID);
				if (caps.isEmpty())be.remove(FORGE_CAPS);
				continue;
			}
			CompoundTag cca = be.contains(CCA_KEY, Tag.TAG_COMPOUND) ? be.getCompound(CCA_KEY) : new CompoundTag();
			if (cca.contains(FILTER_ID, Tag.TAG_COMPOUND))continue;
			CompoundTag comp = new CompoundTag();
			comp.put(DATA, filter.copy());
			LEGACY_FILTER_IDS.forEach(cca::remove);
			cca.put(FILTER_ID, comp);
			be.put(CCA_KEY, cca);
		}
	}

	/**
	 * Every block entity of a chunk that is read: a filter written by NeoForge (attachment) or else by Fabric
	 * (component) becomes Forge's, unless Forge has its own.
	 */
	public static void onChunkLoad(CompoundTag chunk) {
		if (!chunk.contains(BLOCK_ENTITIES, Tag.TAG_LIST))return;
		ListTag list = chunk.getList(BLOCK_ENTITIES, Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag be = list.getCompound(i);
			CompoundTag data = be.contains(ATTACHMENTS, Tag.TAG_COMPOUND) ? findFilter(be.getCompound(ATTACHMENTS)) : null;
			if (data == null)data = findCcaFilterData(be);
			if (data == null)continue;
			CompoundTag caps = be.contains(FORGE_CAPS, Tag.TAG_COMPOUND) ? be.getCompound(FORGE_CAPS) : new CompoundTag();
			if (!caps.getCompound(FILTER_ID).isEmpty())continue;
			caps.put(FILTER_ID, data.copy());
			be.put(FORGE_CAPS, caps);
		}
	}
}
