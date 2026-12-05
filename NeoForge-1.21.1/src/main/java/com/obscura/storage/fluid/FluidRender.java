package com.obscura.storage.fluid;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;

import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/** Client: how a fluid looks in the terminal's Fluids tab. */
public class FluidRender {
	public static TextureAtlasSprite sprite(FluidKey key) {
		FluidStack s = FluidNetwork.stack(key, 1000);
		return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(IClientFluidTypeExtensions.of(key.fluid()).getStillTexture(s));
	}

	public static int color(FluidKey key) {
		return IClientFluidTypeExtensions.of(key.fluid()).getTintColor(FluidNetwork.stack(key, 1000));
	}
}
