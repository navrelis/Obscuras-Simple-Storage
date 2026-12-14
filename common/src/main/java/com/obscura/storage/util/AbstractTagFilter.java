package com.obscura.storage.util;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.components.StackData;
import com.obscura.storage.components.TagFilterComponent;

/** The stored settings of a Tag Item Filter, edited by its menu. */
public class AbstractTagFilter {
	protected ItemStack stack;
	protected boolean allowList;
	protected List<TagKey<Item>> tags;

	public AbstractTagFilter(ItemStack stack) {
		this.stack = stack;
		TagFilterComponent c = StackData.get(stack, StackData.TAG_FILTER);
		if (c != null) {
			tags = new ArrayList<>(c.tags());
			allowList = c.allowList();
		} else {
			tags = new ArrayList<>();
		}
	}

	public boolean isAllowList() {
		return allowList;
	}

	public void setAllowList(boolean allowList) {
		this.allowList = allowList;
	}

	public void flush() {
		StackData.set(stack, StackData.TAG_FILTER, new TagFilterComponent(new ArrayList<>(tags), allowList));
	}

	public List<TagKey<Item>> getTags() {
		return tags;
	}

	public void setTags(List<ResourceLocation> tags) {
		this.tags = tags.stream().map(t -> TagKey.create(Registries.ITEM, t)).toList();
	}
}
