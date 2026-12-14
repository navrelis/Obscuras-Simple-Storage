package com.obscura.storage.neoforge.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.item.KnowsItemEntity;

@Mixin(ItemEntity.class)
public class ItemEntityMixin {

	@Inject(method = "setItem", at = @At("RETURN"))
	private void storage$remember(ItemStack stack, CallbackInfo ci) {
		if (!stack.isEmpty())((KnowsItemEntity) (Object) stack).storage$setItemEntity((ItemEntity) (Object) this);
	}
}
