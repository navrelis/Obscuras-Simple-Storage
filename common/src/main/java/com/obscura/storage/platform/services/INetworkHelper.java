package com.obscura.storage.platform.services;

import net.minecraft.server.level.ServerPlayer;

import com.obscura.storage.network.ModPacket;
import com.obscura.storage.platform.Services;

/** The loader's sending side; the packets are in {@code network}. */
public interface INetworkHelper {
	INetworkHelper INSTANCE = Services.load(INetworkHelper.class);

	void sendToServer(ModPacket packet);

	void sendToPlayer(ServerPlayer player, ModPacket packet);
}
