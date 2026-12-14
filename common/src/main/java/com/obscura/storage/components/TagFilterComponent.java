package com.obscura.storage.components;

import java.util.List;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** Stored state of the Tag Item Filter. */
public record TagFilterComponent(List<TagKey<Item>> tags, boolean allowList) {
}
