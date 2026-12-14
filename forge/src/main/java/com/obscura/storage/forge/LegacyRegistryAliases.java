package com.obscura.storage.forge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.RegistryManager;

import com.obscura.storage.StorageMod;
import com.obscura.storage.migration.LegacyIds;

/**
 * Forge side of the id migration: worlds saved by an older version name every entry of this mod
 * {@code obscuras_storage:<name>} (v5.x) or {@code toms_storage:<name>} (before v5.0.0), the entries are
 * now {@code simple_storage_remastered:<name>} (same path). Forge
 * has no {@code DeferredRegister#addAlias}; two Forge mechanisms cover it:
 *
 * <ol>
 * <li><b>Missing mappings</b> ({@link #onMissingMappings}): a world's level.dat keeps the id map of every
 * Forge registry. Loading it, Forge reports the old names as missing (they are not registered); each one
 * is remapped to the entry of the same path. This keeps the numeric ids of the world, avoids Forge's
 * "missing registry entries" handling, and makes Forge add the old name as an alias of the new one
 * (ForgeRegistry#processMissingEvent).</li>
 * <li><b>Registry aliases</b> ({@link #addAliases}): the same aliases are also added while the entries
 * are registered, so they are in place for data that does not come with a Forge id map (a world from
 * the Fabric build, structure files, config lists, commands) and before any world is loaded.</li>
 * </ol>
 *
 * <p>An alias is resolved by every by-name lookup that goes through ForgeRegistry#getRaw /
 * #getValue / #containsKey, which the vanilla registry wrappers use for {@code get(ResourceLocation)},
 * {@code getOptional} and {@code byNameCodec}: chunk palettes (block states), ItemStack.of (item ids),
 * BlockEntity.loadStatic (block entity ids). It is not resolved by the holder lookups (NamespacedWrapperMixin adds them for this mod's old ids)
 * ({@code getHolder(ResourceKey)}, used by NbtUtils.readBlockState), so painted block states convert
 * their old ids themselves (IPaintable#readBlockState). An alias never hides a registered entry: an id
 * that is registered under the old name wins.
 */
public final class LegacyRegistryAliases {
	private LegacyRegistryAliases() {}

	/**
	 * The aliases of one entry, old id to current id, the same set as NeoForge's: {@code name} in every old namespace,
	 * and every path the 1.20.1 builds registered it under (see {@link LegacyIds#renamedPath}) in the old namespaces
	 * and in the current one.
	 */
	public static Map<ResourceLocation, ResourceLocation> aliases(ResourceKey<?> registry, String name) {
		Map<ResourceLocation, ResourceLocation> map = new LinkedHashMap<>();
		ResourceLocation current = ResourceLocation.fromNamespaceAndPath(StorageMod.modid, name);
		for (String ns : LegacyIds.OLD_NAMESPACES)map.put(LegacyIds.old(ns, name), current);
		for (String old : LegacyIds.renamedFrom(cast(registry), name)) {
			map.put(ResourceLocation.fromNamespaceAndPath(StorageMod.modid, old), current);
			for (String ns : LegacyIds.OLD_NAMESPACES)map.put(LegacyIds.old(ns, old), current);
		}
		return map;
	}

	@SuppressWarnings("unchecked")
	private static ResourceKey<? extends Registry<?>> cast(ResourceKey<?> registry) {
		return (ResourceKey<? extends Registry<?>>) registry;
	}

	/**
	 * Adds the {@link #aliases} of every name to {@code registry}.
	 * Called from the RegisterEvent of the registry, while it is still unlocked.
	 *
	 * @param registry the Forge registry of the event, {@code null} for a vanilla only registry (no aliases there)
	 * @return the number of aliases added
	 */
	public static int addAliases(@Nullable IForgeRegistry<?> registry, Collection<String> names) {
		if (!(registry instanceof ForgeRegistry<?> reg))return 0;
		int n = 0;
		for (String name : names) {
			Map<ResourceLocation, ResourceLocation> map = aliases(reg.getRegistryKey(), name);
			map.forEach(reg::addAlias);
			n += map.size();
		}
		return n;
	}

	/**
	 * The current id of an id of an older version: a path in an old namespace, or a renamed 1.20.1 path in the current
	 * one. {@code null} for any other id.
	 */
	public static @Nullable ResourceLocation currentId(ResourceKey<?> registry, ResourceLocation oldId) {
		boolean own = StorageMod.modid.equals(oldId.getNamespace());
		if (!own && !LegacyIds.isOld(oldId))return null;
		String renamed = LegacyIds.renamedPath(cast(registry), oldId.getPath());
		if (own && renamed == null)return null;
		return ResourceLocation.fromNamespaceAndPath(StorageMod.modid, renamed != null ? renamed : oldId.getPath());
	}

	/** The entry an old id is remapped to: the registered entry of its {@link #currentId}, or {@code null}. */
	public static <T> @Nullable T remapTarget(@Nullable IForgeRegistry<T> active, ResourceLocation oldId) {
		if (active == null)return null;
		ResourceLocation current = currentId(active.getRegistryKey(), oldId);
		// getKeys: only real entries, no aliases
		if (current == null || !active.getKeys().contains(current))return null;
		return active.getValue(current);
	}

	/** Forge bus, fired while a world's registry id map is loaded, once per registry that has missing ids. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void onMissingMappings(MissingMappingsEvent event) {
		int n = remap(event, (ResourceKey) event.getKey());
		if (n > 0)StorageMod.LOGGER.info("Remapped {} ids of an older version in {} to {}", n, event.getKey().location(), StorageMod.modid);
	}

	/** @return the number of remapped ids */
	public static <T> int remap(MissingMappingsEvent event, ResourceKey<? extends Registry<T>> key) {
		// The event's own registry is the staging copy being loaded, the entries live in the active one
		ForgeRegistry<T> active = RegistryManager.ACTIVE.getRegistry(key);
		int n = 0;
		List<String> namespaces = new ArrayList<>(LegacyIds.OLD_NAMESPACES);
		namespaces.add(StorageMod.modid);
		for (String ns : namespaces) for (MissingMappingsEvent.Mapping<T> m : event.getMappings(key, ns)) {
			T target = remapTarget(active, m.getKey());
			if (target == null) {
				StorageMod.LOGGER.warn("No entry for the old id {} in {}", m.getKey(), key.location());
				continue;
			}
			m.remap(target);
			n++;
		}
		return n;
	}
}
