package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link TerminalSyncChecks}. */
public class TerminalSyncGameTests {
	@GameTest(maxTicks = 200)
	public void constantChangesRebuildAtMostEveryInterval(GameTestHelper h) {
		TerminalSyncChecks.constantChangesRebuildAtMostEveryInterval(h);
	}

	@GameTest(maxTicks = 200)
	public void singleChangeShownWithinInterval(GameTestHelper h) {
		TerminalSyncChecks.singleChangeShownWithinInterval(h);
	}

	@GameTest(maxTicks = 200)
	public void singleChangeShownWithinIntervalOneInventory(GameTestHelper h) {
		TerminalSyncChecks.singleChangeShownWithinIntervalOneInventory(h);
	}

	@GameTest(maxTicks = 200)
	public void actionShowsNextTickOtherTerminalWithinInterval(GameTestHelper h) {
		TerminalSyncChecks.actionShowsNextTickOtherTerminalWithinInterval(h);
	}

	@GameTest(maxTicks = 200)
	public void openingDuringChangesSendsTheFullList(GameTestHelper h) {
		TerminalSyncChecks.openingDuringChangesSendsTheFullList(h);
	}

	@GameTest(maxTicks = 200)
	public void outdatedListTakeAndInsertKeepItems(GameTestHelper h) {
		TerminalSyncChecks.outdatedListTakeAndInsertKeepItems(h);
	}

	@GameTest(maxTicks = 200)
	public void outdatedListCraftingKeepsItems(GameTestHelper h) {
		TerminalSyncChecks.outdatedListCraftingKeepsItems(h);
	}

	@GameTest(maxTicks = 200)
	public void syncAfterTakeKeepsTheNextTickRebuild(GameTestHelper h) {
		TerminalSyncChecks.syncAfterTakeKeepsTheNextTickRebuild(h);
	}

	@GameTest(maxTicks = 200)
	public void recipeBookSeesItemsNewerThanTheList(GameTestHelper h) {
		TerminalSyncChecks.recipeBookSeesItemsNewerThanTheList(h);
	}

	@GameTest(maxTicks = 200)
	public void recipeFillSeesItemsNewerThanTheList(GameTestHelper h) {
		TerminalSyncChecks.recipeFillSeesItemsNewerThanTheList(h);
	}
}
