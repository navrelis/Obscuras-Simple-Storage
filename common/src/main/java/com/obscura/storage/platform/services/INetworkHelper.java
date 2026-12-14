package com.obscura.storage.platform.services;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import com.obscura.storage.platform.Services;

/** The loader's sending side; the payload records are in {@code network}. */
public interface INetworkHelper {
	INetworkHelper INSTANCE = Services.load(INetworkHelper.class);

	void sendToServer(CustomPacketPayload payload);

	void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);
}
