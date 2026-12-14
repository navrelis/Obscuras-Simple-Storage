package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link FurnaceFuelChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class FurnaceFuelGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void blastFurnaceFullFuelFromChest(GameTestHelper h) {
		FurnaceFuelChecks.blastFurnaceFullFuelFromChest(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void furnaceFullFuelFromChest(GameTestHelper h) {
		FurnaceFuelChecks.furnaceFullFuelFromChest(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void blastFurnaceFullFuelFromNetwork(GameTestHelper h) {
		FurnaceFuelChecks.blastFurnaceFullFuelFromNetwork(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void blastFurnaceOnSourceNetworkByScan(GameTestHelper h) {
		FurnaceFuelChecks.blastFurnaceOnSourceNetworkByScan(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void blastFurnaceOnSourceNetworkByCableConnector(GameTestHelper h) {
		FurnaceFuelChecks.blastFurnaceOnSourceNetworkByCableConnector(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void twoBlastFurnacesNextToNetworkChests(GameTestHelper h) {
		FurnaceFuelChecks.twoBlastFurnacesNextToNetworkChests(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void twoBlastFurnacesByCableConnectors(GameTestHelper h) {
		FurnaceFuelChecks.twoBlastFurnacesByCableConnectors(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void twoBlastFurnacesByInventoryProxies(GameTestHelper h) {
		FurnaceFuelChecks.twoBlastFurnacesByInventoryProxies(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void ejectorLeavesProxiedFurnaceFuel(GameTestHelper h) {
		FurnaceFuelChecks.ejectorLeavesProxiedFurnaceFuel(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void terminalListsProxiedFurnace(GameTestHelper h) {
		FurnaceFuelChecks.terminalListsProxiedFurnace(h);
	}
}
