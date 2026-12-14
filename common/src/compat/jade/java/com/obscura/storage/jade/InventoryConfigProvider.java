package com.obscura.storage.jade;

import com.obscura.storage.util.ValueTags;
import com.obscura.storage.migration.LegacyData;
import java.util.Locale;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.util.Priority;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum InventoryConfigProvider implements IServerDataProvider<BlockAccessor> {
	INSTANCE;

	@Override
	public Identifier getUid() {
		return JadePlugin.INVENTORY_CONFIG;
	}

	@Override
	public void appendServerData(CompoundTag data, BlockAccessor accessor) {
		BlockFilter bf = BlockFilter.getFilterAt(accessor.getLevel(), accessor.getPosition());
		if (bf != null) {
			data.putBoolean("bf", true);
			data.putBoolean("skip", bf.skip());
			data.putByte("pr", (byte) bf.getPriority().ordinal());
			var f = bf.filter.getItem(0);
			if (!f.isEmpty()) {
				data.put("filter", ValueTags.saveStack(accessor.getLevel().registryAccess(), f));
			}
		}
	}

	// Jade refuses a data provider that is also a component provider
	public enum Client implements IBlockComponentProvider {
		INSTANCE;

		@Override
		public Identifier getUid() {
			return InventoryConfigProvider.INSTANCE.getUid();
		}

		@Override
		public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
			if (accessor.getServerData().getBooleanOr("bf", false)) {
				boolean skip = accessor.getServerData().getBooleanOr("skip", false);
				var f = LegacyData.parseStack(accessor.getLevel().registryAccess(), accessor.getServerData().getCompoundOrEmpty("filter"));
				tooltip.add(Component.translatable("tooltip.simple_storage_remastered.block_filter"));
				Priority pr = Priority.VALUES[Math.abs(accessor.getServerData().getByteOr("pr", (byte) 0)) % Priority.VALUES.length];
				if (skip) {
					tooltip.add(Component.translatable("tooltip.simple_storage_remastered.block_filter.skip"));
				} else {
					tooltip.add(Component.translatable("tooltip.simple_storage_remastered.priority_" + pr.name().toLowerCase(Locale.ROOT)));
					if (!f.isEmpty()) {
						JadeUtil.addFilterInfo(tooltip, accessor, f);
					}
				}
			}
		}
	}
}
