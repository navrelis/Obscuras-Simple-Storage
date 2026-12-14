package com.obscura.storage.forge.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueOutput;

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
	private void simpleStorage$dropEmptyBlockFilter(ValueOutput output, CallbackInfo ci) {
		if (!(output instanceof TagValueOutput))return;
		CompoundTag tag = ((TagValueOutputAccessor) output).simple_storage_remastered$output();
		if (tag.getCompound("ForgeCaps").isEmpty())return;
		CompoundTag caps = tag.getCompoundOrEmpty("ForgeCaps");
		if (!caps.getCompoundOrEmpty(LegacyIds.blockFilterKey()).isEmpty())return;
		caps.remove(LegacyIds.blockFilterKey());
		if (caps.isEmpty())tag.remove("ForgeCaps");
	}
}
