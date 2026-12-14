package com.obscura.storage.fabric.service;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;

import com.obscura.storage.fabric.fluid.FabricFluidNetwork;
import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.platform.services.IClientHelper;

public class FabricClientHelper implements IClientHelper {
	@Override
	public TextureAtlasSprite fluidSprite(FluidKey key) {
		return Minecraft.getInstance().getModelManager().getFluidStateModelSet()
				.get(FabricFluidNetwork.variant(key).getFluid().defaultFluidState()).stillMaterial().sprite();
	}

	@Override
	public int fluidColor(FluidKey key) {
		return FluidVariantRendering.getColor(FabricFluidNetwork.variant(key));
	}
}
