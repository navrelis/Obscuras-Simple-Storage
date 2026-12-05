package com.obscura.storage.fluid;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;

/** Client: how a fluid looks in the terminal's Fluids tab. */
public class FluidRender {
	public static TextureAtlasSprite sprite(FluidKey key) {
		return FluidVariantRendering.getSprite(FluidNetwork.variant(key));
	}

	public static int color(FluidKey key) {
		return FluidVariantRendering.getColor(FluidNetwork.variant(key));
	}
}
