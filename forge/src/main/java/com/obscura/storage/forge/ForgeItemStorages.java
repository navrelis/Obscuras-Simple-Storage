package com.obscura.storage.forge;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.eventbus.api.IEventBus;

/** The item handlers the mod's block entities expose. */
public class ForgeItemStorages {

	public static void register(IEventBus forge) {
		// Shulker Dock item handler (Fabric: ItemStorage.SIDED)
		forge.addGenericListener(BlockEntity.class, ShulkerDockCapability::attach);
	}
}
