package com.obscura.storage.network;

import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;

import com.obscura.storage.client.FrameLabelsClient;
import com.obscura.storage.client.ItemLocatorClient;
import com.obscura.storage.inventory.FrameLabels;
import com.obscura.storage.item.WirelessTerminal;
import com.obscura.storage.menu.StorageTerminalMenu;
import com.obscura.storage.platform.services.INetworkHelper;
import com.obscura.storage.util.BuildersReach;
import com.obscura.storage.util.HighlightNetwork;
import com.obscura.storage.util.IDataReceiver;
import com.obscura.storage.util.PlayerInvUtil;

/**
 * The mod's packets: the terminal data channel both ways, Open Terminal key, the Item Locator reply, Builder's Reach
 * pick and Restock toggle and the Highlight Connected Inventories key. The loader registers them and calls the
 * {@code handle*} methods on the main thread. The client handlers only touch client classes when they run, so this
 * class loads on a dedicated server.
 */
public class NetworkHandler {

	public static void sendDataToServer(CompoundTag tag) {
		INetworkHelper.INSTANCE.sendToServer(new DataPacket(tag));
	}

	public static void sendTo(ServerPlayer player, CompoundTag tag) {
		INetworkHelper.INSTANCE.sendToPlayer(player, new DataPacket(tag));
	}

	public static void sendLocateResult(ServerPlayer player, LocateResultPacket packet) {
		INetworkHelper.INSTANCE.sendToPlayer(player, packet);
	}

	public static void openTerminal() {
		INetworkHelper.INSTANCE.sendToServer(new OpenTerminalPacket());
	}

	public static void pickFromStorage(BlockHitResult hit) {
		INetworkHelper.INSTANCE.sendToServer(PickFromStoragePacket.of(hit));
	}

	public static void toggleRestock() {
		INetworkHelper.INSTANCE.sendToServer(new ToggleRestockPacket());
	}

	/** The Highlight Connected Inventories key outside a screen: the block pointed at, or null to use the wireless terminal in hand. */
	public static void highlightNetwork(@Nullable BlockPos pos) {
		INetworkHelper.INSTANCE.sendToServer(new HighlightNetworkPacket(pos));
	}

	public static void handleDataServer(ServerPlayer sender, DataPacket packet) {
		if(sender.isSpectator())return;
		if(sender.containerMenu instanceof IDataReceiver d && sender.containerMenu.stillValid(sender)) {
			d.receive(packet.tag());
		}
	}

	public static void handleDataClient(@Nullable Player player, DataPacket packet) {
		// Frame Labels status for the Inventory Configurator HUD
		if (packet.tag().contains(FrameLabels.STATUS_KEY)) {
			FrameLabelsClient.receive(packet.tag());
			return;
		}
		// Terminal sync state lives in the menu, which stays open while another screen (a recipe
		// viewer) covers the terminal. Deliver it there so no delta is lost; the terminal screen
		// picks the update up from the menu. Everything else is screen-only state.
		if(player != null && player.containerMenu instanceof StorageTerminalMenu m) {
			m.receiveClientNBTPacket(packet.tag());
		} else if(Minecraft.getInstance().gui.screen() instanceof IDataReceiver d) {
			d.receive(packet.tag());
		}
	}

	public static void handleLocateResult(LocateResultPacket packet) {
		ItemLocatorClient.handleResult(packet);
	}

	public static void handleOpenTerminal(ServerPlayer sender) {
		ItemStack t = PlayerInvUtil.findItem(sender, i -> i.getItem() instanceof WirelessTerminal e && e.canOpen(i), ItemStack.EMPTY, Function.identity());
		if(!t.isEmpty())
			((WirelessTerminal)t.getItem()).open(sender, t);
	}

	public static void handlePickFromStorage(ServerPlayer sender, PickFromStoragePacket packet) {
		BuildersReach.pickFromStorage(sender, packet.pos(), packet.face(), packet.offset());
	}

	public static void handleToggleRestock(ServerPlayer sender) {
		BuildersReach.toggleRestock(sender);
	}

	public static void handleHighlightNetwork(ServerPlayer sender, HighlightNetworkPacket packet) {
		HighlightNetwork.request(sender, packet.pos());
	}
}
