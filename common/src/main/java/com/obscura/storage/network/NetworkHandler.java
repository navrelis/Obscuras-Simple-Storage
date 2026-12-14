package com.obscura.storage.network;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import com.obscura.storage.StorageMod;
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
	public static final ResourceLocation DATA_S2C = new ResourceLocation(StorageMod.modid, "data_s2c");
	public static final ResourceLocation DATA_C2S = new ResourceLocation(StorageMod.modid, "data_c2s");
	public static final ResourceLocation OPEN_TERMINAL_C2S = new ResourceLocation(StorageMod.modid, "open_term_c2s");
	public static final ResourceLocation LOCATE_S2C = new ResourceLocation(StorageMod.modid, "locate_result");
	public static final ResourceLocation PICK_FROM_STORAGE_C2S = new ResourceLocation(StorageMod.modid, "pick_from_storage");
	public static final ResourceLocation TOGGLE_RESTOCK_C2S = new ResourceLocation(StorageMod.modid, "toggle_restock");
	public static final ResourceLocation HIGHLIGHT_NETWORK_C2S = new ResourceLocation(StorageMod.modid, "highlight_network");

	/** Minimum ticks between two Open Terminal key requests of a player, each one starts a full terminal sync. */
	private static final int OPEN_TERMINAL_COOLDOWN = 10;
	private static final Map<UUID, Integer> openTerminalLast = new ConcurrentHashMap<>();

	public static void sendDataToServer(CompoundTag tag) {
		INetworkHelper.INSTANCE.sendToServer(new DataPacket(tag));
	}

	public static void sendTo(ServerPlayer player, CompoundTag tag) {
		INetworkHelper.INSTANCE.sendToPlayer(player, new DataPacket(tag));
	}

	/** Item Locator reply. The request travels as a terminal interaction (SlotAction.LOCATE) in the data packet. */
	public static void sendLocateResult(ServerPlayer player, LocateResultPacket packet) {
		INetworkHelper.INSTANCE.sendToPlayer(player, packet);
	}

	public static void openTerminal() {
		INetworkHelper.INSTANCE.sendToServer(new OpenTerminalPacket());
	}

	/** Pick-block found nothing in the inventory. Carries the targeted block and where it was hit; the server recomputes the item from them. */
	public static void pickFromStorage(BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		Vec3 l = hit.getLocation();
		INetworkHelper.INSTANCE.sendToServer(new PickFromStoragePacket(pos, hit.getDirection().get3DDataValue(), (float) (l.x - pos.getX()), (float) (l.y - pos.getY()), (float) (l.z - pos.getZ())));
	}

	public static void toggleRestock() {
		INetworkHelper.INSTANCE.sendToServer(new ToggleRestockPacket());
	}

	/** The Highlight Connected Inventories key outside a screen: the block pointed at, or null to use the wireless terminal in hand. */
	public static void highlightNetwork(@Nullable BlockPos pos) {
		INetworkHelper.INSTANCE.sendToServer(new HighlightNetworkPacket(pos));
	}

	public static void handleDataServer(ServerPlayer p, DataPacket packet) {
		try {
			if(p.containerMenu instanceof IDataReceiver r) {
				r.receive(packet.tag());
			}
		} catch (Exception e) {
			StorageMod.LOGGER.warn("Error processing terminal data packet from {}", p.getName().getString(), e);
		}
	}

	public static void handleDataClient(DataPacket packet) {
		CompoundTag tag = packet.tag();
		// Frame Labels status for the Inventory Configurator HUD
		if(tag.contains(FrameLabels.STATUS_KEY)) {
			FrameLabelsClient.receive(tag);
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		// The terminal sync state (TerminalSyncManager) lives in the menu, so deliver to it directly.
		// Going through mc.screen would drop the packet while another screen (JEI/REI/EMI) is open on top.
		if(mc.player != null && mc.player.containerMenu instanceof StorageTerminalMenu menu) {
			menu.receiveClientNBTPacket(tag);
		} else if(mc.screen instanceof IDataReceiver r) {
			r.receive(tag);
		}
	}

	public static void handleLocateResult(LocateResultPacket packet) {
		ItemLocatorClient.handleResult(packet);
	}

	public static void handleOpenTerminal(ServerPlayer p) {
		try {
			int now = p.server.getTickCount();
			Integer last = openTerminalLast.get(p.getUUID());
			if(last != null && now - last < OPEN_TERMINAL_COOLDOWN && now >= last)return;
			openTerminalLast.put(p.getUUID(), now);
			ItemStack t = PlayerInvUtil.findItem(p, i -> i.getItem() instanceof WirelessTerminal e && e.canOpen(i), ItemStack.EMPTY, Function.identity());
			if(!t.isEmpty())
				((WirelessTerminal)t.getItem()).open(p, t);
		} catch (Exception e) {
			StorageMod.LOGGER.warn("Error opening wireless terminal for {}", p.getName().getString(), e);
		}
	}

	public static void handlePickFromStorage(ServerPlayer p, PickFromStoragePacket packet) {
		try {
			BuildersReach.pickFromStorage(p, packet.pos(), BuildersReach.reportedHit(packet.pos(), packet.face(), packet.dx(), packet.dy(), packet.dz()));
		} catch (Exception e) {
			StorageMod.LOGGER.warn("Error picking a block from storage for {}", p.getName().getString(), e);
		}
	}

	public static void handleToggleRestock(ServerPlayer p) {
		try {
			BuildersReach.toggleRestock(p);
		} catch (Exception e) {
			StorageMod.LOGGER.warn("Error toggling restock for {}", p.getName().getString(), e);
		}
	}

	public static void handleHighlightNetwork(ServerPlayer p, HighlightNetworkPacket packet) {
		try {
			HighlightNetwork.request(p, packet.pos());
		} catch (Exception e) {
			StorageMod.LOGGER.warn("Error highlighting a network for {}", p.getName().getString(), e);
		}
	}

	/** A player left: forget its Open Terminal cooldown. */
	public static void onLogout(UUID player) {
		openTerminalLast.remove(player);
	}
}
