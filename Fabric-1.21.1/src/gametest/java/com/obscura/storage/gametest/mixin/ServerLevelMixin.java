package com.obscura.storage.gametest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import com.obscura.storage.gametest.SpawnHook;

/** Lets a test refuse an entity or fail before it is added, like another mod's mixin could. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
	@Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
	private void simple_storage_remastered_gametest$beforeAdd(Entity entity, CallbackInfoReturnable<Boolean> ci) {
		if (SpawnHook.beforeAdd != null && SpawnHook.beforeAdd.test(entity))ci.setReturnValue(false);
	}
}
