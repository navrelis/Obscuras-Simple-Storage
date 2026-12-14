package com.obscura.storage.fabric;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import com.obscura.storage.network.DataPacket;
import com.obscura.storage.network.HighlightNetworkPacket;
import com.obscura.storage.network.LocateResultPacket;
import com.obscura.storage.network.NetworkHandler;
import com.obscura.storage.network.OpenTerminalPacket;
import com.obscura.storage.network.PickFromStoragePacket;
import com.obscura.storage.network.ToggleRestockPacket;

/** Registers the payloads of {@link NetworkHandler}; Fabric runs the receivers on the main thread. */
public class FabricNetwork {

	/** The payload types and the server's receivers. */
	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(DataPacket.ID, DataPacket.STREAM_CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DataPacket.ID, DataPacket.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(DataPacket.ID, (p, c) -> NetworkHandler.handleDataServer(c.player(), p));

		// Item Locator reply. The request travels as a terminal interaction (SlotAction.LOCATE) in DataPacket.
		PayloadTypeRegistry.clientboundPlay().register(LocateResultPacket.ID, LocateResultPacket.STREAM_CODEC);

		PayloadTypeRegistry.serverboundPlay().register(OpenTerminalPacket.ID, OpenTerminalPacket.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(OpenTerminalPacket.ID, (p, c) -> NetworkHandler.handleOpenTerminal(c.player()));

		// Builder's Reach
		PayloadTypeRegistry.serverboundPlay().register(PickFromStoragePacket.ID, PickFromStoragePacket.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(PickFromStoragePacket.ID, (p, c) -> NetworkHandler.handlePickFromStorage(c.player(), p));
		PayloadTypeRegistry.serverboundPlay().register(ToggleRestockPacket.ID, ToggleRestockPacket.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ToggleRestockPacket.ID, (p, c) -> NetworkHandler.handleToggleRestock(c.player()));
		// Highlight Connected Inventories key: a pointed at block, or none (the wireless terminal in hand)
		PayloadTypeRegistry.serverboundPlay().register(HighlightNetworkPacket.ID, HighlightNetworkPacket.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(HighlightNetworkPacket.ID, (p, c) -> NetworkHandler.handleHighlightNetwork(c.player(), p));
	}
}
