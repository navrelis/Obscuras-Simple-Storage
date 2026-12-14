package com.obscura.storage.neoforge.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.migration.LegacyIds;
import com.obscura.storage.neoforge.BlockFilterAttachment;
import com.obscura.storage.platform.services.IRegistryHelper;

public class NeoForgeRegistryHelper implements IRegistryHelper {
	/** One per registry, created on the first entry. */
	private static final Map<ResourceKey<?>, DeferredRegister<?>> REGISTERS = new LinkedHashMap<>();

	public static final DeferredRegister<CreativeModeTab> TAB = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, StorageMod.modid);
	public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, StorageMod.modid);

	private static List<Item> tabItems = new ArrayList<>();
	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> STORAGE_MOD_TAB = TAB.register("tab", () ->
	CreativeModeTab.builder()
	.title(Component.translatable("itemGroup.simple_storage_remastered.tab"))
	.icon(() -> new ItemStack(Content.terminal.get()))
	.displayItems((p, out) -> {
		tabItems.forEach(out::accept);
	})
	.build()
			);

	/** Same id as the Fabric build's Cardinal Components key, see {@code FabricDataCompat}. */
	public static final Supplier<AttachmentType<BlockFilterAttachment>> BLOCK_FILTER = ATTACHMENT_TYPES.register(
			LegacyIds.BLOCK_FILTER_PATH, () -> AttachmentType.serializable(BlockFilterAttachment::new).build());

	static {
		// Old worlds: attachments saved as toms_storage:block_filter (also on vanilla block entities,
		// through the chunk NBT) and the creative tab, see #addLegacyAlias.
		addLegacyAlias(ATTACHMENT_TYPES, LegacyIds.BLOCK_FILTER_PATH);
		addLegacyAlias(TAB, "tab");
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T, I extends T> Supplier<I> register(ResourceKey<? extends Registry<T>> registry, String name, Supplier<? extends I> factory) {
		DeferredRegister<T> handle = (DeferredRegister<T>) REGISTERS.computeIfAbsent(registry, k -> DeferredRegister.create(registry, StorageMod.modid));
		addLegacyAlias(handle, name);
		return handle.register(name, factory);
	}

	@Override
	public <B extends BlockEntity> Supplier<BlockEntityType<B>> registerBlockEntity(String name, BlockEntityFactory<B> factory, Supplier<Block[]> blocks) {
		return register(Registries.BLOCK_ENTITY_TYPE, name, () -> BlockEntityType.Builder.<B>of(factory::create, blocks.get()).build(null));
	}

	@Override
	public <I extends Item> I addItemToTab(I item) {
		tabItems.add(item);
		return item;
	}

	public static void register(IEventBus bus) {
		REGISTERS.values().forEach(r -> r.register(bus));
		TAB.register(bus);
		ATTACHMENT_TYPES.register(bus);
	}

	/**
	 * Worlds saved by an older version name every entry {@code obscuras_storage:<name>} (v5.x) or
	 * {@code toms_storage:<name>} (before v5.0.0). NeoForge resolves a
	 * registry alias in every by-name lookup (Registry#get, getHolder, the byNameCodec and
	 * holderByNameCodec used for chunk palettes, item stacks, data component patches, block entity ids
	 * and data attachment keys) when the old name itself is not registered, so old worlds load the new
	 * entries. The few entries the 1.20.1 builds registered under another path also get an alias, see
	 * {@link LegacyIds#renamedPath}. Must be called before the registry's RegisterEvent, i.e. during mod
	 * construction.
	 */
	public static void addLegacyAlias(DeferredRegister<?> register, String name) {
		ResourceLocation current = ResourceLocation.fromNamespaceAndPath(register.getNamespace(), name);
		for (String ns : LegacyIds.OLD_NAMESPACES) {
			register.addAlias(LegacyIds.old(ns, name), current);
		}
		// Entries the 1.20.1 builds registered under another path (inventory_proxy -> inv_proxy), every namespace
		for (String old : LegacyIds.renamedFrom(register.getRegistryKey(), name)) {
			register.addAlias(ResourceLocation.fromNamespaceAndPath(register.getNamespace(), old), current);
			for (String ns : LegacyIds.OLD_NAMESPACES) {
				register.addAlias(LegacyIds.old(ns, old), current);
			}
		}
	}
}
