package com.obscura.storage.fabric.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import com.obscura.storage.network.DataPacket;
import com.obscura.storage.network.LocateResultPacket;
import com.obscura.storage.network.NetworkHandler;

/** The client receivers of FabricNetwork, apart from it: a dedicated server cannot load a class that hands on a LocalPlayer. */
public class FabricClientNetwork {

	public static void registerClient() {
		ClientPlayNetworking.registerGlobalReceiver(DataPacket.ID, (p, c) -> NetworkHandler.handleDataClient(c.player(), p));
		ClientPlayNetworking.registerGlobalReceiver(LocateResultPacket.ID, (p, c) -> NetworkHandler.handleLocateResult(p));
	}
}
