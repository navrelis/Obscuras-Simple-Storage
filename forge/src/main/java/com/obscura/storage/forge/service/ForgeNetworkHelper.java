package com.obscura.storage.forge.service;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import com.obscura.storage.forge.ForgeNetwork;
import com.obscura.storage.platform.services.INetworkHelper;

public class ForgeNetworkHelper implements INetworkHelper {

	@Override
	public void sendToServer(CustomPacketPayload payload) {
		ForgeNetwork.channel().send(payload, PacketDistributor.SERVER.noArg());
	}

	@Override
	public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
		ForgeNetwork.channel().send(payload, PacketDistributor.PLAYER.with(player));
	}
}
