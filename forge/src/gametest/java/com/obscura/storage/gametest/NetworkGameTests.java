package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link NetworkChecks}. */
@GameTestNamespace(StorageMod.modid)
public class NetworkGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void terminalCountsDoubleChestOnce(GameTestHelper h) {
		NetworkChecks.terminalCountsDoubleChestOnce(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void terminalPullPushConservesItems(GameTestHelper h) {
		NetworkChecks.terminalPullPushConservesItems(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void cableShapeIsCoreAndArms(GameTestHelper h) {
		NetworkChecks.cableShapeIsCoreAndArms(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void cableNetworkBreakAndRestore(GameTestHelper h) {
		NetworkChecks.cableNetworkBreakAndRestore(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void filteredCableConnectorOnlyAllowsFilteredItems(GameTestHelper h) {
		NetworkChecks.filteredCableConnectorOnlyAllowsFilteredItems(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void filteredCableConnectorSeesChestPlacedLater(GameTestHelper h) {
		NetworkChecks.filteredCableConnectorSeesChestPlacedLater(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void blockFilterOnChestAndBarrelNextToConnector(GameTestHelper h) {
		NetworkChecks.blockFilterOnChestAndBarrelNextToConnector(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void blockFilterOnChestBehindCableConnector(GameTestHelper h) {
		NetworkChecks.blockFilterOnChestBehindCableConnector(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void cableConnectorAndTargetFiltersBothApply(GameTestHelper h) {
		NetworkChecks.cableConnectorAndTargetFiltersBothApply(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void targetFilterPriorityAndSkip(GameTestHelper h) {
		NetworkChecks.targetFilterPriorityAndSkip(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void cableConnectorFilterPriorityAndSkip(GameTestHelper h) {
		NetworkChecks.cableConnectorFilterPriorityAndSkip(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void itemLocatorFindsInventories(GameTestHelper h) {
		NetworkChecks.itemLocatorFindsInventories(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void itemLocatorFollowsCables(GameTestHelper h) {
		NetworkChecks.itemLocatorFollowsCables(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void furnaceNextToConnectorIsNotStorage(GameTestHelper h) {
		NetworkChecks.furnaceNextToConnectorIsNotStorage(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void exporterStillFillsFurnaceFuel(GameTestHelper h) {
		NetworkChecks.exporterStillFillsFurnaceFuel(h);
	}
	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 600)
	public void cableConnectorOnOwnNetworkUnfiltered(GameTestHelper h) {
		NetworkChecks.cableConnectorOnOwnNetworkUnfiltered(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 600)
	public void cableConnectorReachedFromClosedSideFirst(GameTestHelper h) {
		NetworkChecks.cableConnectorReachedFromClosedSideFirst(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 600)
	public void cableScanSameFromEveryStart(GameTestHelper h) {
		NetworkChecks.cableScanSameFromEveryStart(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 600)
	public void filteredCableConnectorOnOwnNetworkHigh(GameTestHelper h) {
		NetworkChecks.filteredCableConnectorOnOwnNetworkHigh(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 600)
	public void filteredCableConnectorOnOwnNetworkNormal(GameTestHelper h) {
		NetworkChecks.filteredCableConnectorOnOwnNetworkNormal(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void interfaceSeesAllChestsCableConnectorFirst(GameTestHelper h) {
		NetworkChecks.interfaceSeesAllChestsCableConnectorFirst(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void interfaceSeesAllChestsConnectorFirst(GameTestHelper h) {
		NetworkChecks.interfaceSeesAllChestsConnectorFirst(h);
	}
}
