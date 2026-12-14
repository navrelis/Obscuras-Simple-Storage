package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link NetworkChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class NetworkGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void terminalCountsDoubleChestOnce(GameTestHelper h) {
		NetworkChecks.terminalCountsDoubleChestOnce(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void terminalPullPushConservesItems(GameTestHelper h) {
		NetworkChecks.terminalPullPushConservesItems(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void cableNetworkBreakAndRestore(GameTestHelper h) {
		NetworkChecks.cableNetworkBreakAndRestore(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void filteredCableConnectorOnlyAllowsFilteredItems(GameTestHelper h) {
		NetworkChecks.filteredCableConnectorOnlyAllowsFilteredItems(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void filteredCableConnectorSeesChestPlacedLater(GameTestHelper h) {
		NetworkChecks.filteredCableConnectorSeesChestPlacedLater(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void blockFilterOnChestAndBarrelNextToConnector(GameTestHelper h) {
		NetworkChecks.blockFilterOnChestAndBarrelNextToConnector(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void blockFilterOnChestBehindCableConnector(GameTestHelper h) {
		NetworkChecks.blockFilterOnChestBehindCableConnector(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void cableConnectorAndTargetFiltersBothApply(GameTestHelper h) {
		NetworkChecks.cableConnectorAndTargetFiltersBothApply(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void targetFilterPriorityAndSkip(GameTestHelper h) {
		NetworkChecks.targetFilterPriorityAndSkip(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void cableConnectorFilterPriorityAndSkip(GameTestHelper h) {
		NetworkChecks.cableConnectorFilterPriorityAndSkip(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void itemLocatorFindsInventories(GameTestHelper h) {
		NetworkChecks.itemLocatorFindsInventories(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void itemLocatorFollowsCables(GameTestHelper h) {
		NetworkChecks.itemLocatorFollowsCables(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void furnaceNextToConnectorIsNotStorage(GameTestHelper h) {
		NetworkChecks.furnaceNextToConnectorIsNotStorage(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void exporterStillFillsFurnaceFuel(GameTestHelper h) {
		NetworkChecks.exporterStillFillsFurnaceFuel(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
	public void cableConnectorOnOwnNetworkUnfiltered(GameTestHelper h) {
		NetworkChecks.cableConnectorOnOwnNetworkUnfiltered(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
	public void cableConnectorReachedFromClosedSideFirst(GameTestHelper h) {
		NetworkChecks.cableConnectorReachedFromClosedSideFirst(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
	public void cableScanSameFromEveryStart(GameTestHelper h) {
		NetworkChecks.cableScanSameFromEveryStart(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
	public void filteredCableConnectorOnOwnNetworkHigh(GameTestHelper h) {
		NetworkChecks.filteredCableConnectorOnOwnNetworkHigh(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
	public void filteredCableConnectorOnOwnNetworkNormal(GameTestHelper h) {
		NetworkChecks.filteredCableConnectorOnOwnNetworkNormal(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void interfaceSeesAllChestsCableConnectorFirst(GameTestHelper h) {
		NetworkChecks.interfaceSeesAllChestsCableConnectorFirst(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void interfaceSeesAllChestsConnectorFirst(GameTestHelper h) {
		NetworkChecks.interfaceSeesAllChestsConnectorFirst(h);
	}
}
