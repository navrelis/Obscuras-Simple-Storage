package com.obscura.storage.forge.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.obscura.storage.migration.LegacyIds;

/**
 * Every block entity carries the block filter capability, so Forge would save an empty entry into each one
 * (structures, copied block data): without a filter, nothing of it is saved.
 */
@Mixin(BlockEntity.class)
public class BlockEntityMixin {
	@Inject(method = "saveAdditional", at = @At("TAIL"))
	private void simpleStorage$dropEmptyBlockFilter(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) {
		if (!tag.contains("ForgeCaps", Tag.TAG_COMPOUND))return;
		CompoundTag caps = tag.getCompound("ForgeCaps");
		if (!caps.getCompound(LegacyIds.blockFilterKey()).isEmpty())return;
		caps.remove(LegacyIds.blockFilterKey());
		if (caps.isEmpty())tag.remove("ForgeCaps");
	}
}
