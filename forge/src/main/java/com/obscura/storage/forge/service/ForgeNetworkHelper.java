package com.obscura.storage.forge.service;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import com.obscura.storage.forge.ForgeNetwork;
import com.obscura.storage.network.ModPacket;
import com.obscura.storage.platform.services.INetworkHelper;

public class ForgeNetworkHelper implements INetworkHelper {

	@Override
	public void sendToServer(ModPacket packet) {
		ForgeNetwork.INSTANCE.sendToServer(packet);
	}

	@Override
	public void sendToPlayer(ServerPlayer player, ModPacket packet) {
		ForgeNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), packet);
	}
}
