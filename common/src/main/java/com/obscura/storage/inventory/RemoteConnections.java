package com.obscura.storage.inventory;

import net.minecraft.resources.Identifier;
import java.lang.ref.WeakReference;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.level.storage.LevelResource;

import com.obscura.storage.compat.opac.OpacCompat;
import com.obscura.storage.components.WorldPos;
import com.obscura.storage.migration.LegacyFiles;
import com.obscura.storage.migration.LegacyIds;

public class RemoteConnections extends SavedData {
	private static final String CONNECTIONS_TAG = "connections";
	public static final String CHANNEL_ID = "id";
	public static final String OWNER_ID = "owner";
	public static final String PUBLIC_TAG = "public";
	/** Since v6.0.0; older saves only have {@link #PUBLIC_TAG}, which is still written for them. */
	public static final String VISIBILITY_TAG = "visibility";
	public static final String DISPLAY_NAME = "name";
	/** Saved data name, stored as {@code <world>/data/simple_storage_remastered_rc.dat}. */
	public static final String ID = "simple_storage_remastered_rc";
	/** Name an old mod id ({@link LegacyIds#OLD_NAMESPACES}) used, see {@link #migrateLegacyFile}. */
	public static String legacyId(String namespace) {
		return namespace + "_rc";
	}
	private static final SavedDataType<RemoteConnections> TYPE = new SavedDataType<>(
			// Namespace "." keeps the file where the older versions wrote it, directly in <world>/data
			Identifier.fromNamespaceAndPath(".", ID), RemoteConnections::new,
			CompoundTag.CODEC.xmap(RemoteConnections::new, RemoteConnections::save), DataFixTypes.LEVEL);
	public static final String OWNER_NAME = "owner_name";
	private Map<UUID, Channel> connections = new HashMap<>();
	private Map<UUID, Set<UUID>> ownerToChannels = new HashMap<>();

	private RemoteConnections() {
	}

	private RemoteConnections(CompoundTag tag) {
		tag.getListOrEmpty(CONNECTIONS_TAG).compoundStream().forEach(t -> {
			UUID channel = t.read(CHANNEL_ID, UUIDUtil.CODEC).orElseThrow();
			Channel ch = new Channel(t);
			connections.put(channel, ch);
			ownerToChannels.computeIfAbsent(ch.owner, k -> new HashSet<>()).add(channel);
		});
	}

	/** The data storage whose legacy file was already looked for (the running server's overworld). */
	private static volatile WeakReference<SavedDataStorage> checkedStorage = new WeakReference<>(null);

	public static RemoteConnections get(Level world) {
		ServerLevel sw = (ServerLevel) world;
		SavedDataStorage storage = sw.getServer().getDataStorage();
		if (checkedStorage.get() != storage) {
			// Once per world, before the data is first read: the overworld keeps its saved data in <world>/data
			migrateLegacyFile(sw.getServer().getWorldPath(LevelResource.ROOT).resolve("data"));
			checkedStorage = new WeakReference<>(storage);
		}
		return load(storage);
	}

	/** Reads (or creates) the channels kept in {@code storage}. */
	public static RemoteConnections load(SavedDataStorage storage) {
		return storage.computeIfAbsent(TYPE);
	}

	/**
	 * Inventory Link channels saved by v5.x live in {@code obscuras_storage_rc.dat}, before v5.0.0 in
	 * {@code toms_storage_rc.dat}. The file content never changed (UUIDs, names and flags only), so the
	 * newest old file is moved to the new name once.
	 *
	 * @param dataDir the overworld's saved data directory ({@code <world>/data})
	 * @return whether an old file was moved
	 */
	public static boolean migrateLegacyFile(Path dataDir) {
		return LegacyFiles.migrateNewest(dataDir, ns -> legacyId(ns) + ".dat", dataDir.resolve(ID + ".dat"));
	}

	public CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		ListTag list = new ListTag();
		connections.forEach((k, v) -> {
			CompoundTag t = new CompoundTag();
			t.store(CHANNEL_ID, UUIDUtil.CODEC, k);
			v.save(t);
			list.add(t);
		});
		tag.put(CONNECTIONS_TAG, list);
		return tag;
	}

	public static class Channel {
		public Set<WorldPos> connectors = new HashSet<>();
		public UUID owner;
		public String ownerName;
		public ChannelVisibility visibility;
		public String displayName;

		public Channel(UUID owner, String ownerName, ChannelVisibility visibility, String displayName) {
			this.owner = owner;
			this.ownerName = ownerName;
			this.visibility = visibility;
			this.displayName = displayName;
		}

		private Channel(CompoundTag t) {
			this(t.read(OWNER_ID, UUIDUtil.CODEC).orElseThrow(), t.getStringOr(OWNER_NAME, ""), readVisibility(t), t.getStringOr(DISPLAY_NAME, ""));
		}

		/** Saves before v6.0.0 only have the public flag: true is public, false private. */
		static ChannelVisibility readVisibility(CompoundTag t) {
			if (t.get(VISIBILITY_TAG) instanceof ByteTag b)return ChannelVisibility.byId(b.byteValue());
			return t.getBooleanOr(PUBLIC_TAG, false) ? ChannelVisibility.PUBLIC : ChannelVisibility.PRIVATE;
		}

		public void register(ServerLevel world, BlockPos blockPos) {
			WorldPos pos = new WorldPos(world.dimension(), blockPos);
			connectors.add(pos);
		}

		public Set<IInventoryLink> findOthers(ServerLevel world, BlockPos blockPos, int lvl) {
			WorldPos pos = new WorldPos(world.dimension(), blockPos);
			connectors.add(pos);
			Set<IInventoryLink> found = new HashSet<>();
			Iterator<WorldPos> posItr = connectors.iterator();
			while (posItr.hasNext()) {
				WorldPos dimPos = posItr.next();
				if(!dimPos.equals(pos)) {
					BlockEntity te = dimPos.getBlockEntity(world);
					if(te instanceof IInventoryLink link) {
						if (link.isAccessibleFrom(world, blockPos, lvl))
							found.add(link);
					} else {
						posItr.remove();
					}
				}
			}
			return found;
		}

		public void save(CompoundTag t) {
			t.store(OWNER_ID, UUIDUtil.CODEC, owner);
			t.putByte(VISIBILITY_TAG, (byte) visibility.ordinal());
			// Read by older versions: a party channel stays closed there
			t.putBoolean(PUBLIC_TAG, visibility == ChannelVisibility.PUBLIC);
			t.putString(DISPLAY_NAME, displayName);
			t.putString(OWNER_NAME, ownerName);
		}

		public boolean canAccess(Player player) {
			return canAccess(player.level().getServer(), player.getUUID());
		}

		/** Whether the player may see and use this channel, see {@link ChannelVisibility#allows}. */
		public boolean canAccess(MinecraftServer server, UUID player) {
			return visibility.allows(owner, player, (a, b) -> OpacCompat.sameParty(server, a, b));
		}
	}

	public Channel getChannel(UUID connection) {
		return connections.get(connection);
	}

	public UUID makeChannel(String name, ChannelVisibility visibility, Player owner) {
		UUID playerId = owner.getGameProfile().id();
		Set<UUID> owned = ownerToChannels.getOrDefault(playerId, Set.of());
		if (owned.size() >= 20) return null;
		UUID id = UUID.randomUUID();
		// Strip control, format and lone-surrogate characters. NOT \p{Z}: that would remove the
		// ordinary spaces out of legitimate channel names.
		name = name.replaceAll("[\\p{Cc}\\p{Cf}\\p{Cs}]", "").trim();
		// Blankness is tested on a separator-stripped copy, not on `name` itself: String.isBlank()
		// follows Character.isWhitespace, which deliberately excludes U+00A0, so a name made only of
		// non-breaking spaces would otherwise pass and render as an empty channel label.
		if(name.replaceAll("\\p{Z}", "").isBlank() || name.length() > 50)name = "Channel " + System.currentTimeMillis();
		connections.put(id, new Channel(owner.getGameProfile().id(), owner.getGameProfile().name(), visibility, name));
		ownerToChannels.computeIfAbsent(playerId, k -> new HashSet<>()).add(id);
		setDirty();
		return id;
	}

	public void removeChannel(UUID id, UUID player) {
		Channel c = connections.get(id);
		if(c != null && c.owner.equals(player)) {
			connections.remove(id);
			Set<UUID> owned = ownerToChannels.get(c.owner);
			if (owned != null) {
				owned.remove(id);
				if (owned.isEmpty()) ownerToChannels.remove(c.owner);
			}
			setDirty();
		}
	}

	public void editChannel(UUID id, ChannelVisibility visibility, UUID player) {
		Channel c = connections.get(id);
		if(c != null && c.owner.equals(player)) {
			c.visibility = visibility;
			setDirty();
		}
	}

	public void invalidateCache(UUID id) {
		Channel c = connections.get(id);
		if(c != null) {
			c.connectors.clear();
		}
	}

	public Stream<Entry<UUID, Channel>> streamChannels(Player player) {
		return connections.entrySet().stream().filter(c -> c.getValue().canAccess(player));
	}
}
