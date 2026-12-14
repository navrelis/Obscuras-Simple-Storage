package com.obscura.storage.fluid;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import com.obscura.storage.platform.services.IClientHelper;

/** Client: how a fluid looks in the terminal's Fluids tab. */
public class FluidRender {
	public static TextureAtlasSprite sprite(FluidKey key) {
		return IClientHelper.INSTANCE.fluidSprite(key);
	}

	public static int color(FluidKey key) {
		return IClientHelper.INSTANCE.fluidColor(key);
	}
}
