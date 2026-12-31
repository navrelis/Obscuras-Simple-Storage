package com.obscura.storage;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import com.obscura.storage.platform.services.IConfigHelper;

/**
 * The options, with their defaults and limits. The loader owns the config files (see {@link IConfigHelper}):
 * {@code FabricConfig} and {@code NeoForgeConfig} declare the same field names.
 */
public class Config {
	private static volatile Config current = new Config();

	/** Client option: the classic grey GUI art instead of the own oak art (read once on first use, restart to apply). */
	public boolean classicGui = false;
	/** Client option: dark GUI textures from the built-in pack. */
	public boolean darkMode = false;
	public boolean onlyTrims = false, runMultithreaded = true;
	public int invConnectorScanRange = 16;
	public int wirelessRange = 32;
	public int invConnectorMaxCables = 2048;
	public List<String> multiblockInv = new ArrayList<>();
	public int advWirelessRange = 128;
	public int basicHopperCooldown = 8;
	/** Ejector, Disposal and Exporter: ticks between two operations. */
	public int filterBlockCooldown = 8;
	public int wirelessTermBeaconLvl = 1, wirelessTermBeaconLvlCrossDim = 3;
	public int invLinkBeaconLvl = 0, invLinkBeaconRange = 4096, invLinkBeaconLvlSameDim = 1, invLinkBeaconLvlCrossDim = 3;
	public List<String> blockedBlocks = new ArrayList<>(Arrays.asList("create:belt"));
	public List<String> blockedMods = new ArrayList<>();
	/** Machines the Inventory Connector never treats as storage, on top of the block tag #simple_storage_remastered:not_storage. */
	public List<String> notStorageBlocks = new ArrayList<>();
	/** Pick-block (middle click) pulls a block missing from the inventory out of storage through a carried wireless terminal. */
	public boolean buildersReachEnabled = true;
	/** The Advanced Wireless Terminal's Restock toggle keeps the held block stack topped up from storage. */
	public boolean restockEnabled = true;
	/** Alt + click in a terminal highlights the inventories that hold an item; the Highlight Connected Inventories button and key outline a whole network. */
	public boolean itemLocatorEnabled = true;
	/** Frame Labels: a glow item frame holding an item on a network inventory makes the network insert only that item there, and fill it first. */
	public boolean frameLabelsEnabled = true;
	/** The terminals show four armor slots and an accessory button in a column left of the buttons. */
	public boolean armorSlotsEnabled = true;
	/** Network Doctor: at most this many inventories per network, the rest is skipped ("over cap"). 0 = no cap. */
	public int doctorMaxInventories = 0;
	/** Network Doctor: log a warning when a network averages at least this many ms per tick. 0 = off. */
	public double doctorWarnMs = 5.0;
	/** Network Doctor: log a warning when a network has more inventories than this. 0 = off. */
	public int doctorWarnInventories = 0;
	/** Tidy: the terminal button that merges partial stacks and moves stray items into their home inventory. */
	public boolean tidyEnabled = true;
	/** Tidy: stack moves per tick and network. */
	public int tidyMovesPerTick = 8;
	/** Tidy: a run stops after this many seconds (planning included); the moves made stay. */
	public int tidyMaxSeconds = 30;
	/** Tidy: seconds after a run before the network can be tidied again. */
	public int tidyCooldownSeconds = 30;
	/** Tidy: only operators (permission level 2) may use the button. */
	public boolean tidyOpsOnly = false;
	/** Tidy: also rearrange the contents of shulker boxes in Shulker Docks. */
	public boolean tidyIncludeDocks = false;

	// Resolved lazily: a config may load while other mods are still registering their blocks
	private transient volatile Set<Block> resolvedMultiblock;
	private transient volatile Set<Block> resolvedBlocked;
	private transient volatile Set<Block> resolvedNotStorage;

	/** The options in effect: the defaults until the loader fills or replaces them, on a client the server's copy once joined. */
	public static Config get() {
		return current;
	}

	public static void use(Config config) {
		current = config;
	}

	/** A new config with this game's own config files, which {@link #get()} need not be. */
	public static Config load() {
		Config c = new Config();
		IConfigHelper.INSTANCE.fill(c);
		return c;
	}

	/** A config with every option at its default, for the Network Doctor's config listing. */
	public static Config defaults() {
		return new Config();
	}

	/** The local classicGui option: {@link #get()} is the server's copy once a world is joined. */
	public static boolean classicGui() {
		return load().classicGui;
	}

	/** The local darkMode option, like {@link #classicGui()}. */
	public static boolean darkMode() {
		return load().darkMode;
	}

	/** Brings every number into its range. */
	public void clamp() {
		invConnectorScanRange = clamp("invConnectorScanRange", invConnectorScanRange, 1, 64);
		wirelessRange = clamp("wirelessRange", wirelessRange, 4, 256);
		invConnectorMaxCables = clamp("invConnectorMaxCables", invConnectorMaxCables, 1, 16384);
		advWirelessRange = clamp("advWirelessRange", advWirelessRange, 16, 1024);
		basicHopperCooldown = clamp("basicHopperCooldown", basicHopperCooldown, 1, 200);
		filterBlockCooldown = clamp("filterBlockCooldown", filterBlockCooldown, 1, 200);
		wirelessTermBeaconLvl = clamp("wirelessTermBeaconLvl", wirelessTermBeaconLvl, -1, 4);
		wirelessTermBeaconLvlCrossDim = clamp("wirelessTermBeaconLvlCrossDim", wirelessTermBeaconLvlCrossDim, -1, 4);
		invLinkBeaconLvl = clamp("invLinkBeaconLvl", invLinkBeaconLvl, -1, 4);
		invLinkBeaconRange = clamp("invLinkBeaconRange", invLinkBeaconRange, 1, 65536);
		invLinkBeaconLvlSameDim = clamp("invLinkBeaconLvlSameDim", invLinkBeaconLvlSameDim, -1, 4);
		invLinkBeaconLvlCrossDim = clamp("invLinkBeaconLvlCrossDim", invLinkBeaconLvlCrossDim, -1, 4);
		doctorMaxInventories = clamp("doctorMaxInventories", doctorMaxInventories, 0, 1000000);
		doctorWarnMs = Double.isNaN(doctorWarnMs) ? 5.0 : Math.min(1000.0, Math.max(0.0, doctorWarnMs));
		doctorWarnInventories = clamp("doctorWarnInventories", doctorWarnInventories, 0, 1000000);
		tidyMovesPerTick = clamp("tidyMovesPerTick", tidyMovesPerTick, 1, 64);
		tidyMaxSeconds = clamp("tidyMaxSeconds", tidyMaxSeconds, 5, 600);
		tidyCooldownSeconds = clamp("tidyCooldownSeconds", tidyCooldownSeconds, 0, 3600);
	}

	private static int clamp(String name, int value, int min, int max) {
		int r = Mth.clamp(value, min, max);
		if(r != value)StorageMod.LOGGER.warn("{} out of bounds ({} ~ {}), using {}", name, min, max, r);
		return r;
	}


	/** Drops the resolved block lists, e.g. when a server starts (other mods' blocks are registered by then). */
	public void invalidateBlockedBlocks() {
		resolvedMultiblock = null;
		resolvedBlocked = null;
		resolvedNotStorage = null;
	}

	/** The configured multiblock inventories (multiblockInv) of the options in effect. */
	public static Set<Block> getMultiblockInvs() {
		Config c = get();
		Set<Block> result = c.resolvedMultiblock;
		if (result == null) {
			result = resolve(c.multiblockInv);
			c.resolvedMultiblock = result;
		}
		return result;
	}

	public Set<Block> getBlockedBlocks() {
		Set<Block> result = resolvedBlocked;
		if (result == null) {
			result = resolve(blockedBlocks);
			resolvedBlocked = result;
		}
		return result;
	}

	public Set<Block> getNotStorageBlocks() {
		Set<Block> result = resolvedNotStorage;
		if (result == null) {
			result = resolve(notStorageBlocks);
			resolvedNotStorage = result;
		}
		return result;
	}

	private static Set<Block> resolve(List<String> ids) {
		return Set.copyOf(ids.stream().map(ResourceLocation::tryParse).filter(e -> e != null).
				map(id -> BuiltInRegistries.BLOCK.get(id)).filter(e -> e != null && e != Blocks.AIR).collect(Collectors.toSet()));
	}

	/** The notStorageBlocks option as written (block ids), see {@link #getNotStorageBlocks()} for the resolved blocks. */
	public List<String> getNotStorageBlockIds() {
		return notStorageBlocks;
	}

	public List<String> getBlockedMods() {
		return blockedMods;
	}

	/** The blockedBlocks option as written (block ids), see {@link #getBlockedBlocks()} for the resolved blocks. */
	public List<String> getBlockedBlockIds() {
		return blockedBlocks;
	}
}
