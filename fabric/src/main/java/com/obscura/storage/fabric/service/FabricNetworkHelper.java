package com.obscura.storage.fabric.service;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import com.obscura.storage.network.ModPacket;
import com.obscura.storage.platform.services.INetworkHelper;

public class FabricNetworkHelper implements INetworkHelper {

	@Override
	public void sendToServer(ModPacket packet) {
		ClientPlayNetworking.send(packet.channel(false), write(packet));
	}

	@Override
	public void sendToPlayer(ServerPlayer player, ModPacket packet) {
		ServerPlayNetworking.send(player, packet.channel(true), write(packet));
	}

	private static FriendlyByteBuf write(ModPacket packet) {
		FriendlyByteBuf buf = PacketByteBufs.create();
		packet.write(buf);
		return buf;
	}
}
