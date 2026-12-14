package com.obscura.storage.jade;

import com.obscura.storage.util.ValueTags;
import com.obscura.storage.migration.LegacyData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.block.entity.BasicInventoryHopperBlockEntity;
import com.obscura.storage.util.HopperLogic;
import com.obscura.storage.util.HopperMode;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum InventoryHopperProvider implements IServerDataProvider<BlockAccessor> {
	INSTANCE;

	@Override
	public Identifier getUid() {
		return JadePlugin.INVENTORY_HOPPER;
	}

	@Override
	public void appendServerData(CompoundTag data, BlockAccessor accessor) {
		BasicInventoryHopperBlockEntity te = (BasicInventoryHopperBlockEntity) accessor.getBlockEntity();
		var f = te.getFilter();
		if (!f.isEmpty()) {
			data.put("filter", ValueTags.saveStack(accessor.getLevel().registryAccess(), f));
		}
		data.putBoolean("enabled", te.isEnabled());
		data.putByte("mode", (byte) te.getMode().ordinal());
		data.putByte("amount", (byte) te.getAmount());
	}

	// Jade refuses a data provider that is also a component provider
	public enum Client implements IBlockComponentProvider {
		INSTANCE;

		@Override
		public Identifier getUid() {
			return InventoryHopperProvider.INSTANCE.getUid();
		}

		@Override
		public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
			var f = LegacyData.parseStack(accessor.getLevel().registryAccess(), accessor.getServerData().getCompoundOrEmpty("filter"));
			if (!f.isEmpty()) {
				JadeUtil.addFilterInfo(tooltip, accessor, f);
			}
			HopperMode mode = HopperMode.byId(accessor.getServerData().getByteOr("mode", (byte) 0));
			if (mode != HopperMode.NORMAL) {
				int amount = HopperLogic.clampAmount(accessor.getServerData().getByteOr("amount", (byte) 0));
				tooltip.add(Component.translatable("tooltip.simple_storage_remastered.hopper_mode_amount", Component.translatable(mode.getTranslationKey()), amount));
			}
			if (!accessor.getServerData().getBooleanOr("enabled", false)) {
				tooltip.add(Component.translatable("tooltip.simple_storage_remastered.disabled_by_redstone"));
			}
		}
	}
}
