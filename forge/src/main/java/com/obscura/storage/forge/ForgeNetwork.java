package com.obscura.storage.forge;

import java.util.function.Supplier;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import com.obscura.storage.StorageMod;
import com.obscura.storage.network.DataPacket;
import com.obscura.storage.network.HighlightNetworkPacket;
import com.obscura.storage.network.LocateResultPacket;
import com.obscura.storage.network.ModPacket;
import com.obscura.storage.network.NetworkHandler;
import com.obscura.storage.network.OpenTerminalPacket;
import com.obscura.storage.network.PickFromStoragePacket;
import com.obscura.storage.network.ToggleRestockPacket;

/** One {@link SimpleChannel} for the packets of {@link NetworkHandler}; its handlers run on the main thread. */
public class ForgeNetwork {
	/**
	 * Network protocol of this mod. A client or server with another version (or an older build, whose
	 * channel was in another namespace) is refused when connecting.
	 */
	public static final String PROTOCOL_VERSION = "simple_storage_remastered-5";
	public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
			new ResourceLocation(StorageMod.modid, "main"),
			() -> PROTOCOL_VERSION,
			PROTOCOL_VERSION::equals,
			PROTOCOL_VERSION::equals
			);

	public static void init() {
		int id = 0;
		INSTANCE.registerMessage(id++, DataPacket.class, DataPacket::write, DataPacket::new, ForgeNetwork::handleData);
		INSTANCE.registerMessage(id++, OpenTerminalPacket.class, OpenTerminalPacket::write, OpenTerminalPacket::new, ForgeNetwork::handleOpenTerminal);
		INSTANCE.registerMessage(id++, LocateResultPacket.class, LocateResultPacket::write, LocateResultPacket::new, ForgeNetwork::handleLocate);
		INSTANCE.registerMessage(id++, PickFromStoragePacket.class, PickFromStoragePacket::write, PickFromStoragePacket::new, ForgeNetwork::handlePick);
		INSTANCE.registerMessage(id++, ToggleRestockPacket.class, ToggleRestockPacket::write, ToggleRestockPacket::new, ForgeNetwork::handleRestock);
		// Appended last: the ids of the messages above stay as they are
		INSTANCE.registerMessage(id++, HighlightNetworkPacket.class, HighlightNetworkPacket::write, HighlightNetworkPacket::new, ForgeNetwork::handleHighlightNetwork);
	}

	private static void handleData(DataPacket packet, Supplier<NetworkEvent.Context> ctx) {
		NetworkEvent.Context c = ctx.get();
		if(c.getDirection() == NetworkDirection.PLAY_TO_SERVER) {
			ServerPlayer p = c.getSender();
			if(p != null)c.enqueueWork(() -> NetworkHandler.handleDataServer(p, packet));
		} else if(c.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
			c.enqueueWork(() -> NetworkHandler.handleDataClient(packet));
		}
		c.setPacketHandled(true);
	}

	private static void handleLocate(LocateResultPacket packet, Supplier<NetworkEvent.Context> ctx) {
		NetworkEvent.Context c = ctx.get();
		if(c.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
			c.enqueueWork(() -> NetworkHandler.handleLocateResult(packet));
		}
		c.setPacketHandled(true);
	}

	private static void handleOpenTerminal(OpenTerminalPacket packet, Supplier<NetworkEvent.Context> ctx) {
		NetworkEvent.Context c = ctx.get();
		ServerPlayer p = c.getSender();
		if(p != null) {
			c.enqueueWork(() -> NetworkHandler.handleOpenTerminal(p));
		}
		c.setPacketHandled(true);
	}

	private static void handlePick(PickFromStoragePacket packet, Supplier<NetworkEvent.Context> ctx) {
		NetworkEvent.Context c = ctx.get();
		ServerPlayer p = c.getSender();
		if(p != null) {
			c.enqueueWork(() -> NetworkHandler.handlePickFromStorage(p, packet));
		}
		c.setPacketHandled(true);
	}

	private static void handleRestock(ToggleRestockPacket packet, Supplier<NetworkEvent.Context> ctx) {
		NetworkEvent.Context c = ctx.get();
		ServerPlayer p = c.getSender();
		if(p != null) {
			c.enqueueWork(() -> NetworkHandler.handleToggleRestock(p));
		}
		c.setPacketHandled(true);
	}

	private static void handleHighlightNetwork(HighlightNetworkPacket packet, Supplier<NetworkEvent.Context> ctx) {
		NetworkEvent.Context c = ctx.get();
		ServerPlayer p = c.getSender();
		if(p != null) {
			c.enqueueWork(() -> NetworkHandler.handleHighlightNetwork(p, packet));
		}
		c.setPacketHandled(true);
	}
}
