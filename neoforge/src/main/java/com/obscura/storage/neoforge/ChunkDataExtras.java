package com.obscura.storage.neoforge;

import net.minecraft.nbt.CompoundTag;

/** The NBT a {@code SerializableChunkData} carries for the mod, see {@code mixin/SerializableChunkDataMixin}. */
public interface ChunkDataExtras {
	CompoundTag simple_storage_remastered$extras();

	void simple_storage_remastered$setExtras(CompoundTag tag);
}
