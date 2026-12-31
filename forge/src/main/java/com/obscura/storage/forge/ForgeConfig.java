package com.obscura.storage.forge;

import com.obscura.storage.StorageMod;
import com.obscura.storage.Config;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.commons.lang3.tuple.Pair;


import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;

import com.electronwill.nightconfig.core.file.FileConfig;

/**
 * The Forge config files behind the common {@link Config}. The values live in two Forge config files:
 * {@code simple_storage_remastered-server.toml} (per world, synced to clients, so the client knows the wireless
 * range and the feature switches) and {@code simple_storage_remastered-common.toml} (the block lists). The TOML keys
 * never changed, so older config files keep working: {@link LegacyConfigFiles} moves files written under
 * the old mod id to the new names, and {@link #migrate} moves values that still equal an old default to the
 * new default.
 */
public class ForgeConfig extends Config {
	/** Version the config is migrated to by {@link #migrate()}. */
	public static final int CURRENT_VERSION = 2;

	/** 0 = config file written before versioning existed (the key was missing), raised by {@link #migrate()}. */
	public int configVersion = 0;
	/**
	 * Moves a config written by an older version (before v4.0.0, or without a configVersion) to the current
	 * defaults. A value is only replaced when it still equals the old default, so values the owner changed
	 * are kept. Idempotent.
	 *
	 * @return whether something changed
	 */
	public boolean migrate() {
		if (configVersion >= CURRENT_VERSION)return false;
		if (wirelessRange == 16)wirelessRange = 32;
		if (advWirelessRange == 64)advWirelessRange = 128;
		if (wirelessTermBeaconLvlCrossDim == 4)wirelessTermBeaconLvlCrossDim = 3;
		if (invLinkBeaconLvl == 1)invLinkBeaconLvl = 0;
		if (invLinkBeaconLvlCrossDim == 2)invLinkBeaconLvlCrossDim = 3;
		configVersion = CURRENT_VERSION;
		return true;
	}

	public static class Server {
		public final IntValue configVersion;
		public final BooleanValue onlyTrims;
		public final ConfigValue<Integer> invConnectorScanRange;
		public final ConfigValue<Integer> wirelessRange;
		public final ConfigValue<Integer> invConnectorMaxCables;
		public final ConfigValue<Integer> advWirelessRange;
		public final ConfigValue<Integer> basicHopperCooldown;
		public final ConfigValue<Integer> filterBlockCooldown;
		public final ConfigValue<Integer> wirelessTermBeaconLvl, wirelessTermBeaconLvlCrossDim;
		public final ConfigValue<Integer> invLinkBeaconLvl, invLinkBeaconRange, invLinkBeaconLvlSameDim, invLinkBeaconLvlCrossDim;
		public final BooleanValue buildersReachEnabled, restockEnabled, itemLocatorEnabled, frameLabelsEnabled, armorSlotsEnabled;
		public final ConfigValue<Integer> doctorMaxInventories, doctorWarnInventories;
		public final DoubleValue doctorWarnMs;
		public final BooleanValue tidyEnabled, tidyOpsOnly, tidyIncludeDocks;
		public final ConfigValue<Integer> tidyMovesPerTick, tidyMaxSeconds, tidyCooldownSeconds;

		/**
		 * An int option whose out of range values are reset to the default, like the Fabric config does
		 * (defineInRange would clamp them to the nearest bound instead).
		 */
		private static ConfigValue<Integer> ranged(ForgeConfigSpec.Builder b, String key, int def, int min, int max, String... comment) {
			String[] c = Arrays.copyOf(comment, comment.length + 1);
			c[comment.length] = "Range: " + min + " ~ " + (max == Integer.MAX_VALUE ? "2147483647" : max) + " (a value out of range is reset to the default, " + def + ")";
			return b.comment(c).define(key, def, o -> o instanceof Integer i && i >= min && i <= max);
		}

		private Server(ForgeConfigSpec.Builder builder) {
			configVersion = builder.comment("Config format version, used to move settings of older versions to new defaults. Do not change.").
					defineInRange("configVersion", 0, 0, Integer.MAX_VALUE);

			// The TOML keys of the options never change, so older config files keep their values
			invConnectorScanRange = ranged(builder, "inventoryConnectorRange", 16, 1, 64, "Inventory Connector Range");

			onlyTrims = builder.comment("Only Allow Trims to Connect Inventories").
					define("onlyTrimsConnect", false);

			invConnectorMaxCables = ranged(builder, "invCableConnectorMaxScanSize", 2048, 1, 16384, "Inventory Cable Connector Maximum number of cables");

			wirelessRange = ranged(builder, "wirelessReach", 32, 4, 256, "Wireless terminal reach");

			advWirelessRange = ranged(builder, "advWirelessRange", 128, 16, 1024, "Advanced wireless terminal range");

			basicHopperCooldown = ranged(builder, "basicHopperCooldown", 8, 1, 200, "Ticks between two items moved by a Basic Inventory Hopper in Normal mode");

			filterBlockCooldown = ranged(builder, "filterBlockCooldown", 8, 1, 200, "Ticks between two operations of an Ejector, Disposal or Exporter",
					"An Ejector in Pulse mode drops on every redstone pulse instead");

			wirelessTermBeaconLvl = ranged(builder, "wirelessTermBeaconLvl", 1, -1, 4, "Adv Wireless terminal required beacon level for infinite range",
					"Value of 0 only requires a single beacon block nearby",
					"Value of -1 disables this feature entirely");

			wirelessTermBeaconLvlCrossDim = ranged(builder, "wirelessTermBeaconLvlDim", 3, -1, 4, "Adv Wireless terminal required beacon level for cross dimensional access",
					"Value of 0 only requires a single beacon block nearby",
					"Value of -1 disables this feature entirely");

			invLinkBeaconLvl = ranged(builder, "invLinkBeaconLvl", 0, -1, 4, "Inventory Link: beacon level a connector needs to link",
					"Value of 0 links without a beacon (within invLinkBeaconRange)",
					"Value of -1 disables inventory linking entirely");

			invLinkBeaconRange = ranged(builder, "invLinkBeaconRange", 4096, 1, 65536, "Inventory Link: range in blocks in the same dimension");

			invLinkBeaconLvlSameDim = ranged(builder, "invLinkBeaconLvlSameDim", 1, -1, 4, "Inventory Link: beacon level for unlimited range in the same dimension",
					"Value of -1 disables this feature entirely");

			invLinkBeaconLvlCrossDim = ranged(builder, "invLinkBeaconLvlDim", 3, -1, 4, "Inventory Link: beacon level for cross dimensional access",
					"Value of -1 disables this feature entirely");

			buildersReachEnabled = builder.comment("Builder's Reach: pick block pulls a block missing from the inventory out of storage through a carried wireless terminal").
					define("buildersReachEnabled", true);

			restockEnabled = builder.comment("Advanced Wireless Terminal Restock toggle: keeps the held block stack topped up from storage").
					define("restockEnabled", true);

			itemLocatorEnabled = builder.comment("Item Locator: Alt + click in a terminal highlights the inventories that hold an item. The Highlight Connected Inventories button and key outline a whole network").
					define("itemLocatorEnabled", true);

			frameLabelsEnabled = builder.comment("Frame Labels: a glow item frame holding an item on a network inventory makes the network insert only that item there, and fill it first").
					define("frameLabelsEnabled", true);

			armorSlotsEnabled = builder.comment("Armor slots: the terminals show four armor slots and an accessory button in a column left of the buttons").
					translation("text.autoconfig.simple_storage_remastered.option.armorSlotsEnabled").
					define("armorSlotsEnabled", true);

			doctorMaxInventories = ranged(builder, "doctorMaxInventories", 0, 0, 1000000, "Network Doctor: at most this many inventories per storage network, the rest is skipped (listed as \"over cap\" by /simple_storage_remastered doctor at)",
					"Value of 0 means no cap");

			doctorWarnMs = builder.comment("Network Doctor: log a warning (at most once per network every 10 minutes) when a storage network averages at least this many milliseconds per tick",
					"Value of 0 disables the warning").
					defineInRange("doctorWarnMs", 5.0, 0.0, 1000.0);

			doctorWarnInventories = ranged(builder, "doctorWarnInventories", 0, 0, 1000000, "Network Doctor: log a warning (at most once per network every 10 minutes) when a storage network has more inventories than this",
					"Value of 0 disables the warning");

			tidyEnabled = builder.comment("Tidy: the terminal button that merges partial stacks and moves stray items into their home inventory").
					define("tidyEnabled", true);

			tidyMovesPerTick = ranged(builder, "tidyMovesPerTick", 8, 1, 64, "Tidy: stack moves per tick and network");

			tidyMaxSeconds = ranged(builder, "tidyMaxSeconds", 30, 5, 600, "Tidy: a run stops after this many seconds (planning included), the moves made stay");

			tidyCooldownSeconds = ranged(builder, "tidyCooldownSeconds", 30, 0, 3600, "Tidy: seconds after a run before the same network can be tidied again");

			tidyOpsOnly = builder.comment("Tidy: only operators (permission level 2) may use the button").
					define("tidyOpsOnly", false);

			tidyIncludeDocks = builder.comment("Tidy: also rearrange the contents of shulker boxes in Shulker Docks").
					define("tidyIncludeDocks", false);
		}
	}

	public static class Common {
		public final ConfigValue<List<? extends String>> multiblockInv;
		public final ConfigValue<List<? extends String>> blockedMods;
		public final ConfigValue<List<? extends String>> blockedBlocks;
		public final ConfigValue<List<? extends String>> notStorageBlocks;

		private Common(ForgeConfigSpec.Builder builder) {
			multiblockInv = builder.comment("List of multiblock inventory blocks",
					"The other settings of Simple Storage Remastered are in simple_storage_remastered-server.toml, a file PER WORLD",
					"('saves/<world name>/serverconfig'). Put a copy into the 'defaultconfigs' folder to use it for new worlds.").
					translation("config.simple_storage_remastered.multiblock_inv").
					defineListAllowEmpty(List.of("multiblockInv"), ArrayList::new, s -> s instanceof String);

			blockedMods = builder.comment("List of mod ids whose blocks are ignored by the inventory connector").
					translation("config.simple_storage_remastered.inv_blocked_mods").
					defineListAllowEmpty(List.of("blockedMods"), ArrayList::new, s -> s instanceof String);

			blockedBlocks = builder.comment("List of block ids ignored by the inventory connector").
					translation("config.simple_storage_remastered.inv_blocked_blocks").
					defineListAllowEmpty(List.of("blockedBlocks"), () -> new ArrayList<>(List.of("create:belt")), s -> s instanceof String);

			notStorageBlocks = builder.comment("List of machine block ids the inventory connector never treats as storage (added to the block tag #simple_storage_remastered:not_storage)").
					translation("config.simple_storage_remastered.inv_not_storage_blocks").
					defineListAllowEmpty(List.of("notStorageBlocks"), ArrayList::new, s -> s instanceof String);
		}
	}

	public static class Client {
		public final BooleanValue classicGui;
		public final BooleanValue darkMode;

		private Client(ForgeConfigSpec.Builder builder) {
			classicGui = builder.comment("Use the classic grey GUI art instead of the oak one. Needs a game restart.").
					translation("text.autoconfig.simple_storage_remastered.option.classicGui").
					define("classicGui", false);
			darkMode = builder.comment("Dark GUIs for the screens of this mod. Reloads the resource packs.").
					translation("text.autoconfig.simple_storage_remastered.option.darkMode").
					define("darkMode", false);
		}
	}

	public static final ForgeConfigSpec clientSpec;
	public static final Client CLIENT;
	static {
		final Pair<Client, ForgeConfigSpec> specPair = new ForgeConfigSpec.Builder().configure(Client::new);
		clientSpec = specPair.getRight();
		CLIENT = specPair.getLeft();
	}

	public static final ForgeConfigSpec commonSpec;
	public static final Common COMMON;
	static {
		final Pair<Common, ForgeConfigSpec> specPair = new ForgeConfigSpec.Builder().configure(Common::new);
		commonSpec = specPair.getRight();
		COMMON = specPair.getLeft();
	}

	public static final ForgeConfigSpec serverSpec;
	public static final Server SERVER;
	static {
		final Pair<Server, ForgeConfigSpec> specPair = new ForgeConfigSpec.Builder().configure(Server::new);
		serverSpec = specPair.getRight();
		SERVER = specPair.getLeft();
	}

	private static List<String> strings(List<? extends String> in) {
		List<String> out = new ArrayList<>();
		for (String s : in) {
			if (s != null && !s.isBlank())out.add(s.trim());
		}
		return out;
	}

	private static void load(ModConfig modConfig) {
		if (modConfig.getSpec() == serverSpec) {
			ForgeConfig file = new ForgeConfig();
			file.readServerValues();
			// Only the owner of the file migrates it; a client gets the server's (already migrated) values
			if (modConfig.getConfigData() instanceof FileConfig && file.migrateServerSpec()) {
				serverSpec.save();
				StorageMod.LOGGER.info("Moved the config {} to the current defaults (version {})", modConfig.getFileName(), file.configVersion);
			}
		}
		fill(Config.get());
	}

	/**
	 * Writes the loaded config files into the common config; a file that is not loaded leaves its options as they
	 * are (the SERVER config only exists with a world).
	 */
	public static void fill(Config target) {
		if (serverSpec.isLoaded())readServer(target);
		if (clientSpec.isLoaded())readClient(target);
		if (commonSpec.isLoaded())readCommon(target);
	}

	public static void readServer(Config t) {
		t.onlyTrims = SERVER.onlyTrims.get();
		t.invConnectorScanRange = SERVER.invConnectorScanRange.get();
		t.wirelessRange = SERVER.wirelessRange.get();
		t.invConnectorMaxCables = SERVER.invConnectorMaxCables.get();
		t.advWirelessRange = SERVER.advWirelessRange.get();
		t.basicHopperCooldown = SERVER.basicHopperCooldown.get();
		t.filterBlockCooldown = SERVER.filterBlockCooldown.get();
		t.wirelessTermBeaconLvl = SERVER.wirelessTermBeaconLvl.get();
		t.wirelessTermBeaconLvlCrossDim = SERVER.wirelessTermBeaconLvlCrossDim.get();
		t.invLinkBeaconLvl = SERVER.invLinkBeaconLvl.get();
		t.invLinkBeaconRange = SERVER.invLinkBeaconRange.get();
		t.invLinkBeaconLvlSameDim = SERVER.invLinkBeaconLvlSameDim.get();
		t.invLinkBeaconLvlCrossDim = SERVER.invLinkBeaconLvlCrossDim.get();
		t.buildersReachEnabled = SERVER.buildersReachEnabled.get();
		t.restockEnabled = SERVER.restockEnabled.get();
		t.itemLocatorEnabled = SERVER.itemLocatorEnabled.get();
		t.frameLabelsEnabled = SERVER.frameLabelsEnabled.get();
		t.armorSlotsEnabled = SERVER.armorSlotsEnabled.get();
		t.doctorMaxInventories = SERVER.doctorMaxInventories.get();
		t.doctorWarnMs = SERVER.doctorWarnMs.get();
		t.doctorWarnInventories = SERVER.doctorWarnInventories.get();
		t.tidyEnabled = SERVER.tidyEnabled.get();
		t.tidyMovesPerTick = SERVER.tidyMovesPerTick.get();
		t.tidyMaxSeconds = SERVER.tidyMaxSeconds.get();
		t.tidyCooldownSeconds = SERVER.tidyCooldownSeconds.get();
		t.tidyOpsOnly = SERVER.tidyOpsOnly.get();
		t.tidyIncludeDocks = SERVER.tidyIncludeDocks.get();
	}

	public static void readClient(Config t) {
		t.classicGui = CLIENT.classicGui.get();
		t.darkMode = CLIENT.darkMode.get();
	}

	public static void readCommon(Config t) {
		t.multiblockInv = strings(COMMON.multiblockInv.get());
		t.blockedMods = strings(COMMON.blockedMods.get());
		t.blockedBlocks = strings(COMMON.blockedBlocks.get());
		t.notStorageBlocks = strings(COMMON.notStorageBlocks.get());
		t.invalidateBlockedBlocks();
	}

	/** Runs {@link #migrate()} and writes the changed values back into the server spec (not saved). */
	public boolean migrateServerSpec() {
		if (!migrate())return false;
		SERVER.wirelessRange.set(wirelessRange);
		SERVER.advWirelessRange.set(advWirelessRange);
		SERVER.wirelessTermBeaconLvlCrossDim.set(wirelessTermBeaconLvlCrossDim);
		SERVER.invLinkBeaconLvl.set(invLinkBeaconLvl);
		SERVER.invLinkBeaconLvlCrossDim.set(invLinkBeaconLvlCrossDim);
		SERVER.configVersion.set(configVersion);
		return true;
	}

	public void readServerValues() {
		configVersion = SERVER.configVersion.get();
		readServer(this);
	}

	public static void onLoad(final ModConfigEvent.Loading event) {
		if (!StorageMod.modid.equals(event.getConfig().getModId()))return;
		load(event.getConfig());
		StorageMod.LOGGER.info("Config loaded: {}", event.getConfig().getFileName());
	}

	public static void onReload(final ModConfigEvent.Reloading event) {
		if (!StorageMod.modid.equals(event.getConfig().getModId()))return;
		load(event.getConfig());
	}
}
