package com.obscura.storage.forge.service;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;

import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.forge.fluid.ForgeFluidNetwork;
import com.obscura.storage.platform.services.IClientHelper;

public class ForgeClientHelper implements IClientHelper {
	@Override
	public TextureAtlasSprite fluidSprite(FluidKey key) {
		FluidStack s = ForgeFluidNetwork.stack(key, 1000);
		return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(IClientFluidTypeExtensions.of(key.fluid()).getStillTexture(s));
	}

	@Override
	public int fluidColor(FluidKey key) {
		return IClientFluidTypeExtensions.of(key.fluid()).getTintColor(ForgeFluidNetwork.stack(key, 1000));
	}
}
