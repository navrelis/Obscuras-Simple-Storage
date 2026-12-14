package com.obscura.storage.network;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** The Highlight Connected Inventories key: the block pointed at, null for the wireless terminal in hand. */
public record HighlightNetworkPacket(@Nullable BlockPos pos) implements ModPacket {

	public HighlightNetworkPacket(FriendlyByteBuf buf) {
		this(buf.readBoolean() ? buf.readBlockPos() : null);
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		buf.writeBoolean(pos != null);
		if (pos != null)buf.writeBlockPos(pos);
	}

	@Override
	public ResourceLocation channel(boolean toClient) {
		return NetworkHandler.HIGHLIGHT_NETWORK_C2S;
	}
}
