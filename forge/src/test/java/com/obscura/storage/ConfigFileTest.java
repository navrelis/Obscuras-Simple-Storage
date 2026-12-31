package com.obscura.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlParser;

import net.minecraftforge.common.ForgeConfigSpec;

import com.obscura.storage.forge.ForgeConfig;

/** Config files in the format 6.3.0 writes, every option off its default. */
@DisplayName("Config files (Forge)")
public class ConfigFileTest {

	private void load(ForgeConfigSpec spec, String type) throws Exception {
		try (InputStream in = getClass().getResourceAsStream("/old-config/simple_storage_remastered-" + type + ".toml")) {
			CommentedConfig cfg = new TomlParser().parse(in);
			// The old client file lacks darkMode, which gets added; nothing else may change
			if (type.equals("client")) {
				List<String> changed = new ArrayList<>();
				spec.correct(cfg, (action, path, was, now) -> {
					if (!path.equals(List.of("darkMode"))) changed.add(action + " " + path);
				});
				assertEquals(List.of(), changed, "changes to the old client file");
			}
			assertTrue(spec.isCorrect(cfg), "the spec would rewrite the old " + type + " file");
			spec.setConfig(cfg);
		}
	}

	@Test
	@DisplayName("6.3.0 files are read with equal values")
	void oldFilesAreRead() throws Exception {
		load(ForgeConfig.serverSpec, "server");
		load(ForgeConfig.commonSpec, "common");
		load(ForgeConfig.clientSpec, "client");
		Config c = new Config();
		ForgeConfig.fill(c);
		assertEquals(List.of(true, true), List.of(c.classicGui, c.onlyTrims));
		assertEquals(List.of(24, 48, 4096, 300, 12, 14),
				List.of(c.invConnectorScanRange, c.wirelessRange, c.invConnectorMaxCables, c.advWirelessRange, c.basicHopperCooldown, c.filterBlockCooldown));
		assertEquals(List.of(2, 4, -1, 512, 2, 4), List.of(c.wirelessTermBeaconLvl, c.wirelessTermBeaconLvlCrossDim,
				c.invLinkBeaconLvl, c.invLinkBeaconRange, c.invLinkBeaconLvlSameDim, c.invLinkBeaconLvlCrossDim));
		assertEquals(List.of("minecraft:chest"), c.multiblockInv);
		assertEquals(List.of("minecraft:barrel"), c.getBlockedBlockIds());
		assertEquals(List.of("create"), c.getBlockedMods());
		assertEquals(List.of("minecraft:dropper"), c.getNotStorageBlockIds());
		assertEquals(List.of(false, false, false, false), List.of(c.buildersReachEnabled, c.restockEnabled, c.itemLocatorEnabled, c.frameLabelsEnabled));
		assertEquals(List.of(77, 88, 3, 45, 9), List.of(c.doctorMaxInventories, c.doctorWarnInventories, c.tidyMovesPerTick, c.tidyMaxSeconds, c.tidyCooldownSeconds));
		assertEquals(2.5, c.doctorWarnMs);
		assertEquals(List.of(false, true, true), List.of(c.tidyEnabled, c.tidyOpsOnly, c.tidyIncludeDocks));
	}
}
