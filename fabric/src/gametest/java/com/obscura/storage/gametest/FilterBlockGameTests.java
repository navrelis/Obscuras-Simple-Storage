package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link FilterBlockChecks}. */
public class FilterBlockGameTests {
	@GameTest(maxTicks = 300)
	public void ejectorContinuousDropsMatchingItemsWhilePowered(GameTestHelper h) {
		FilterBlockChecks.ejectorContinuousDropsMatchingItemsWhilePowered(h);
	}

	@GameTest(maxTicks = 300)
	public void ejectorExactDecidesAboutDamagedTools(GameTestHelper h) {
		FilterBlockChecks.ejectorExactDecidesAboutDamagedTools(h);
	}

	@GameTest(maxTicks = 200)
	public void ejectorEmptyFilterDoesNothing(GameTestHelper h) {
		FilterBlockChecks.ejectorEmptyFilterDoesNothing(h);
	}

	@GameTest(maxTicks = 400)
	public void ejectorPulseGivesOneBatchPerRisingEdge(GameTestHelper h) {
		FilterBlockChecks.ejectorPulseGivesOneBatchPerRisingEdge(h);
	}

	@GameTest(maxTicks = 300)
	public void ejectorPulseFollowsClockFasterThanCooldown(GameTestHelper h) {
		FilterBlockChecks.ejectorPulseFollowsClockFasterThanCooldown(h);
	}

	@GameTest(maxTicks = 300)
	public void ejectorSavedSignalPreventsPulseAfterReload(GameTestHelper h) {
		FilterBlockChecks.ejectorSavedSignalPreventsPulseAfterReload(h);
	}

	@GameTest(maxTicks = 400)
	public void ejectorFilterItemsWorkAsEntries(GameTestHelper h) {
		FilterBlockChecks.ejectorFilterItemsWorkAsEntries(h);
	}

	@GameTest(maxTicks = 400)
	public void ejectorWorksFromNetwork(GameTestHelper h) {
		FilterBlockChecks.ejectorWorksFromNetwork(h);
	}

	@GameTest(maxTicks = 400)
	public void disposalStartsPausedThenDestroysMatchingOnly(GameTestHelper h) {
		FilterBlockChecks.disposalStartsPausedThenDestroysMatchingOnly(h);
	}

	@GameTest(maxTicks = 300)
	public void disposalDestroysAtMostOneStackPerCooldown(GameTestHelper h) {
		FilterBlockChecks.disposalDestroysAtMostOneStackPerCooldown(h);
	}

	@GameTest(maxTicks = 300)
	public void disposalCountsAndPauseSurviveReload(GameTestHelper h) {
		FilterBlockChecks.disposalCountsAndPauseSurviveReload(h);
	}

	@GameTest(maxTicks = 300)
	public void disposalRedstoneStopsIt(GameTestHelper h) {
		FilterBlockChecks.disposalRedstoneStopsIt(h);
	}

	@GameTest(maxTicks = 300)
	public void disposalEmptyFilterDestroysNothing(GameTestHelper h) {
		FilterBlockChecks.disposalEmptyFilterDestroysNothing(h);
	}

	@GameTest(maxTicks = 300)
	public void disposalWorksFromNetworkAndResets(GameTestHelper h) {
		FilterBlockChecks.disposalWorksFromNetworkAndResets(h);
	}

	@GameTest(maxTicks = 400)
	public void exporterMovesItemsThenStacksIntoChest(GameTestHelper h) {
		FilterBlockChecks.exporterMovesItemsThenStacksIntoChest(h);
	}

	@GameTest(maxTicks = 400)
	public void exporterFillsDoubleChestAndBarrel(GameTestHelper h) {
		FilterBlockChecks.exporterFillsDoubleChestAndBarrel(h);
	}

	@GameTest(maxTicks = 400)
	public void exporterIntoShulkerDock(GameTestHelper h) {
		FilterBlockChecks.exporterIntoShulkerDock(h);
	}

	@GameTest(maxTicks = 400)
	public void exporterFullTargetLosesNothing(GameTestHelper h) {
		FilterBlockChecks.exporterFullTargetLosesNothing(h);
	}

	@GameTest(maxTicks = 300)
	public void exporterRedstoneStopsIt(GameTestHelper h) {
		FilterBlockChecks.exporterRedstoneStopsIt(h);
	}

	@GameTest(maxTicks = 400)
	public void exporterWorksFromNetworkWithFilterItem(GameTestHelper h) {
		FilterBlockChecks.exporterWorksFromNetworkWithFilterItem(h);
	}

	@GameTest(maxTicks = 600)
	public void exporterTargetOnSourceNetworkSettles(GameTestHelper h) {
		FilterBlockChecks.exporterTargetOnSourceNetworkSettles(h);
	}

	@GameTest(maxTicks = 600)
	public void exporterDoubleChestTargetOnSourceNetworkSettles(GameTestHelper h) {
		FilterBlockChecks.exporterDoubleChestTargetOnSourceNetworkSettles(h);
	}

	@GameTest(maxTicks = 100)
	public void cablesConnectToTheBackOnly(GameTestHelper h) {
		FilterBlockChecks.cablesConnectToTheBackOnly(h);
	}

	@GameTest(maxTicks = 300)
	public void neverAnInventoryOfAConnector(GameTestHelper h) {
		FilterBlockChecks.neverAnInventoryOfAConnector(h);
	}

	@GameTest(maxTicks = 100)
	public void placementFollowsNetworkBlocksInventoriesAndThePlayer(GameTestHelper h) {
		FilterBlockChecks.placementFollowsNetworkBlocksInventoriesAndThePlayer(h);
	}

	@GameTest(maxTicks = 100)
	public void menusValidateClientMessages(GameTestHelper h) {
		FilterBlockChecks.menusValidateClientMessages(h);
	}
}
