package com.obscura.storage.forge.service;

import net.minecraft.core.NonNullList;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegisterEvent;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.forge.LegacyRegistryAliases;
import com.obscura.storage.platform.services.IRegistryHelper;

public class ForgeRegistryHelper implements IRegistryHelper {
	/** One per registry, created on the first entry, with every name registered there for the old-id aliases. */
	private static final Map<ResourceKey<?>, Entries<?>> REGISTERS = new LinkedHashMap<>();

	private static List<Item> tabItems = new ArrayList<>();

	public static final CreativeModeTab STORAGE_MOD_TAB = new CreativeModeTab("simple_storage_remastered.tab") {
		@Override
		public ItemStack makeIcon() {
			return new ItemStack(Content.terminal.get());
		}

		@Override
		public void fillItemList(NonNullList<ItemStack> out) {
			tabItems.forEach(item -> out.add(new ItemStack(item)));
		}
	};

	private record Entries<T>(DeferredRegister<T> handle, List<String> names) {}

	@Override
	@SuppressWarnings("unchecked")
	public <T, I extends T> Supplier<I> register(ResourceKey<? extends Registry<T>> registry, String name, Supplier<? extends I> factory) {
		Entries<T> e = (Entries<T>) REGISTERS.computeIfAbsent(registry, k -> new Entries<T>(DeferredRegister.create(registry, StorageMod.modid), new ArrayList<>()));
		e.names().add(name);
		return e.handle().register(name, factory);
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

	/** Hooks the deferred registers up to the mod event bus. */
	public static void register(IEventBus bus) {
		REGISTERS.values().forEach(e -> {
			e.handle().register(bus);
			addLegacyAliases(bus, e.handle().getRegistryKey(), e.names());
		});
	}

	/**
	 * Worlds saved by an older version name every entry {@code obscuras_storage:<name>} or {@code toms_storage:<name>}: see
	 * {@link LegacyRegistryAliases}. Runs in the RegisterEvent of this registry, while it is unlocked.
	 */
	private static void addLegacyAliases(IEventBus bus, ResourceKey<?> registry, List<String> names) {
		bus.addListener((RegisterEvent e) -> {
			if (e.getRegistryKey().equals(registry))LegacyRegistryAliases.addAliases(e.getForgeRegistry(), names);
		});
	}
}
