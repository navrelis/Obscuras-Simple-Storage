package com.obscura.storage.gametest;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.ConfigSpec;
import com.electronwill.nightconfig.toml.TomlParser;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.gametest.GameTestHolder;

import com.obscura.storage.Config;
import com.obscura.storage.StorageMod;
import com.obscura.storage.forge.ForgeConfig;

/** Config files in the format the jar before the common Config wrote, every option off its default. */
@GameTestHolder(namespace = StorageMod.modid)
public class ConfigFileGameTests {

	private static CommentedConfig file(GameTestHelper h, ForgeConfigSpec spec, String type) {
		try (InputStream in = ConfigFileGameTests.class.getResourceAsStream("/old-config/simple_storage_remastered-" + type + ".toml")) {
			CommentedConfig c = new TomlParser().parse(in);
			// The old client file lacks darkMode; the loaded config gets it with its default
			if (type.equals("client")) c.set("darkMode", false);
			// Not isCorrect: Forge also counts comments there, and the released Forge jar had other options (multiblockInv,
			// no importantInfo). No value of the file may be replaced; every option read is checked below
			List<String> replaced = new ArrayList<>();
			spec.correct(CommentedConfig.copy(c), (action, path, was, now) -> {
				if (action == ConfigSpec.CorrectionAction.REPLACE)replaced.add(path + " " + was);
			});
			h.assertValueEqual(replaced, List.of(), "values the spec would replace in the old " + type + " file");
			return c;
		} catch (Exception e) {
			throw new IllegalStateException(type, e);
		}
	}

	@GameTest(template = GameTestUtil.EMPTY_STRUCTURE)
	public static void oldConfigFilesAreRead(GameTestHelper h) {
		CommentedConfig server = file(h, ForgeConfig.serverSpec, "server");
		CommentedConfig common = file(h, ForgeConfig.commonSpec, "common");
		CommentedConfig client = file(h, ForgeConfig.clientSpec, "client");
		Config c = new Config();
		ForgeConfig.readServer(c, v -> server.get(v.getPath()));
		ForgeConfig.readCommon(c, v -> common.get(v.getPath()));
		ForgeConfig.readClient(c, v -> client.get(v.getPath()));
		h.assertValueEqual(List.of(c.classicGui, c.onlyTrims, c.runMultithreaded), List.of(true, true, false), "flags");
		h.assertValueEqual(List.of(c.invConnectorScanRange, c.wirelessRange, c.invConnectorMaxCables, c.advWirelessRange, c.basicHopperCooldown, c.filterBlockCooldown),
				List.of(24, 48, 4096, 300, 12, 14), "ranges");
		h.assertValueEqual(List.of(c.wirelessTermBeaconLvl, c.wirelessTermBeaconLvlCrossDim, c.invLinkBeaconLvl, c.invLinkBeaconRange,
				c.invLinkBeaconLvlSameDim, c.invLinkBeaconLvlCrossDim), List.of(2, 4, -1, 512, 2, 4), "beacons");
		h.assertValueEqual(c.getBlockedBlockIds(), List.of("minecraft:barrel"), "blockedBlocks");
		h.assertValueEqual(c.getBlockedMods(), List.of("create"), "blockedMods");
		h.assertValueEqual(c.getNotStorageBlockIds(), List.of("minecraft:dropper"), "notStorageBlocks");
		h.assertValueEqual(List.of(c.buildersReachEnabled, c.restockEnabled, c.itemLocatorEnabled, c.frameLabelsEnabled), List.of(false, false, false, false), "features");
		h.assertValueEqual(List.of(c.doctorMaxInventories, c.doctorWarnInventories, c.tidyMovesPerTick, c.tidyMaxSeconds, c.tidyCooldownSeconds),
				List.of(77, 88, 3, 45, 9), "doctor and tidy numbers");
		h.assertValueEqual(c.doctorWarnMs, 2.5, "doctorWarnMs");
		h.assertValueEqual(List.of(c.tidyEnabled, c.tidyOpsOnly, c.tidyIncludeDocks), List.of(false, true, true), "tidy flags");
		h.succeed();
	}
}
