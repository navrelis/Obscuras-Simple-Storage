package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestHelpers.*;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlParser;

import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.common.ModConfigSpec;

import com.obscura.storage.Config;
import com.obscura.storage.StorageMod;
import com.obscura.storage.neoforge.NeoForgeConfig;

/** Config files in the format the jar before the common Config wrote, every option off its default. */
public class ConfigFileGameTests {

	private static CommentedConfig file(GameTestHelper h, ModConfigSpec spec, String type) {
		try (InputStream in = ConfigFileGameTests.class.getResourceAsStream("/old-config/simple_storage_remastered-" + type + ".toml")) {
			CommentedConfig c = new TomlParser().parse(in);
			// The old client file lacks darkMode, which gets added with its default; nothing else may change
			if (type.equals("client")) c.set("darkMode", false);
			List<String> changed = new ArrayList<>();
			spec.correct(CommentedConfig.copy(c), (action, path, was, now) -> {
				if (!path.equals(List.of("darkMode")))changed.add(action + " " + path);
			});
			assertValueEqual(h, changed, List.of(), "changes to the old " + type + " file");
			return c;
		} catch (Exception e) {
			throw new IllegalStateException(type, e);
		}
	}

	@GameTest(template = GameTestUtil.EMPTY_STRUCTURE)
	public static void oldConfigFilesAreRead(GameTestHelper h) {
		CommentedConfig server = file(h, NeoForgeConfig.serverSpec, "server");
		CommentedConfig common = file(h, NeoForgeConfig.commonSpec, "common");
		CommentedConfig client = file(h, NeoForgeConfig.clientSpec, "client");
		Config c = new Config();
		NeoForgeConfig.readServer(c, v -> server.get(v.getPath()));
		NeoForgeConfig.readCommon(c, v -> common.get(v.getPath()));
		NeoForgeConfig.readClient(c, v -> client.get(v.getPath()));
		assertValueEqual(h, List.of(c.classicGui, c.onlyTrims, c.runMultithreaded), List.of(true, true, false), "flags");
		assertValueEqual(h, List.of(c.invConnectorScanRange, c.wirelessRange, c.invConnectorMaxCables, c.advWirelessRange, c.basicHopperCooldown, c.filterBlockCooldown),
				List.of(24, 48, 4096, 300, 12, 14), "ranges");
		assertValueEqual(h, List.of(c.wirelessTermBeaconLvl, c.wirelessTermBeaconLvlCrossDim, c.invLinkBeaconLvl, c.invLinkBeaconRange,
				c.invLinkBeaconLvlSameDim, c.invLinkBeaconLvlCrossDim), List.of(2, 4, -1, 512, 2, 4), "beacons");
		assertValueEqual(h, c.getBlockedBlockIds(), List.of("minecraft:barrel"), "blockedBlocks");
		assertValueEqual(h, c.getBlockedMods(), List.of("create"), "blockedMods");
		assertValueEqual(h, c.getNotStorageBlockIds(), List.of("minecraft:dropper"), "notStorageBlocks");
		assertValueEqual(h, List.of(c.buildersReachEnabled, c.restockEnabled, c.itemLocatorEnabled, c.frameLabelsEnabled), List.of(false, false, false, false), "features");
		assertValueEqual(h, List.of(c.doctorMaxInventories, c.doctorWarnInventories, c.tidyMovesPerTick, c.tidyMaxSeconds, c.tidyCooldownSeconds),
				List.of(77, 88, 3, 45, 9), "doctor and tidy numbers");
		assertValueEqual(h, c.doctorWarnMs, 2.5, "doctorWarnMs");
		assertValueEqual(h, List.of(c.tidyEnabled, c.tidyOpsOnly, c.tidyIncludeDocks), List.of(false, true, true), "tidy flags");
		h.succeed();
	}
}
