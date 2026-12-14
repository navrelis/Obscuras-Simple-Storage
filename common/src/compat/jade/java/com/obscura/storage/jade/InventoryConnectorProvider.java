package com.obscura.storage.jade;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity.UsageInfo;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.IElementHelper;
import snownee.jade.api.ui.IProgressStyle;

public enum InventoryConnectorProvider implements IBlockComponentProvider, IServerDataProvider<BlockEntity> {
	INSTANCE;

	@Override
	public ResourceLocation getUid() {
		return JadePlugin.INVENTORY_CONNECTOR;
	}

	@Override
	public void appendServerData(CompoundTag data, ServerPlayer player, Level level, BlockEntity blockEntity, boolean details) {
		InventoryConnectorBlockEntity te = (InventoryConnectorBlockEntity) blockEntity;
		UsageInfo usage = te.getUsage();
		data.putInt("free", usage.free());
		data.putInt("all", usage.all());
		data.putInt("blocks", usage.blocks());
	}

	@Override
	public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
		if (accessor.getServerData().contains("free")) {
			int free = accessor.getServerData().getInt("free");
			int all = accessor.getServerData().getInt("all");
			int blocks = accessor.getServerData().getInt("blocks");
			IElementHelper elements = IElementHelper.get();
			final IProgressStyle progressStyle = elements.progressStyle().color(0xFF8e691d, 0xFF342f26);
			tooltip.add(Component.translatable("tooltip.simple_storage_remastered.connector_info.size", free, all));
			tooltip.add(elements.progress(all == 0 ? 0 : (all - free) / (float) all, null, progressStyle, BoxStyle.DEFAULT, true));
			tooltip.add(Component.translatable("tooltip.simple_storage_remastered.connector_info.inv", blocks));
		}
	}
}
