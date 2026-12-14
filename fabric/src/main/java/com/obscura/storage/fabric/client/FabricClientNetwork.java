package com.obscura.storage.fabric.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import com.obscura.storage.network.DataPacket;
import com.obscura.storage.network.LocateResultPacket;
import com.obscura.storage.network.NetworkHandler;

/** The client receivers, apart from FabricNetwork so that a dedicated server never loads them. */
public class FabricClientNetwork {

	public static void registerClient() {
		ClientPlayNetworking.registerGlobalReceiver(NetworkHandler.DATA_S2C, (mc, h, buf, rp) -> {
			DataPacket packet = new DataPacket(buf);
			mc.submit(() -> NetworkHandler.handleDataClient(packet));
		});
		ClientPlayNetworking.registerGlobalReceiver(NetworkHandler.LOCATE_S2C, (mc, h, buf, rp) -> {
			LocateResultPacket packet = new LocateResultPacket(buf);
			mc.submit(() -> NetworkHandler.handleLocateResult(packet));
		});
	}
}
