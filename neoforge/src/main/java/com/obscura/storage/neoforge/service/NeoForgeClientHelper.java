package com.obscura.storage.neoforge.service;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.minecraft.client.renderer.block.FluidModel;

import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.neoforge.fluid.NeoForgeFluidNetwork;
import com.obscura.storage.platform.services.IClientHelper;

public class NeoForgeClientHelper implements IClientHelper {
	@Override
	public TextureAtlasSprite fluidSprite(FluidKey key) {
		return model(key).stillMaterial().sprite();
	}

	@Override
	public int fluidColor(FluidKey key) {
		FluidTintSource tint = model(key).fluidTintSource();
		return tint == null ? -1 : tint.colorAsStack(NeoForgeFluidNetwork.stack(key, 1000));
	}

	private static FluidModel model(FluidKey key) {
		return Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(key.fluid().defaultFluidState());
	}
}
