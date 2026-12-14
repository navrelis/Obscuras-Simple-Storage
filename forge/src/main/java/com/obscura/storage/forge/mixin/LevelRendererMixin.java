package com.obscura.storage.forge.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.obscura.storage.forge.client.ForgeModClient;

/** Forge 66 has no event while the level's submits are collected: the outlines are submitted at the end. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	@Inject(method = "submitFeatures", at = @At("TAIL"))
	private void simpleStorage$submitOutlines(LevelRenderState levelRenderState, SubmitNodeCollector collector,
			boolean renderOutline, CallbackInfo ci) {
		ForgeModClient.submitOutlines(collector);
	}
}
