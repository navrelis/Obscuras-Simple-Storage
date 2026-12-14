package com.obscura.storage.forge.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.forge.LegacyRegistryAliases;
import com.obscura.storage.platform.services.IRegistryHelper;

public class ForgeRegistryHelper implements IRegistryHelper {
	/** One per registry, created on the first entry, with every name registered there for the old-id aliases. */
	private static final Map<ResourceKey<?>, Entries<?>> REGISTERS = new LinkedHashMap<>();

	private static final DeferredRegister<CreativeModeTab> TAB = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, StorageMod.modid);

	private static List<Item> tabItems = new ArrayList<>();

	public static final RegistryObject<CreativeModeTab> STORAGE_MOD_TAB = TAB.register("tab", () -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup.simple_storage_remastered.tab"))
			.icon(() -> new ItemStack(Content.terminal.get()))
			.displayItems((p, out) -> tabItems.forEach(out::accept))
			.build());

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
		return register(Registries.BLOCK_ENTITY_TYPE, name, () -> new BlockEntityType<B>(factory::create, Set.of(blocks.get())));
	}

	@Override
	public <I extends Item> I addItemToTab(I item) {
		tabItems.add(item);
		return item;
	}

	/** Hooks the deferred registers up to the mod event bus. */
	public static void register(BusGroup bus) {
		REGISTERS.values().forEach(e -> {
			e.handle().register(bus);
			addLegacyAliases(bus, e.handle().getRegistryKey(), e.names());
		});
		TAB.register(bus);
		// The creative tab id of versions before v5.0.0 (no-op while the tab registry is vanilla only)
		addLegacyAliases(bus, Registries.CREATIVE_MODE_TAB, List.of("tab"));
	}

	/**
	 * Worlds saved by an older version name every entry {@code obscuras_storage:<name>} or {@code toms_storage:<name>}: see
	 * {@link LegacyRegistryAliases}. Runs in the RegisterEvent of this registry, while it is unlocked.
	 */
	private static void addLegacyAliases(BusGroup bus, ResourceKey<?> registry, List<String> names) {
		RegisterEvent.getBus(bus).addListener((RegisterEvent e) -> {
			if (e.getRegistryKey().equals(registry))LegacyRegistryAliases.addAliases(e.getForgeRegistry(), names);
		});
	}
}
