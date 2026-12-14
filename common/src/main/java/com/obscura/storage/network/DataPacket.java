package com.obscura.storage.network;

import net.minecraft.nbt.CompoundTag;

import com.obscura.storage.platform.Platform;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** The terminal data channel, both ways. */
public record DataPacket(CompoundTag tag) implements ModPacket {

	public DataPacket(FriendlyByteBuf buf) {
		this(Platform.readNbtTag(buf));
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		buf.writeNbt(tag);
	}

	@Override
	public ResourceLocation channel(boolean toClient) {
		return toClient ? NetworkHandler.DATA_S2C : NetworkHandler.DATA_C2S;
	}
}
