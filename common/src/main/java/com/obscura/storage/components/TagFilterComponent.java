package com.obscura.storage.components;

import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import com.obscura.storage.migration.LegacyIds;

public record TagFilterComponent(List<TagKey<Item>> tags, boolean allowList) {

	public static final Codec<TagFilterComponent> CODEC = RecordCodecBuilder.<TagFilterComponent>mapCodec(b -> {
		return b.group(
				// A tag of this mod saved under an old mod id (obscuras_storage:trims) is read under its current name
				Codec.list(TagKey.codec(Registries.ITEM).xmap(TagFilterComponent::current, t -> t)).fieldOf("tags").forGetter(TagFilterComponent::tags),
				Codec.BOOL.fieldOf("allow_list").forGetter(TagFilterComponent::allowList)
				).apply(b, TagFilterComponent::new);
	}).codec();

	private static TagKey<Item> current(TagKey<Item> tag) {
		return LegacyIds.isOld(tag.location()) ? TagKey.create(Registries.ITEM, LegacyIds.toCurrent(tag.location())) : tag;
	}

}
