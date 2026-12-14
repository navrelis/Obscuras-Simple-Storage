package com.obscura.storage.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity.UsageInfo;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum InventoryConnectorProvider implements IServerDataProvider<BlockAccessor> {
	INSTANCE;

	@Override
	public Identifier getUid() {
		return JadePlugin.INVENTORY_CONNECTOR;
	}

	@Override
	public void appendServerData(CompoundTag data, BlockAccessor accessor) {
		InventoryConnectorBlockEntity te = (InventoryConnectorBlockEntity) accessor.getBlockEntity();
		UsageInfo usage = te.getUsage();
		data.putInt("free", usage.free());
		data.putInt("all", usage.all());
		data.putInt("blocks", usage.blocks());
	}

	// Jade refuses a data provider that is also a component provider
	public enum Client implements IBlockComponentProvider {
		INSTANCE;

		@Override
		public Identifier getUid() {
			return InventoryConnectorProvider.INSTANCE.getUid();
		}

		@Override
		public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
			if (accessor.getServerData().contains("free")) {
				int free = accessor.getServerData().getIntOr("free", 0);
				int all = accessor.getServerData().getIntOr("all", 0);
				int blocks = accessor.getServerData().getIntOr("blocks", 0);
				tooltip.add(Component.translatable("tooltip.simple_storage_remastered.connector_info.size", free, all));
				JadeUtil.addUsageBar(tooltip, all == 0 ? 0 : (all - free) / (float) all);
				tooltip.add(Component.translatable("tooltip.simple_storage_remastered.connector_info.inv", blocks));
			}
		}
	}
}
