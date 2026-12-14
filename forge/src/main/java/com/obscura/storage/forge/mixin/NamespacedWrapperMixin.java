package com.obscura.storage.forge.mixin;

import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.obscura.storage.forge.LegacyRegistryAliases;

/**
 * Forge's registries resolve aliases for values but not for holders, and item stacks, data components and recipes are
 * read through holders: ids of an older version of this mod would be unknown there. Only those ids are looked at.
 */
@Mixin(targets = "net.minecraftforge.registries.NamespacedWrapper")
public abstract class NamespacedWrapperMixin<T> {

	@SuppressWarnings("unchecked")
	@Inject(method = "getHolder(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;", at = @At("RETURN"), cancellable = true)
	private void simple_storage_remastered$oldId(ResourceLocation id, CallbackInfoReturnable<Optional<Holder.Reference<T>>> cir) {
		if (id == null || cir.getReturnValue().isPresent())return;
		Registry<T> registry = (Registry<T>) (Object) this;
		ResourceLocation current = LegacyRegistryAliases.currentId(registry.key(), id);
		if (current != null && !current.equals(id))cir.setReturnValue(registry.getHolder(current));
	}

	@SuppressWarnings("unchecked")
	@Inject(method = "getHolder(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;", at = @At("RETURN"), cancellable = true)
	private void simple_storage_remastered$oldKey(ResourceKey<T> key, CallbackInfoReturnable<Optional<Holder.Reference<T>>> cir) {
		if (key == null || cir.getReturnValue().isPresent())return;
		Registry<T> registry = (Registry<T>) (Object) this;
		ResourceLocation current = LegacyRegistryAliases.currentId(registry.key(), key.location());
		if (current != null && !current.equals(key.location()))cir.setReturnValue(registry.getHolder(current));
	}
}
