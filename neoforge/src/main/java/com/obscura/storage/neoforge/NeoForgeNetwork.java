package com.obscura.storage.neoforge;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import com.obscura.storage.network.DataPacket;
import com.obscura.storage.network.HighlightNetworkPacket;
import com.obscura.storage.network.LocateResultPacket;
import com.obscura.storage.network.NetworkHandler;
import com.obscura.storage.network.OpenTerminalPacket;
import com.obscura.storage.network.PickFromStoragePacket;
import com.obscura.storage.network.ToggleRestockPacket;

/** Registers the payloads of {@link NetworkHandler}; its handlers run on the main thread. */
public class NeoForgeNetwork {
	/**
	 * Network protocol of this mod. A client or server with another version (or an older build, whose
	 * channels were in another namespace) is refused when connecting, with NeoForge's channel mismatch
	 * screen.
	 */
	public static final String PROTOCOL_VERSION = "simple_storage_remastered-5";

	@SubscribeEvent
	public static void onPayloadRegister(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
		registrar.playBidirectional(DataPacket.ID, DataPacket.STREAM_CODEC, new DirectionalPayloadHandler<>(NeoForgeNetwork::handleDataClient, NeoForgeNetwork::handleDataServer));
		registrar.playToServer(OpenTerminalPacket.ID, OpenTerminalPacket.STREAM_CODEC, NeoForgeNetwork::handleTermServer);
		// Item Locator reply. The request travels as a terminal interaction (SlotAction.LOCATE) in DataPacket.
		registrar.playToClient(LocateResultPacket.ID, LocateResultPacket.STREAM_CODEC, NeoForgeNetwork::handleLocateClient);
		// Builder's Reach
		registrar.playToServer(PickFromStoragePacket.ID, PickFromStoragePacket.STREAM_CODEC, NeoForgeNetwork::handlePickServer);
		registrar.playToServer(ToggleRestockPacket.ID, ToggleRestockPacket.STREAM_CODEC, NeoForgeNetwork::handleToggleRestockServer);
		// Highlight Connected Inventories key
		registrar.playToServer(HighlightNetworkPacket.ID, HighlightNetworkPacket.STREAM_CODEC, NeoForgeNetwork::handleHighlightNetworkServer);
	}

	private static void handleDataServer(DataPacket packet, IPayloadContext context) {
		context.enqueueWork(() -> NetworkHandler.handleDataServer((ServerPlayer) context.player(), packet));
	}

	private static void handleDataClient(DataPacket packet, IPayloadContext context) {
		context.enqueueWork(() -> NetworkHandler.handleDataClient(context.player(), packet));
	}

	private static void handleLocateClient(LocateResultPacket packet, IPayloadContext context) {
		context.enqueueWork(() -> NetworkHandler.handleLocateResult(packet));
	}

	private static void handleTermServer(OpenTerminalPacket packet, IPayloadContext context) {
		context.enqueueWork(() -> NetworkHandler.handleOpenTerminal((ServerPlayer) context.player()));
	}

	private static void handlePickServer(PickFromStoragePacket packet, IPayloadContext context) {
		context.enqueueWork(() -> NetworkHandler.handlePickFromStorage((ServerPlayer) context.player(), packet));
	}

	private static void handleToggleRestockServer(ToggleRestockPacket packet, IPayloadContext context) {
		context.enqueueWork(() -> NetworkHandler.handleToggleRestock((ServerPlayer) context.player()));
	}

	private static void handleHighlightNetworkServer(HighlightNetworkPacket packet, IPayloadContext context) {
		context.enqueueWork(() -> NetworkHandler.handleHighlightNetwork((ServerPlayer) context.player(), packet));
	}
}
