package com.obscura.storage.platform.services;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.platform.Services;

/** Client only: what rendering needs from the loader. */
public interface IClientHelper {
	IClientHelper INSTANCE = Services.load(IClientHelper.class);

	TextureAtlasSprite fluidSprite(FluidKey key);

	int fluidColor(FluidKey key);
}
