package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTest;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link TerminalSyncChecks}. */
@GameTestNamespace(StorageMod.modid)
public class TerminalSyncGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void constantChangesRebuildAtMostEveryInterval(GameTestHelper h) {
		TerminalSyncChecks.constantChangesRebuildAtMostEveryInterval(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void singleChangeShownWithinInterval(GameTestHelper h) {
		TerminalSyncChecks.singleChangeShownWithinInterval(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void singleChangeShownWithinIntervalOneInventory(GameTestHelper h) {
		TerminalSyncChecks.singleChangeShownWithinIntervalOneInventory(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void actionShowsNextTickOtherTerminalWithinInterval(GameTestHelper h) {
		TerminalSyncChecks.actionShowsNextTickOtherTerminalWithinInterval(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void openingDuringChangesSendsTheFullList(GameTestHelper h) {
		TerminalSyncChecks.openingDuringChangesSendsTheFullList(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void outdatedListTakeAndInsertKeepItems(GameTestHelper h) {
		TerminalSyncChecks.outdatedListTakeAndInsertKeepItems(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void outdatedListCraftingKeepsItems(GameTestHelper h) {
		TerminalSyncChecks.outdatedListCraftingKeepsItems(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void syncAfterTakeKeepsTheNextTickRebuild(GameTestHelper h) {
		TerminalSyncChecks.syncAfterTakeKeepsTheNextTickRebuild(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void recipeBookSeesItemsNewerThanTheList(GameTestHelper h) {
		TerminalSyncChecks.recipeBookSeesItemsNewerThanTheList(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void recipeFillSeesItemsNewerThanTheList(GameTestHelper h) {
		TerminalSyncChecks.recipeFillSeesItemsNewerThanTheList(h);
	}
}
