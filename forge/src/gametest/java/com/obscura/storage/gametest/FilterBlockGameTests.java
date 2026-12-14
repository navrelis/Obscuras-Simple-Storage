package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link FilterBlockChecks}. */
@GameTestNamespace(StorageMod.modid)
public class FilterBlockGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void ejectorContinuousDropsMatchingItemsWhilePowered(GameTestHelper h) {
		FilterBlockChecks.ejectorContinuousDropsMatchingItemsWhilePowered(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void ejectorExactDecidesAboutDamagedTools(GameTestHelper h) {
		FilterBlockChecks.ejectorExactDecidesAboutDamagedTools(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void ejectorEmptyFilterDoesNothing(GameTestHelper h) {
		FilterBlockChecks.ejectorEmptyFilterDoesNothing(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void ejectorPulseGivesOneBatchPerRisingEdge(GameTestHelper h) {
		FilterBlockChecks.ejectorPulseGivesOneBatchPerRisingEdge(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void ejectorPulseFollowsClockFasterThanCooldown(GameTestHelper h) {
		FilterBlockChecks.ejectorPulseFollowsClockFasterThanCooldown(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void ejectorSavedSignalPreventsPulseAfterReload(GameTestHelper h) {
		FilterBlockChecks.ejectorSavedSignalPreventsPulseAfterReload(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void ejectorFilterItemsWorkAsEntries(GameTestHelper h) {
		FilterBlockChecks.ejectorFilterItemsWorkAsEntries(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void ejectorWorksFromNetwork(GameTestHelper h) {
		FilterBlockChecks.ejectorWorksFromNetwork(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void disposalStartsPausedThenDestroysMatchingOnly(GameTestHelper h) {
		FilterBlockChecks.disposalStartsPausedThenDestroysMatchingOnly(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void disposalDestroysAtMostOneStackPerCooldown(GameTestHelper h) {
		FilterBlockChecks.disposalDestroysAtMostOneStackPerCooldown(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void disposalCountsAndPauseSurviveReload(GameTestHelper h) {
		FilterBlockChecks.disposalCountsAndPauseSurviveReload(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void disposalRedstoneStopsIt(GameTestHelper h) {
		FilterBlockChecks.disposalRedstoneStopsIt(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void disposalEmptyFilterDestroysNothing(GameTestHelper h) {
		FilterBlockChecks.disposalEmptyFilterDestroysNothing(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void disposalWorksFromNetworkAndResets(GameTestHelper h) {
		FilterBlockChecks.disposalWorksFromNetworkAndResets(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void exporterMovesItemsThenStacksIntoChest(GameTestHelper h) {
		FilterBlockChecks.exporterMovesItemsThenStacksIntoChest(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void exporterFillsDoubleChestAndBarrel(GameTestHelper h) {
		FilterBlockChecks.exporterFillsDoubleChestAndBarrel(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void exporterIntoShulkerDock(GameTestHelper h) {
		FilterBlockChecks.exporterIntoShulkerDock(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void exporterFullTargetLosesNothing(GameTestHelper h) {
		FilterBlockChecks.exporterFullTargetLosesNothing(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void exporterRedstoneStopsIt(GameTestHelper h) {
		FilterBlockChecks.exporterRedstoneStopsIt(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void exporterWorksFromNetworkWithFilterItem(GameTestHelper h) {
		FilterBlockChecks.exporterWorksFromNetworkWithFilterItem(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 600)
	public void exporterTargetOnSourceNetworkSettles(GameTestHelper h) {
		FilterBlockChecks.exporterTargetOnSourceNetworkSettles(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 600)
	public void exporterDoubleChestTargetOnSourceNetworkSettles(GameTestHelper h) {
		FilterBlockChecks.exporterDoubleChestTargetOnSourceNetworkSettles(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void cablesConnectToTheBackOnly(GameTestHelper h) {
		FilterBlockChecks.cablesConnectToTheBackOnly(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void neverAnInventoryOfAConnector(GameTestHelper h) {
		FilterBlockChecks.neverAnInventoryOfAConnector(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void placementFollowsNetworkBlocksInventoriesAndThePlayer(GameTestHelper h) {
		FilterBlockChecks.placementFollowsNetworkBlocksInventoriesAndThePlayer(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void menusValidateClientMessages(GameTestHelper h) {
		FilterBlockChecks.menusValidateClientMessages(h);
	}
}
