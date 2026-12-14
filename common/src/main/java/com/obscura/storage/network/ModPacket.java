package com.obscura.storage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** One of the mod's packets; its class also has a constructor reading what {@link #write} wrote. */
public interface ModPacket {
	void write(FriendlyByteBuf buf);

	/** The Fabric channel; Forge sends every packet through one channel and tells them apart by their id. */
	ResourceLocation channel(boolean toClient);
}
