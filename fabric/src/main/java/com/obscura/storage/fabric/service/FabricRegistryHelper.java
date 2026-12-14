package com.obscura.storage.fabric.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.platform.services.IRegistryHelper;

public class FabricRegistryHelper implements IRegistryHelper {
	/** Entries wait here until {@link #runRegistration}: the static initializers of Content only declare them. */
	private static final Map<ResourceKey<?>, List<Runnable>> QUEUED = new HashMap<>();

	private static List<Item> tabItems = new ArrayList<>();

	public static final CreativeModeTab STORAGE_MOD_TAB = FabricItemGroupBuilder.create(StorageMod.id("tab")).icon(() -> new ItemStack(Content.terminal.get())).appendItems(out -> {
		tabItems.forEach(item -> out.add(new ItemStack(item)));
	}).build();

	@Override
	@SuppressWarnings("unchecked")
	public <T, I extends T> Supplier<I> register(ResourceKey<? extends Registry<T>> registry, String name, Supplier<? extends I> factory) {
		AtomicReference<I> value = new AtomicReference<>();
		QUEUED.computeIfAbsent(registry, k -> new ArrayList<>()).add(() -> value.set(
				Registry.register((Registry<T>) Registry.REGISTRY.get(registry.location()), StorageMod.id(name), factory.get())));
		return value::get;
	}

	@Override
	public <B extends BlockEntity> Supplier<BlockEntityType<B>> registerBlockEntity(String name, BlockEntityFactory<B> factory, Supplier<Block[]> blocks) {
		return register(Registry.BLOCK_ENTITY_TYPE_REGISTRY, name, () -> BlockEntityType.Builder.<B>of(factory::create, blocks.get()).build(null));
	}

	@Override
	public CreativeModeTab tab() {
		return STORAGE_MOD_TAB;
	}

	@Override
	public <I extends Item> I addItemToTab(I item) {
		tabItems.add(item);
		return item;
	}

	/** Registers everything declared so far, blocks before the items and block entity types that need them. */
	public static void runRegistration() {
		for (var key : List.of(Registry.BLOCK_REGISTRY, Registry.ITEM_REGISTRY, Registry.BLOCK_ENTITY_TYPE_REGISTRY, Registry.MENU_REGISTRY)) {
			List<Runnable> entries = QUEUED.remove(key);
			if (entries != null) entries.forEach(Runnable::run);
		}
		if (!QUEUED.isEmpty()) throw new IllegalStateException("No registration order for " + QUEUED.keySet());
	}
}
