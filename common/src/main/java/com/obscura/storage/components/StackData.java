package com.obscura.storage.components;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.block.IPaintable;
import com.obscura.storage.migration.LegacyIds;

/** The mod's data on item stacks. Versions before 1.20.5 keep it in the stack's NBT, so only this class touches it. */
public final class StackData {
	private static final String PAINT_KEY = "block", BLOCK_ENTITY_KEY = "BlockEntityTag";
	private static final String BIND_X = "BindX", BIND_Y = "BindY", BIND_Z = "BindZ", BIND_DIM = "BindDim";
	private static final String RESTOCK_KEY = "Restock";
	private static final String FILTER_KEY = "Filter", MATCH_NBT_KEY = "matchNBT", ALLOW_KEY = "allowlist", TAGS_KEY = "tags";
	private static final String REQUIRED_KEY = "Required", EXCLUDED_KEY = "Excluded";

	/** The block a Paint Kit holds. */
	public static final Type<BlockState> PAINT = new Type<>(
			tag -> tag.contains(PAINT_KEY) ? IPaintable.readBlockState(null, tag.getCompound(PAINT_KEY)) : null,
			(stack, state) -> stack.getOrCreateTag().put(PAINT_KEY, NbtUtils.writeBlockState(state)),
			PAINT_KEY);

	/** The paint of a painted block item: the block entity data vanilla copies into the placed block. */
	public static final Type<BlockState> BLOCK_PAINT = new Type<>(
			tag -> {
				CompoundTag be = tag.getCompound(BLOCK_ENTITY_KEY);
				return be.contains(PAINT_KEY) ? IPaintable.readBlockState(null, be.getCompound(PAINT_KEY)) : null;
			},
			(stack, state) -> stack.getOrCreateTagElement(BLOCK_ENTITY_KEY).put(PAINT_KEY, NbtUtils.writeBlockState(state)),
			BLOCK_ENTITY_KEY);

	/** The terminal a wireless terminal is bound to. */
	public static final Type<WorldPos> BOUND_POS = new Type<>(
			tag -> {
				if (!tag.contains(BIND_X))return null;
				ResourceLocation dim = ResourceLocation.tryParse(tag.getString(BIND_DIM));
				return new WorldPos(dim == null ? null : ResourceKey.create(Registry.DIMENSION_REGISTRY, dim),
						new BlockPos(tag.getInt(BIND_X), tag.getInt(BIND_Y), tag.getInt(BIND_Z)));
			},
			(stack, bound) -> {
				CompoundTag tag = stack.getOrCreateTag();
				tag.putInt(BIND_X, bound.pos().getX());
				tag.putInt(BIND_Y, bound.pos().getY());
				tag.putInt(BIND_Z, bound.pos().getZ());
				tag.putString(BIND_DIM, bound.dim().location().toString());
			},
			BIND_X, BIND_Y, BIND_Z, BIND_DIM);

	/** Restock of the Advanced Wireless Terminal. Off is stored as "no tag", so untouched terminals keep their plain NBT. */
	public static final Type<Boolean> RESTOCK = new Type<>(
			tag -> tag.contains(RESTOCK_KEY) ? tag.getBoolean(RESTOCK_KEY) : null,
			(stack, on) -> {
				if (on)stack.getOrCreateTag().putBoolean(RESTOCK_KEY, true);
				else removeKeys(stack, RESTOCK_KEY);
			},
			RESTOCK_KEY);

	public static final Type<SimpleItemFilterComponent> SIMPLE_FILTER = new Type<>(
			tag -> {
				if (!tag.contains(FILTER_KEY) && !tag.contains(MATCH_NBT_KEY) && !tag.contains(ALLOW_KEY))return null;
				ListTag list = tag.getList(FILTER_KEY, Tag.TAG_COMPOUND);
				List<ItemStack> stacks = new ArrayList<>(list.size());
				for (int i = 0; i < list.size(); i++) {
					ItemStack s = ItemStack.of(list.getCompound(i));
					if (!s.isEmpty())stacks.add(s);
				}
				return new SimpleItemFilterComponent(stacks, tag.getBoolean(MATCH_NBT_KEY), tag.getBoolean(ALLOW_KEY));
			},
			(stack, filter) -> {
				ListTag list = new ListTag();
				for (ItemStack s : filter.stacks()) {
					if (!s.isEmpty())list.add(s.save(new CompoundTag()));
				}
				CompoundTag tag = stack.getOrCreateTag();
				tag.put(FILTER_KEY, list);
				tag.putBoolean(MATCH_NBT_KEY, filter.matchComp());
				tag.putBoolean(ALLOW_KEY, filter.allowList());
			},
			FILTER_KEY, MATCH_NBT_KEY, ALLOW_KEY);

	public static final Type<TagFilterComponent> TAG_FILTER = new Type<>(
			tag -> {
				if (!tag.contains(TAGS_KEY) && !tag.contains(ALLOW_KEY))return null;
				ListTag list = tag.getList(TAGS_KEY, Tag.TAG_STRING);
				List<TagKey<Item>> tags = new ArrayList<>(list.size());
				try {
					for (int i = 0; i < list.size(); i++) {
						// A tag of this mod saved by an older version (obscuras_storage:trims, toms_storage:trims) is read under its current name
						tags.add(TagKey.create(Registry.ITEM_REGISTRY, LegacyIds.toCurrent(new ResourceLocation(list.getString(i)))));
					}
				} catch (Exception e) {
					// A broken entry ends the list, what was read before it stays
				}
				return new TagFilterComponent(tags, tag.getBoolean(ALLOW_KEY));
			},
			(stack, filter) -> {
				CompoundTag tag = stack.getOrCreateTag();
				tag.putBoolean(ALLOW_KEY, filter.allowList());
				ListTag list = new ListTag();
				filter.tags().forEach(t -> list.add(StringTag.valueOf(t.location().toString())));
				tag.put(TAGS_KEY, list);
			},
			TAGS_KEY, ALLOW_KEY);

	public static final Type<ConditionFilterComponent> CONDITION_FILTER = new Type<>(
			tag -> tag.contains(REQUIRED_KEY) || tag.contains(EXCLUDED_KEY) ?
					new ConditionFilterComponent(tag.getInt(REQUIRED_KEY), tag.getInt(EXCLUDED_KEY)) : null,
			(stack, filter) -> {
				if (filter.isEmpty()) {
					removeKeys(stack, REQUIRED_KEY, EXCLUDED_KEY);
					return;
				}
				CompoundTag tag = stack.getOrCreateTag();
				tag.putInt(REQUIRED_KEY, filter.required());
				tag.putInt(EXCLUDED_KEY, filter.excluded());
			},
			REQUIRED_KEY, EXCLUDED_KEY);

	public static final Type<ConfiguratorComponent> CONFIGURATOR = new Type<>(
			ConfiguratorComponent::read, ConfiguratorComponent::write, ConfiguratorComponent.ROOT_TAG);

	public static final class Type<T> {
		private final Function<CompoundTag, T> reader;
		private final BiConsumer<ItemStack, T> writer;
		private final String[] keys;

		private Type(Function<CompoundTag, T> reader, BiConsumer<ItemStack, T> writer, String... keys) {
			this.reader = reader;
			this.writer = writer;
			this.keys = keys;
		}
	}

	private StackData() {
	}

	/** The stack's value, or null when it has none. Never creates a tag. */
	public static <T> T get(ItemStack stack, Type<T> type) {
		CompoundTag tag = stack.getTag();
		return tag == null ? null : type.reader.apply(tag);
	}

	public static <T> void set(ItemStack stack, Type<T> type, T value) {
		type.writer.accept(stack, value);
	}

	/** Removes the value; a tag left without keys is dropped, so the stack merges with untouched ones again. */
	public static void remove(ItemStack stack, Type<?> type) {
		removeKeys(stack, type.keys);
	}

	static void removeKeys(ItemStack stack, String... keys) {
		CompoundTag tag = stack.getTag();
		if (tag == null)return;
		for (String key : keys)tag.remove(key);
		if (tag.isEmpty())stack.setTag(null);
	}
}
