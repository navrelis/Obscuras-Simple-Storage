package com.obscura.storage.fabric;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import com.obscura.storage.network.DataPacket;
import com.obscura.storage.network.HighlightNetworkPacket;
import com.obscura.storage.network.NetworkHandler;
import com.obscura.storage.network.PickFromStoragePacket;

/** The server receivers of {@link NetworkHandler}: a packet is read on the network thread and handled on the main thread. */
public class FabricNetwork {

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(NetworkHandler.DATA_C2S, (s, p, h, buf, rp) -> {
			DataPacket packet = new DataPacket(buf);
			s.submit(() -> NetworkHandler.handleDataServer(p, packet));
		});
		ServerPlayNetworking.registerGlobalReceiver(NetworkHandler.OPEN_TERMINAL_C2S, (s, p, h, buf, rp) -> s.submit(() -> NetworkHandler.handleOpenTerminal(p)));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> NetworkHandler.onLogout(handler.getPlayer().getUUID()));
		ServerPlayNetworking.registerGlobalReceiver(NetworkHandler.PICK_FROM_STORAGE_C2S, (s, p, h, buf, rp) -> {
			PickFromStoragePacket packet = new PickFromStoragePacket(buf);
			s.submit(() -> NetworkHandler.handlePickFromStorage(p, packet));
		});
		ServerPlayNetworking.registerGlobalReceiver(NetworkHandler.TOGGLE_RESTOCK_C2S, (s, p, h, buf, rp) -> s.submit(() -> NetworkHandler.handleToggleRestock(p)));
		ServerPlayNetworking.registerGlobalReceiver(NetworkHandler.HIGHLIGHT_NETWORK_C2S, (s, p, h, buf, rp) -> {
			HighlightNetworkPacket packet = new HighlightNetworkPacket(buf);
			s.submit(() -> NetworkHandler.handleHighlightNetwork(p, packet));
		});
	}
}
