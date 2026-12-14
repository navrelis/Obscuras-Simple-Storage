package com.obscura.storage.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.obscura.storage.StorageMod;
import com.obscura.storage.block.AbstractFilterBlock;
import com.obscura.storage.block.BasicInventoryHopperBlock;
import com.obscura.storage.block.InventoryConnectorBlock;
import com.obscura.storage.block.entity.AbstractFilterBlockEntity;
import com.obscura.storage.block.entity.BasicInventoryHopperBlockEntity;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;

import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class JadePlugin implements IWailaPlugin {
	public static final Identifier INVENTORY_CONNECTOR = Identifier.tryBuild(StorageMod.modid, "inventory_connector");
	public static final Identifier INVENTORY_CONFIG = Identifier.tryBuild(StorageMod.modid, "inventory_config");
	public static final Identifier INVENTORY_HOPPER = Identifier.tryBuild(StorageMod.modid, "inventory_hopper");
	public static final Identifier FILTER_BLOCK = Identifier.tryBuild(StorageMod.modid, "filter_block");

	@Override
	public void register(IWailaCommonRegistration registration) {
		registration.registerBlockDataProvider(dataOnly(InventoryConnectorProvider.INSTANCE), InventoryConnectorBlockEntity.class);
		registration.registerBlockDataProvider(dataOnly(InventoryConfigProvider.INSTANCE), BlockEntity.class);
		registration.registerBlockDataProvider(dataOnly(InventoryHopperProvider.INSTANCE), BasicInventoryHopperBlockEntity.class);
		registration.registerBlockDataProvider(dataOnly(FilterBlockProvider.INSTANCE), AbstractFilterBlockEntity.class);
	}

	@Override
	public void registerClient(IWailaClientRegistration registration) {
		registration.registerBlockComponent(InventoryConnectorProvider.INSTANCE, InventoryConnectorBlock.class);
		registration.registerBlockComponent(InventoryConfigProvider.INSTANCE, Block.class);
		registration.registerBlockComponent(InventoryHopperProvider.INSTANCE, BasicInventoryHopperBlock.class);
		registration.registerBlockComponent(FilterBlockProvider.INSTANCE, AbstractFilterBlock.class);
	}

	// Jade refuses a data provider that is also a component provider (since 1.21.6), so only the data half is registered
	private static IServerDataProvider<BlockAccessor> dataOnly(IServerDataProvider<BlockAccessor> p) {
		return new IServerDataProvider<>() {
			@Override
			public Identifier getUid() {
				return p.getUid();
			}

			@Override
			public void appendServerData(CompoundTag data, BlockAccessor accessor) {
				p.appendServerData(data, accessor);
			}
		};
	}
}
