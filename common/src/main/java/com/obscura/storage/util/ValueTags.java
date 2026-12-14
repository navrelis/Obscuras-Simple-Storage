package com.obscura.storage.util;

import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.core.HolderLookup;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import java.util.Optional;
import com.mojang.serialization.MapCodec;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;

public class ValueTags {
	private static final MapCodec<CompoundTag> WHOLE = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

	private static final Logger LOGGER = LogUtils.getLogger();

	/** The whole compound a block entity is loaded from, so the keys are read as they were saved. */
	@SuppressWarnings("deprecation")
	public static CompoundTag read(ValueInput input) {
		return input.read(WHOLE).orElseGet(CompoundTag::new);
	}

	/** ItemStack.parse, gone in 1.21.6: an invalid stack is logged and left out. */
	public static Optional<ItemStack> parseStack(HolderLookup.Provider provider, Tag tag) {
		return ItemStack.CODEC.parse(provider.createSerializationContext(NbtOps.INSTANCE), tag)
				.resultOrPartial(error -> LOGGER.error("Tried to load invalid item: '{}'", error));
	}

	/** ItemStack.save, gone in 1.21.6: the compound of a stack that is not empty. */
	public static CompoundTag saveStack(HolderLookup.Provider provider, ItemStack stack) {
		return (CompoundTag) ItemStack.CODEC.encodeStart(provider.createSerializationContext(NbtOps.INSTANCE), stack).getOrThrow();
	}
}
