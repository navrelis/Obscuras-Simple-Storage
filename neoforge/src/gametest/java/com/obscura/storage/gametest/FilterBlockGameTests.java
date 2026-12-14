package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link FilterBlockChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class FilterBlockGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void ejectorContinuousDropsMatchingItemsWhilePowered(GameTestHelper h) {
		FilterBlockChecks.ejectorContinuousDropsMatchingItemsWhilePowered(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void ejectorExactDecidesAboutDamagedTools(GameTestHelper h) {
		FilterBlockChecks.ejectorExactDecidesAboutDamagedTools(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void ejectorEmptyFilterDoesNothing(GameTestHelper h) {
		FilterBlockChecks.ejectorEmptyFilterDoesNothing(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void ejectorPulseGivesOneBatchPerRisingEdge(GameTestHelper h) {
		FilterBlockChecks.ejectorPulseGivesOneBatchPerRisingEdge(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void ejectorPulseFollowsClockFasterThanCooldown(GameTestHelper h) {
		FilterBlockChecks.ejectorPulseFollowsClockFasterThanCooldown(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void ejectorSavedSignalPreventsPulseAfterReload(GameTestHelper h) {
		FilterBlockChecks.ejectorSavedSignalPreventsPulseAfterReload(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void ejectorFilterItemsWorkAsEntries(GameTestHelper h) {
		FilterBlockChecks.ejectorFilterItemsWorkAsEntries(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void ejectorWorksFromNetwork(GameTestHelper h) {
		FilterBlockChecks.ejectorWorksFromNetwork(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void disposalStartsPausedThenDestroysMatchingOnly(GameTestHelper h) {
		FilterBlockChecks.disposalStartsPausedThenDestroysMatchingOnly(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void disposalDestroysAtMostOneStackPerCooldown(GameTestHelper h) {
		FilterBlockChecks.disposalDestroysAtMostOneStackPerCooldown(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void disposalCountsAndPauseSurviveReload(GameTestHelper h) {
		FilterBlockChecks.disposalCountsAndPauseSurviveReload(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void disposalRedstoneStopsIt(GameTestHelper h) {
		FilterBlockChecks.disposalRedstoneStopsIt(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void disposalEmptyFilterDestroysNothing(GameTestHelper h) {
		FilterBlockChecks.disposalEmptyFilterDestroysNothing(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void disposalWorksFromNetworkAndResets(GameTestHelper h) {
		FilterBlockChecks.disposalWorksFromNetworkAndResets(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void exporterMovesItemsThenStacksIntoChest(GameTestHelper h) {
		FilterBlockChecks.exporterMovesItemsThenStacksIntoChest(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void exporterFillsDoubleChestAndBarrel(GameTestHelper h) {
		FilterBlockChecks.exporterFillsDoubleChestAndBarrel(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void exporterIntoShulkerDock(GameTestHelper h) {
		FilterBlockChecks.exporterIntoShulkerDock(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void exporterFullTargetLosesNothing(GameTestHelper h) {
		FilterBlockChecks.exporterFullTargetLosesNothing(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void exporterRedstoneStopsIt(GameTestHelper h) {
		FilterBlockChecks.exporterRedstoneStopsIt(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void exporterWorksFromNetworkWithFilterItem(GameTestHelper h) {
		FilterBlockChecks.exporterWorksFromNetworkWithFilterItem(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
	public void exporterTargetOnSourceNetworkSettles(GameTestHelper h) {
		FilterBlockChecks.exporterTargetOnSourceNetworkSettles(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
	public void exporterDoubleChestTargetOnSourceNetworkSettles(GameTestHelper h) {
		FilterBlockChecks.exporterDoubleChestTargetOnSourceNetworkSettles(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void cablesConnectToTheBackOnly(GameTestHelper h) {
		FilterBlockChecks.cablesConnectToTheBackOnly(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void neverAnInventoryOfAConnector(GameTestHelper h) {
		FilterBlockChecks.neverAnInventoryOfAConnector(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void placementFollowsNetworkBlocksInventoriesAndThePlayer(GameTestHelper h) {
		FilterBlockChecks.placementFollowsNetworkBlocksInventoriesAndThePlayer(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void menusValidateClientMessages(GameTestHelper h) {
		FilterBlockChecks.menusValidateClientMessages(h);
	}
}
