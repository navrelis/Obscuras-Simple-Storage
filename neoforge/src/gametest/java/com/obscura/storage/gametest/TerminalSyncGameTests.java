package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link TerminalSyncChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class TerminalSyncGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void constantChangesRebuildAtMostEveryInterval(GameTestHelper h) {
		TerminalSyncChecks.constantChangesRebuildAtMostEveryInterval(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void singleChangeShownWithinInterval(GameTestHelper h) {
		TerminalSyncChecks.singleChangeShownWithinInterval(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void singleChangeShownWithinIntervalOneInventory(GameTestHelper h) {
		TerminalSyncChecks.singleChangeShownWithinIntervalOneInventory(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void actionShowsNextTickOtherTerminalWithinInterval(GameTestHelper h) {
		TerminalSyncChecks.actionShowsNextTickOtherTerminalWithinInterval(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void openingDuringChangesSendsTheFullList(GameTestHelper h) {
		TerminalSyncChecks.openingDuringChangesSendsTheFullList(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void outdatedListTakeAndInsertKeepItems(GameTestHelper h) {
		TerminalSyncChecks.outdatedListTakeAndInsertKeepItems(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void outdatedListCraftingKeepsItems(GameTestHelper h) {
		TerminalSyncChecks.outdatedListCraftingKeepsItems(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void syncAfterTakeKeepsTheNextTickRebuild(GameTestHelper h) {
		TerminalSyncChecks.syncAfterTakeKeepsTheNextTickRebuild(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void recipeBookSeesItemsNewerThanTheList(GameTestHelper h) {
		TerminalSyncChecks.recipeBookSeesItemsNewerThanTheList(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void recipeFillSeesItemsNewerThanTheList(GameTestHelper h) {
		TerminalSyncChecks.recipeFillSeesItemsNewerThanTheList(h);
	}
}
