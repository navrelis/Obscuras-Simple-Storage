package com.obscura.storage.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;

import com.obscura.storage.migration.LegacyBlockFilters;

/**
 * Keeps in the chunk NBT which Inventory Configurator filters of a world upgraded from Minecraft 1.20.1 the
 * chunk already got, see {@link LegacyBlockFilters}. The NeoForge build does the same in ChunkDataEvent.Load
 * and ChunkDataEvent.Save.
 */
@Mixin(ChunkSerializer.class)
public abstract class ChunkSerializerMixin {
	@Inject(method = "read", at = @At("RETURN"))
	private static void simple_storage_remastered$readUsedFilters(ServerLevel level, PoiManager poi, RegionStorageInfo info, ChunkPos pos, CompoundTag tag, CallbackInfoReturnable<ProtoChunk> cir) {
		LegacyBlockFilters.onChunkRead(level.dimension(), cir.getReturnValue(), tag);
	}

	@Inject(method = "write", at = @At("RETURN"))
	private static void simple_storage_remastered$writeUsedFilters(ServerLevel level, ChunkAccess chunk, CallbackInfoReturnable<CompoundTag> cir) {
		LegacyBlockFilters.onChunkWrite(chunk, cir.getReturnValue());
	}
}
