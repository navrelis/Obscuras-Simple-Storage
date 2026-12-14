package com.obscura.storage.item;

import net.minecraft.world.entity.item.ItemEntity;

/**
 * An ItemStack remembers the item entity that holds it, as {@code ItemStack#getEntityRepresentation} did up to
 * 1.21.11. Implemented by the loader's ItemStack mixin, set by its ItemEntity mixin.
 */
public interface KnowsItemEntity {
	ItemEntity storage$itemEntity();

	void storage$setItemEntity(ItemEntity entity);
}
