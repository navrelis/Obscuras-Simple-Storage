package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link FurnaceFuelChecks}. */
@GameTestNamespace(StorageMod.modid)
public class FurnaceFuelGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void blastFurnaceFullFuelFromChest(GameTestHelper h) {
		FurnaceFuelChecks.blastFurnaceFullFuelFromChest(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void furnaceFullFuelFromChest(GameTestHelper h) {
		FurnaceFuelChecks.furnaceFullFuelFromChest(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void blastFurnaceFullFuelFromNetwork(GameTestHelper h) {
		FurnaceFuelChecks.blastFurnaceFullFuelFromNetwork(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void blastFurnaceOnSourceNetworkByScan(GameTestHelper h) {
		FurnaceFuelChecks.blastFurnaceOnSourceNetworkByScan(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void blastFurnaceOnSourceNetworkByCableConnector(GameTestHelper h) {
		FurnaceFuelChecks.blastFurnaceOnSourceNetworkByCableConnector(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void twoBlastFurnacesNextToNetworkChests(GameTestHelper h) {
		FurnaceFuelChecks.twoBlastFurnacesNextToNetworkChests(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void twoBlastFurnacesByCableConnectors(GameTestHelper h) {
		FurnaceFuelChecks.twoBlastFurnacesByCableConnectors(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void twoBlastFurnacesByInventoryProxies(GameTestHelper h) {
		FurnaceFuelChecks.twoBlastFurnacesByInventoryProxies(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void ejectorLeavesProxiedFurnaceFuel(GameTestHelper h) {
		FurnaceFuelChecks.ejectorLeavesProxiedFurnaceFuel(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void terminalListsProxiedFurnace(GameTestHelper h) {
		FurnaceFuelChecks.terminalListsProxiedFurnace(h);
	}
}
