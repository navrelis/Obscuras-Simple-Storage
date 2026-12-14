package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link FurnaceFuelChecks}. */
public class FurnaceFuelGameTests {
	@GameTest(maxTicks = 400)
	public void blastFurnaceFullFuelFromChest(GameTestHelper h) {
		FurnaceFuelChecks.blastFurnaceFullFuelFromChest(h);
	}

	@GameTest(maxTicks = 400)
	public void furnaceFullFuelFromChest(GameTestHelper h) {
		FurnaceFuelChecks.furnaceFullFuelFromChest(h);
	}

	@GameTest(maxTicks = 400)
	public void blastFurnaceFullFuelFromNetwork(GameTestHelper h) {
		FurnaceFuelChecks.blastFurnaceFullFuelFromNetwork(h);
	}

	@GameTest(maxTicks = 400)
	public void blastFurnaceOnSourceNetworkByScan(GameTestHelper h) {
		FurnaceFuelChecks.blastFurnaceOnSourceNetworkByScan(h);
	}

	@GameTest(maxTicks = 400)
	public void blastFurnaceOnSourceNetworkByCableConnector(GameTestHelper h) {
		FurnaceFuelChecks.blastFurnaceOnSourceNetworkByCableConnector(h);
	}

	@GameTest(maxTicks = 400)
	public void twoBlastFurnacesNextToNetworkChests(GameTestHelper h) {
		FurnaceFuelChecks.twoBlastFurnacesNextToNetworkChests(h);
	}

	@GameTest(maxTicks = 400)
	public void twoBlastFurnacesByCableConnectors(GameTestHelper h) {
		FurnaceFuelChecks.twoBlastFurnacesByCableConnectors(h);
	}

	@GameTest(maxTicks = 400)
	public void twoBlastFurnacesByInventoryProxies(GameTestHelper h) {
		FurnaceFuelChecks.twoBlastFurnacesByInventoryProxies(h);
	}

	@GameTest(maxTicks = 400)
	public void ejectorLeavesProxiedFurnaceFuel(GameTestHelper h) {
		FurnaceFuelChecks.ejectorLeavesProxiedFurnaceFuel(h);
	}

	@GameTest(maxTicks = 200)
	public void terminalListsProxiedFurnace(GameTestHelper h) {
		FurnaceFuelChecks.terminalListsProxiedFurnace(h);
	}
}
