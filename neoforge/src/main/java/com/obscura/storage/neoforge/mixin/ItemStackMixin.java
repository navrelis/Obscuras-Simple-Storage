package com.obscura.storage.neoforge.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import com.obscura.storage.item.VerifiesComponents;

/**
 * 1.21.11 dropped {@code Item#verifyComponentsAfterLoad}; the mod's items are called at the places
 * vanilla called it before (stack creation and component patches).
 */
@Mixin(ItemStack.class)
public class ItemStackMixin {

	@Inject(method = "<init>(Lnet/minecraft/world/level/ItemLike;ILnet/minecraft/core/component/PatchedDataComponentMap;)V", at = @At("RETURN"))
	private void storage$verifyNew(ItemLike item, int count, PatchedDataComponentMap components, CallbackInfo ci) {
		storage$verify();
	}

	@Inject(method = "applyComponents(Lnet/minecraft/core/component/DataComponentPatch;)V", at = @At("RETURN"))
	private void storage$verifyPatch(DataComponentPatch patch, CallbackInfo ci) {
		storage$verify();
	}

	@Inject(method = "applyComponents(Lnet/minecraft/core/component/DataComponentMap;)V", at = @At("RETURN"))
	private void storage$verifyMap(DataComponentMap map, CallbackInfo ci) {
		storage$verify();
	}

	@Inject(method = "applyComponentsAndValidate", at = @At("RETURN"))
	private void storage$verifyValidated(DataComponentPatch patch, CallbackInfo ci) {
		storage$verify();
	}

	private void storage$verify() {
		ItemStack stack = (ItemStack) (Object) this;
		if (stack.getItem() instanceof VerifiesComponents item)item.verifyComponentsAfterLoad(stack);
	}
}
