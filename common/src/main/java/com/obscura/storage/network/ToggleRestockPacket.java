package com.obscura.storage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Builder's Reach: the Restock toggle key. */
public record ToggleRestockPacket() implements ModPacket {

	public ToggleRestockPacket(FriendlyByteBuf buf) {
		this();
	}

	@Override
	public void write(FriendlyByteBuf buf) {
	}

	@Override
	public ResourceLocation channel(boolean toClient) {
		return NetworkHandler.TOGGLE_RESTOCK_C2S;
	}
}
