package com.obscura.storage.fabric.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.registries.Registries;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.resources.ResourceKey;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.world.item.CreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.world.item.Item;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.world.level.block.Block;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.world.level.block.entity.BlockEntityType;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.platform.services.IRegistryHelper;

public class FabricRegistryHelper implements IRegistryHelper {
	/** Entries wait here until {@link #runRegistration}: the static initializers of Content only declare them. */
	private static final Map<ResourceKey<?>, List<Runnable>> QUEUED = new HashMap<>();

	private static List<Item> tabItems = new ArrayList<>();

	private static final ResourceKey<CreativeModeTab> ITEM_GROUP = ResourceKey.create(Registries.CREATIVE_MODE_TAB, StorageMod.id("tab"));

	public static final CreativeModeTab STORAGE_MOD_TAB = FabricCreativeModeTab.builder().title(Component.translatable("itemGroup.simple_storage_remastered.tab")).icon(() -> new ItemStack(Content.terminal.get())).displayItems((p, out) -> {
		tabItems.forEach(out::accept);
	}).build();

	static {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ITEM_GROUP, STORAGE_MOD_TAB);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T, I extends T> Supplier<I> register(ResourceKey<? extends Registry<T>> registry, String name, Supplier<? extends I> factory) {
		AtomicReference<I> value = new AtomicReference<>();
		QUEUED.computeIfAbsent(registry, k -> new ArrayList<>()).add(() -> value.set(
				Registry.register((Registry<T>) BuiltInRegistries.REGISTRY.getValue(registry.identifier()), StorageMod.id(name), factory.get())));
		return value::get;
	}

	@Override
	public <B extends BlockEntity> Supplier<BlockEntityType<B>> registerBlockEntity(String name, BlockEntityFactory<B> factory, Supplier<Block[]> blocks) {
		return register(Registries.BLOCK_ENTITY_TYPE, name, () -> FabricBlockEntityTypeBuilder.<B>create(factory::create, blocks.get()).build());
	}

	@Override
	public <I extends Item> I addItemToTab(I item) {
		tabItems.add(item);
		return item;
	}

	/** Registers everything declared so far, blocks before the items and block entity types that need them. */
	public static void runRegistration() {
		for (var key : List.of(Registries.DATA_COMPONENT_TYPE, Registries.BLOCK, Registries.ITEM, Registries.BLOCK_ENTITY_TYPE, Registries.MENU)) {
			List<Runnable> entries = QUEUED.remove(key);
			if (entries != null) entries.forEach(Runnable::run);
		}
		if (!QUEUED.isEmpty()) throw new IllegalStateException("No registration order for " + QUEUED.keySet());
	}
}
