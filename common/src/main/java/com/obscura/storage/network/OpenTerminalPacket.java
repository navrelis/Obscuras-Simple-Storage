package com.obscura.storage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** The Open Terminal key. */
public record OpenTerminalPacket() implements ModPacket {

	public OpenTerminalPacket(FriendlyByteBuf buf) {
		this();
	}

	@Override
	public void write(FriendlyByteBuf buf) {
	}

	@Override
	public ResourceLocation channel(boolean toClient) {
		return NetworkHandler.OPEN_TERMINAL_C2S;
	}
}
