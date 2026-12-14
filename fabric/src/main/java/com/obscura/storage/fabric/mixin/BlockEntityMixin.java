package com.obscura.storage.fabric.mixin;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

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
// Priority above the default: the RETURN injections below run after the ones of CCA
@Mixin(value = BlockEntity.class, priority = 1500)
public abstract class BlockEntityMixin {
	@Inject(method = "loadWithComponents", at = @At("HEAD"))
	private void simple_storage_remastered$legacyBlockFilter(ValueInput input, CallbackInfo ci) {
		if (input instanceof TagValueInputAccessor tag)BlockFilterComponent.migrateLegacyKey(tag.simple_storage_remastered$input());
	}

	/**
	 * CCA 7 writes an entry for every component, also an empty one. A block without a filter saves no
	 * component data, as before 1.21.8.
	 */
	@Inject(method = {"saveWithoutMetadata(Lnet/minecraft/world/level/storage/ValueOutput;)V",
			"saveCustomOnly(Lnet/minecraft/world/level/storage/ValueOutput;)V"}, at = @At("RETURN"))
	private void simple_storage_remastered$noEmptyBlockFilter(ValueOutput output, CallbackInfo ci) {
		if (output instanceof TagValueOutputAccessor tag)BlockFilterComponent.removeEmpty(tag.simple_storage_remastered$output());
	}
}
