package com.obscura.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import com.obscura.storage.fabric.FabricConfig;

/** A config file in the format 6.3.0 writes, every option off its default. */
@DisplayName("Config file")
public class ConfigFileTest {

	@Test
	@DisplayName("a 6.3.0 file is read with equal values")
	void oldFileIsRead() throws Exception {
		FabricConfig file;
		try (InputStream in = getClass().getResourceAsStream("/old-config/simple_storage_remastered.json")) {
			file = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), FabricConfig.class);
		}
		file.validatePostLoad();
		Config c = new Config();
		file.fill(c);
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
