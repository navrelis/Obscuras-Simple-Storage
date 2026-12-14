package com.obscura.storage.forge.mixin;

import net.minecraftforge.client.model.data.ModelData;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.obscura.storage.block.entity.PaintedBlockEntity;
import com.obscura.storage.forge.client.BakedPaintedModel;

/**
 * Forge's block state models get only the model data of the block entity, and the block entity is common code:
 * this adds Forge's getModelData() to it, with the painted state for BakedPaintedModel. Forge keeps that data until a
 * refresh is asked for, so every change of the state asks for one.
 */
@Mixin(PaintedBlockEntity.class)
public abstract class PaintedBlockEntityMixin {
	public ModelData getModelData() {
		return ModelData.builder().with(BakedPaintedModel.PAINTED_STATE, ((PaintedBlockEntity) (Object) this).getPaintedBlockState()).build();
	}

	@Inject(method = "markDirtyClient", at = @At("TAIL"))
	private void simple_storage_remastered$refreshModelData(CallbackInfo ci) {
		((PaintedBlockEntity) (Object) this).requestModelDataUpdate();
	}
}
