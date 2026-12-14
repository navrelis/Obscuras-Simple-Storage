package com.obscura.storage.platform;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Since 1.21.2 block and item Properties carry their registry id: that of the entry GameObject is building. */
public final class RegistryIds {
	static Identifier current;

	private RegistryIds() {}

	public static BlockBehaviour.Properties block() {
		return block(BlockBehaviour.Properties.of());
	}

	public static BlockBehaviour.Properties block(BlockBehaviour.Properties properties) {
		return properties.setId(ResourceKey.create(Registries.BLOCK, current));
	}

	public static Item.Properties item() {
		return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, current));
	}

	/** An item that places a block: named by the block's translation key, as before. */
	public static Item.Properties blockItem() {
		return item().useBlockDescriptionPrefix();
	}
}
