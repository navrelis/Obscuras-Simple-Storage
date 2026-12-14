package com.obscura.storage.menu.workshop;

import java.util.Locale;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The modes of the Workshop Terminal. Each mode but crafting is unlocked by its block in its upgrade slot. */
public enum WorkshopMode {
	CRAFTING(Items.CRAFTING_TABLE),
	ANVIL(Items.ANVIL),
	SMITHING(Items.SMITHING_TABLE),
	STONECUTTER(Items.STONECUTTER),
	GRINDSTONE(Items.GRINDSTONE),
	ENCHANTING(Items.ENCHANTING_TABLE),
	ENDER_CHEST(Items.ENDER_CHEST),
	;
	public static final WorkshopMode[] VALUES = values();
	/** The number of upgrade slots: one per mode but crafting. */
	public static final int UPGRADES = VALUES.length - 1;

	/** The tab icon, and the block that unlocks the mode. */
	public final Item icon;

	WorkshopMode(Item icon) {
		this.icon = icon;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** The upgrade slot of this mode, -1 for crafting. */
	public int upgradeSlot() {
		return ordinal() - 1;
	}

	public static WorkshopMode ofUpgradeSlot(int slot) {
		return VALUES[slot + 1];
	}

	/** Whether the stack unlocks this mode. Any anvil counts, also a damaged one. */
	public boolean isUpgrade(ItemStack stack) {
		if (this == CRAFTING)return false;
		return this == ANVIL ? stack.is(ItemTags.ANVIL) : stack.is(icon);
	}
}
