package com.obscura.storage.forge;

import java.util.function.BiConsumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.payload.PayloadProtocol;

import com.obscura.storage.StorageMod;
import com.obscura.storage.forge.client.ForgeClientPlayer;
import com.obscura.storage.network.DataPacket;
import com.obscura.storage.network.HighlightNetworkPacket;
import com.obscura.storage.network.LocateResultPacket;
import com.obscura.storage.network.NetworkHandler;
import com.obscura.storage.network.OpenTerminalPacket;
import com.obscura.storage.network.PickFromStoragePacket;
import com.obscura.storage.network.ToggleRestockPacket;

/** One Forge payload channel for the payloads of {@link NetworkHandler}; its handlers run on the main thread. */
public class ForgeNetwork {
	/**
	 * Network protocol of this mod. A client or server with another version (or an older build, whose
	 * channels were in another namespace) is refused when connecting.
	 */
	public static final int PROTOCOL_VERSION = 5;

	private static Channel<CustomPacketPayload> channel;

	public static Channel<CustomPacketPayload> channel() {
		return channel;
	}

	public static void init() {
		PayloadProtocol<RegistryFriendlyByteBuf, CustomPacketPayload> play = ChannelBuilder.named(StorageMod.id("main"))
				.networkProtocolVersion(PROTOCOL_VERSION)
				.payloadChannel()
				.play();

		play.bidirectional().add(DataPacket.ID, codec(DataPacket.STREAM_CODEC), handler((packet, ctx) -> {
			if (ctx.isServerSide())NetworkHandler.handleDataServer(ctx.getSender(), packet);
			else NetworkHandler.handleDataClient(ForgeClientPlayer.get(), packet);
		}));
		// Item Locator reply. The request travels as a terminal interaction (SlotAction.LOCATE) in DataPacket.
		play.clientbound().add(LocateResultPacket.ID, codec(LocateResultPacket.STREAM_CODEC), handler((packet, ctx) -> NetworkHandler.handleLocateResult(packet)));
		play.serverbound()
				.add(OpenTerminalPacket.ID, codec(OpenTerminalPacket.STREAM_CODEC), handler((packet, ctx) -> NetworkHandler.handleOpenTerminal(ctx.getSender())))
				// Builder's Reach
				.add(PickFromStoragePacket.ID, codec(PickFromStoragePacket.STREAM_CODEC), handler((packet, ctx) -> NetworkHandler.handlePickFromStorage(ctx.getSender(), packet)))
				.add(ToggleRestockPacket.ID, codec(ToggleRestockPacket.STREAM_CODEC), handler((packet, ctx) -> NetworkHandler.handleToggleRestock(ctx.getSender())))
				// Highlight Connected Inventories key
				.add(HighlightNetworkPacket.ID, codec(HighlightNetworkPacket.STREAM_CODEC), handler((packet, ctx) -> NetworkHandler.handleHighlightNetwork(ctx.getSender(), packet)));
		channel = play.bidirectional().build();
	}

	// The codecs read any RegistryFriendlyByteBuf, Forge's flow wants the exact buffer type
	@SuppressWarnings("unchecked")
	private static <T> StreamCodec<RegistryFriendlyByteBuf, T> codec(StreamCodec<?, T> codec) {
		return (StreamCodec<RegistryFriendlyByteBuf, T>) codec;
	}

	private static <T> BiConsumer<T, CustomPayloadEvent.Context> handler(BiConsumer<T, CustomPayloadEvent.Context> handle) {
		return (packet, context) -> {
			context.enqueueWork(() -> handle.accept(packet, context));
			context.setPacketHandled(true);
		};
	}
}
