package com.obscura.storage.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.obscura.storage.fabric.BlockFilterComponent;

/**
 * Inventory Configurator filters saved under an old mod id sit under the Cardinal Components key
 * {@code obscuras_storage:block_filter} or {@code toms_storage:block_filter}; CCA only reads the component under its current key
 * ({@code simple_storage_remastered:block_filter}). CCA reads block components at the RETURN of
 * {@code loadWithComponents} (its MixinBlockEntity), from the same tag, so renaming the entry at HEAD
 * makes CCA read the old filter. This covers every block entity (the filter can sit on chests, barrels
 * and other mods' blocks) and exactly the load path CCA itself reads from (chunk loading and
 * BlockEntity.loadStatic both end in loadWithComponents). Tags without the old key are only looked at,
 * never changed.
 */
@Mixin(BlockEntity.class)
public abstract class BlockEntityMixin {
	@Inject(method = "loadWithComponents", at = @At("HEAD"))
	private void simple_storage_remastered$legacyBlockFilter(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
		BlockFilterComponent.migrateLegacyKey(tag);
	}
}
