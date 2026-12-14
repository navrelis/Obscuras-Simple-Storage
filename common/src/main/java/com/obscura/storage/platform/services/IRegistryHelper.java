package com.obscura.storage.platform.services;

import java.util.function.Supplier;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.platform.Services;

/** Loader specific registration behind {@code platform/GameObject} and {@code platform/Platform}. */
public interface IRegistryHelper {
	IRegistryHelper INSTANCE = Services.load(IRegistryHelper.class);

	<T, I extends T> Supplier<I> register(ResourceKey<? extends Registry<T>> registry, String name, Supplier<? extends I> factory);

	<B extends BlockEntity> Supplier<BlockEntityType<B>> registerBlockEntity(String name, BlockEntityFactory<B> factory, Supplier<Block[]> blocks);

	/** The mod's creative tab. */
	CreativeModeTab tab();

	/** Appends the item to the mod's creative tab. */
	<I extends Item> I addItemToTab(I item);

	interface BlockEntityFactory<B extends BlockEntity> {
		B create(BlockPos pos, BlockState state);
	}
}
