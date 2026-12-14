package com.obscura.storage.neoforge.mixin;

import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.obscura.storage.migration.LegacyBlockFilters;
import com.obscura.storage.neoforge.ChunkDataExtras;
import com.obscura.storage.neoforge.FabricDataCompat;

/**
 * The chunk NBT hooks of {@link FabricDataCompat} and {@link LegacyBlockFilters}: since 1.21.2 ChunkDataEvent
 * hands out the parsed data instead of the NBT. The Fabric build has the same mixin.
 */
@Mixin(SerializableChunkData.class)
public abstract class SerializableChunkDataMixin implements ChunkDataExtras {
	/** After {@code parse}: the NBT that was read. After {@code copyOf}: what {@code write} has to add. */
	@Unique
	private CompoundTag simple_storage_remastered$extras;

	@Override
	public CompoundTag simple_storage_remastered$extras() {
		return simple_storage_remastered$extras;
	}

	@Override
	public void simple_storage_remastered$setExtras(CompoundTag tag) {
		simple_storage_remastered$extras = tag;
	}

	@Inject(method = "parse", at = @At("HEAD"))
	private static void simple_storage_remastered$readFabricFilters(LevelHeightAccessor height, PalettedContainerFactory containerFactory, CompoundTag tag, CallbackInfoReturnable<SerializableChunkData> cir) {
		FabricDataCompat.onChunkLoad(tag);
	}

	@Inject(method = "parse", at = @At("RETURN"))
	private static void simple_storage_remastered$keepTag(LevelHeightAccessor height, PalettedContainerFactory containerFactory, CompoundTag tag, CallbackInfoReturnable<SerializableChunkData> cir) {
		if (cir.getReturnValue() != null)((ChunkDataExtras) (Object) cir.getReturnValue()).simple_storage_remastered$setExtras(tag);
	}

	@Inject(method = "read", at = @At("RETURN"))
	private void simple_storage_remastered$readUsedFilters(ServerLevel level, PoiManager poi, RegionStorageInfo info, ChunkPos pos, CallbackInfoReturnable<ProtoChunk> cir) {
		if (simple_storage_remastered$extras != null)LegacyBlockFilters.onChunkRead(level.dimension(), cir.getReturnValue(), simple_storage_remastered$extras);
	}

	/** On the server thread, with the block entities: {@code write} runs later, on another one. */
	@Inject(method = "copyOf", at = @At("RETURN"))
	private static void simple_storage_remastered$copyUsedFilters(ServerLevel level, ChunkAccess chunk, CallbackInfoReturnable<SerializableChunkData> cir) {
		CompoundTag tag = new CompoundTag();
		LegacyBlockFilters.onChunkWrite(chunk, tag);
		((ChunkDataExtras) (Object) cir.getReturnValue()).simple_storage_remastered$setExtras(tag);
	}

	@Inject(method = "write", at = @At("RETURN"))
	private void simple_storage_remastered$writeFilters(CallbackInfoReturnable<CompoundTag> cir) {
		FabricDataCompat.onChunkSave(cir.getReturnValue());
		if (simple_storage_remastered$extras != null)cir.getReturnValue().merge(simple_storage_remastered$extras);
	}
}
