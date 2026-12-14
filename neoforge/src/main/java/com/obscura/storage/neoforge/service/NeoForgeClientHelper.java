package com.obscura.storage.neoforge.service;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;

import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.neoforge.fluid.NeoForgeFluidNetwork;
import com.obscura.storage.platform.services.IClientHelper;

public class NeoForgeClientHelper implements IClientHelper {
	@Override
	public TextureAtlasSprite fluidSprite(FluidKey key) {
		FluidStack s = NeoForgeFluidNetwork.stack(key, 1000);
		return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(IClientFluidTypeExtensions.of(key.fluid()).getStillTexture(s));
	}

	@Override
	public int fluidColor(FluidKey key) {
		return IClientFluidTypeExtensions.of(key.fluid()).getTintColor(NeoForgeFluidNetwork.stack(key, 1000));
	}
}
