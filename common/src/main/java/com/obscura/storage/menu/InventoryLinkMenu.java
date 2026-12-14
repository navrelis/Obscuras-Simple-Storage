package com.obscura.storage.menu;

import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.Content;
import com.obscura.storage.block.entity.InventoryCableConnectorBlockEntity;
import com.obscura.storage.compat.opac.OpacCompat;
import com.obscura.storage.inventory.ChannelVisibility;
import com.obscura.storage.inventory.RemoteConnections;
import com.obscura.storage.inventory.RemoteConnections.Channel;
import com.obscura.storage.network.NetworkHandler;
import com.obscura.storage.util.DataSlots;
import com.obscura.storage.util.IDataReceiver;

public class InventoryLinkMenu extends AbstractContainerMenu implements IDataReceiver {
	private InventoryCableConnectorBlockEntity te;
	private Inventory pinv;
	private boolean sentList;
	public int beaconLvl;

	public InventoryLinkMenu(int id, Inventory playerInv) {
		this(id, playerInv, null);
	}

	public InventoryLinkMenu(int id, Inventory playerInv, InventoryCableConnectorBlockEntity tile) {
		super(Content.inventoryLink.get(), id);
		this.te = tile;
		this.pinv = playerInv;
		addDataSlot(DataSlots.create(v -> beaconLvl = v, () -> te != null ? te.getBeaconLevel() : 0));
	}

	@Override
	public void receive(CompoundTag tag) {
		if(pinv.player.isSpectator() || te == null)return;
		UUID id = null;
		if(tag.contains("id"))id = tag.read("id", UUIDUtil.CODEC).orElseThrow();
		if(id == null) {
			UUID chn = RemoteConnections.get(pinv.player.level()).makeChannel(tag.getStringOr("d", ""), ChannelVisibility.byId(tag.getByteOr("v", (byte) 0)), pinv.player);
			if (chn != null) te.setChannel(chn);
		} else if(tag.getBooleanOr("select", false)) {
			var c = RemoteConnections.get(pinv.player.level()).getChannel(id);
			if (c != null && c.canAccess(pinv.player))
				te.setChannel(id);
		} else if(tag.contains("v")) {
			RemoteConnections.get(pinv.player.level()).editChannel(id, ChannelVisibility.byId(tag.getByteOr("v", (byte) 0)), pinv.player.getUUID());
		} else {
			RemoteConnections.get(pinv.player.level()).removeChannel(id, pinv.player.getUUID());
		}
		sentList = false;
	}

	@Override
	public boolean stillValid(Player p_38874_) {
		return te != null ? te.stillValid(p_38874_) : true;
	}

	@Override
	public void broadcastChanges() {
		if(te == null)return;
		if(!sentList) {
			CompoundTag mainTag = new CompoundTag();
			UUID chn = te.getChannel();
			if(chn != null)
				mainTag.store("selected", UUIDUtil.CODEC, chn);

			ListTag list = new ListTag();
			RemoteConnections.get(pinv.player.level()).streamChannels(pinv.player).map(LinkChannel::new).forEach(c -> {
				CompoundTag t = new CompoundTag();
				c.saveToClient(t);
				list.add(t);
			});
			mainTag.put("list", list);
			// Whether the GUI offers party channels
			mainTag.putBoolean("party", OpacCompat.isLoaded());

			NetworkHandler.sendTo((ServerPlayer) pinv.player, mainTag);
			sentList = true;
		}
		super.broadcastChanges();
	}

	@Override
	public ItemStack quickMoveStack(Player p_38941_, int p_38942_) {
		return ItemStack.EMPTY;
	}

	public static class LinkChannel {
		public UUID id;
		public String displayName;
		public ChannelVisibility visibility;
		public UUID owner;
		public String ownerName;

		public LinkChannel(Entry<UUID, Channel> e) {
			Channel c = e.getValue();
			this.id = e.getKey();
			this.displayName = c.displayName;
			this.visibility = c.visibility;
			this.owner = c.owner;
			this.ownerName = c.ownerName;
		}

		public LinkChannel(CompoundTag tag) {
			this.id = tag.read("id", UUIDUtil.CODEC).orElseThrow();
			this.displayName = tag.getStringOr("d", "");
			this.visibility = ChannelVisibility.byId(tag.getByteOr("v", (byte) 0));
			this.owner = tag.read("o", UUIDUtil.CODEC).orElseThrow();
			this.ownerName = tag.getStringOr("on", "");
		}

		public LinkChannel(ChannelVisibility visibility, String name) {
			this.visibility = visibility;
			this.displayName = name;
		}

		public void saveToClient(CompoundTag t) {
			t.store("id", UUIDUtil.CODEC, id);
			t.putString("d", displayName);
			t.putByte("v", (byte) visibility.ordinal());
			t.store("o", UUIDUtil.CODEC, owner);
			t.putString("on", ownerName == null ? "" : ownerName);
		}

		public void saveToServer(CompoundTag t) {
			t.putByte("v", (byte) visibility.ordinal());
			t.putString("d", displayName);
		}

		public static void loadAll(ListTag list, Map<UUID, LinkChannel> connections) {
			for (int i = 0; i < list.size(); i++) {
				CompoundTag t = list.getCompoundOrEmpty(i);
				UUID channel = t.read("id", UUIDUtil.CODEC).orElseThrow();
				connections.put(channel, new LinkChannel(t));
			}
		}
	}
}
