package com.obscura.storage.item;

import net.minecraft.world.item.ItemStack;

/**
 * Items that check a stack again when it is created or a component patch is applied, as
 * {@code Item#verifyComponentsAfterLoad} did up to 1.21.10. Called by the loader's ItemStack mixin.
 */
public interface VerifiesComponents {
	void verifyComponentsAfterLoad(ItemStack stack);
}
