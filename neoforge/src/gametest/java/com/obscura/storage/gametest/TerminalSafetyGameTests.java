package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link TerminalSafetyChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class TerminalSafetyGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void recipeFillOnARemovedTerminal(GameTestHelper h) {
		TerminalSafetyChecks.recipeFillOnARemovedTerminal(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void recipeFillFromTooFarAway(GameTestHelper h) {
		TerminalSafetyChecks.recipeFillFromTooFarAway(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void clickMessageOnARemovedTerminal(GameTestHelper h) {
		TerminalSafetyChecks.clickMessageOnARemovedTerminal(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void craftToCursorUsesEveryIngredientWhenTheRefillFails(GameTestHelper h) {
		TerminalSafetyChecks.craftToCursorUsesEveryIngredientWhenTheRefillFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void craftAndThrowKeepsTheResultWhenTheRefillFails(GameTestHelper h) {
		TerminalSafetyChecks.craftAndThrowKeepsTheResultWhenTheRefillFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void shiftCraftDropsTheRestWhenTheRefillFails(GameTestHelper h) {
		TerminalSafetyChecks.shiftCraftDropsTheRestWhenTheRefillFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void craftKeepsRemaindersWhenTheNetworkFails(GameTestHelper h) {
		TerminalSafetyChecks.craftKeepsRemaindersWhenTheNetworkFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void resultFollowsTheGridAfterAFailedCraft(GameTestHelper h) {
		TerminalSafetyChecks.resultFollowsTheGridAfterAFailedCraft(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void noFreeResultAfterAFailedClear(GameTestHelper h) {
		TerminalSafetyChecks.noFreeResultAfterAFailedClear(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void craftIsFinishedWhenAListenerFails(GameTestHelper h) {
		TerminalSafetyChecks.craftIsFinishedWhenAListenerFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void craftIsFinishedWhenAListenerChangesTheGridAndTheRecipeFails(GameTestHelper h) {
		TerminalSafetyChecks.craftIsFinishedWhenAListenerChangesTheGridAndTheRecipeFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void nothingIsCraftedWhenTheRecipeFails(GameTestHelper h) {
		TerminalSafetyChecks.nothingIsCraftedWhenTheRecipeFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void shiftCraftFailsBeforeTheResultIsInTheInventory(GameTestHelper h) {
		TerminalSafetyChecks.shiftCraftFailsBeforeTheResultIsInTheInventory(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void shiftCraftFailsOnceTheResultIsInTheInventory(GameTestHelper h) {
		TerminalSafetyChecks.shiftCraftFailsOnceTheResultIsInTheInventory(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void shiftCraftFailsOncePartOfTheResultIsInTheInventory(GameTestHelper h) {
		TerminalSafetyChecks.shiftCraftFailsOncePartOfTheResultIsInTheInventory(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void numberKeyFailsBeforeTheResultIsInTheHotbar(GameTestHelper h) {
		TerminalSafetyChecks.numberKeyFailsBeforeTheResultIsInTheHotbar(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void numberKeyFailsOnceTheResultIsInTheHotbar(GameTestHelper h) {
		TerminalSafetyChecks.numberKeyFailsOnceTheResultIsInTheHotbar(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void craftIsFinishedWhenARefillFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.craftIsFinishedWhenARefillFailsWithAnError(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void leftoversAreKeptWhenTheInventoryFails(GameTestHelper h) {
		TerminalSafetyChecks.leftoversAreKeptWhenTheInventoryFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void leftoversAreGivenOnceWhenTheInventoryFailsAfterwards(GameTestHelper h) {
		TerminalSafetyChecks.leftoversAreGivenOnceWhenTheInventoryFailsAfterwards(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void leftoversAreKeptWhenTheInventoryFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.leftoversAreKeptWhenTheInventoryFailsWithAnError(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void leftoversAreKeptWhenTheyCannotBeDropped(GameTestHelper h) {
		TerminalSafetyChecks.leftoversAreKeptWhenTheyCannotBeDropped(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void leftoversAreDroppedOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		TerminalSafetyChecks.leftoversAreDroppedOnceWhenTheDropFailsAfterwards(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void refillIsKeptWhenWrongItemsCannotBeDropped(GameTestHelper h) {
		TerminalSafetyChecks.refillIsKeptWhenWrongItemsCannotBeDropped(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void resultIsKeptWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.resultIsKeptWhenTheNextResultFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void resultIsKeptWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.resultIsKeptWhenTheNextResultFailsWithAnError(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void shiftCraftDropsTheRestWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.shiftCraftDropsTheRestWhenTheNextResultFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void shiftCraftDropsTheRestWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.shiftCraftDropsTheRestWhenTheNextResultFailsWithAnError(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void resultIsKeptWhenSendingTheInventoryFails(GameTestHelper h) {
		TerminalSafetyChecks.resultIsKeptWhenSendingTheInventoryFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void thrownResultIsKeptWhenItCannotBeDropped(GameTestHelper h) {
		TerminalSafetyChecks.thrownResultIsKeptWhenItCannotBeDropped(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void thrownResultIsDroppedOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		TerminalSafetyChecks.thrownResultIsDroppedOnceWhenTheDropFailsAfterwards(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void thrownResultIsKeptWhenTheDropStatisticFails(GameTestHelper h) {
		TerminalSafetyChecks.thrownResultIsKeptWhenTheDropStatisticFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void restOfAShiftCraftIsKeptWhenItCannotBeDropped(GameTestHelper h) {
		TerminalSafetyChecks.restOfAShiftCraftIsKeptWhenItCannotBeDropped(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void restOfAShiftCraftIsDroppedOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		TerminalSafetyChecks.restOfAShiftCraftIsDroppedOnceWhenTheDropFailsAfterwards(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void waitingItemsAreSavedAndDroppedLater(GameTestHelper h) {
		TerminalSafetyChecks.waitingItemsAreSavedAndDroppedLater(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void waitingItemsDropWhenTheTerminalIsBroken(GameTestHelper h) {
		TerminalSafetyChecks.waitingItemsDropWhenTheTerminalIsBroken(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearKeepsTheItemsWhenTheInventoryFails(GameTestHelper h) {
		TerminalSafetyChecks.clearKeepsTheItemsWhenTheInventoryFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearKeepsTheRestWhenTheInventoryFailsInBetween(GameTestHelper h) {
		TerminalSafetyChecks.clearKeepsTheRestWhenTheInventoryFailsInBetween(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearGivesTheItemsOnceWhenTheInventoryFailsAfterwards(GameTestHelper h) {
		TerminalSafetyChecks.clearGivesTheItemsOnceWhenTheInventoryFailsAfterwards(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearKeepsTheItemsWhenTheyCannotBeDropped(GameTestHelper h) {
		TerminalSafetyChecks.clearKeepsTheItemsWhenTheyCannotBeDropped(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearDropsTheItemsOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		TerminalSafetyChecks.clearDropsTheItemsOnceWhenTheDropFailsAfterwards(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void noFreeResultWhenTheNextResultFailsAfterAClear(GameTestHelper h) {
		TerminalSafetyChecks.noFreeResultWhenTheNextResultFailsAfterAClear(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void noFreeResultWhenTheRecipeButtonFails(GameTestHelper h) {
		TerminalSafetyChecks.noFreeResultWhenTheRecipeButtonFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void ingredientTakenByHandIsKeptWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.ingredientTakenByHandIsKeptWhenTheNextResultFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void draggedIngredientsAreNotDuplicatedWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.draggedIngredientsAreNotDuplicatedWhenTheNextResultFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void craftMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.craftMarksTheChunkWhenTheNextResultFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void craftMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.craftMarksTheChunkWhenTheNextResultFailsWithAnError(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void itemPutInMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.itemPutInMarksTheChunkWhenTheNextResultFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void itemPutInMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.itemPutInMarksTheChunkWhenTheNextResultFailsWithAnError(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void itemTakenOutMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.itemTakenOutMarksTheChunkWhenTheNextResultFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void itemTakenOutMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.itemTakenOutMarksTheChunkWhenTheNextResultFailsWithAnError(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.clearMarksTheChunkWhenTheNextResultFails(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void clearMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.clearMarksTheChunkWhenTheNextResultFailsWithAnError(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void loadingATerminalDoesNotMarkTheChunk(GameTestHelper h) {
		TerminalSafetyChecks.loadingATerminalDoesNotMarkTheChunk(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void loadingIntoAPlacedTerminalDoesNotMarkTheChunk(GameTestHelper h) {
		TerminalSafetyChecks.loadingIntoAPlacedTerminalDoesNotMarkTheChunk(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void gridChangesMarkTheChunkAfterAFailedLoad(GameTestHelper h) {
		TerminalSafetyChecks.gridChangesMarkTheChunkAfterAFailedLoad(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void errorInTheUpdateDoesNotStopLoading(GameTestHelper h) {
		TerminalSafetyChecks.errorInTheUpdateDoesNotStopLoading(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void normalCraftsAndGridChangesMarkTheChunk(GameTestHelper h) {
		TerminalSafetyChecks.normalCraftsAndGridChangesMarkTheChunk(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void clickTakesAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.clickTakesAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void shiftClickTakesAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.shiftClickTakesAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void numberKeyTakesAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.numberKeyTakesAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void qThrowsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.qThrowsAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void ctrlQThrowsIngredientsWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.ctrlQThrowsIngredientsWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void doubleClickTakesIngredientsWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.doubleClickTakesIngredientsWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void clickPutsAnIngredientInWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.clickPutsAnIngredientInWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void clickAddsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.clickAddsAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void dragPutsIngredientsInWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.dragPutsIngredientsInWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void clickSwapsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.clickSwapsAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void numberKeyPutsAnIngredientInWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.numberKeyPutsAnIngredientInWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void numberKeySwapsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.numberKeySwapsAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void errorInTheUpdateStaysInTheGrid(GameTestHelper h) {
		TerminalSafetyChecks.errorInTheUpdateStaysInTheGrid(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void normalCrafts(GameTestHelper h) {
		TerminalSafetyChecks.normalCrafts(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void normalCraftWithAListenerThatChangesAnIngredient(GameTestHelper h) {
		TerminalSafetyChecks.normalCraftWithAListenerThatChangesAnIngredient(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void normalCtrlQ(GameTestHelper h) {
		TerminalSafetyChecks.normalCtrlQ(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void normalClicksWithoutRoom(GameTestHelper h) {
		TerminalSafetyChecks.normalClicksWithoutRoom(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void normalShiftCraftWithLittleRoom(GameTestHelper h) {
		TerminalSafetyChecks.normalShiftCraftWithLittleRoom(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void normalCraftWithBucketsAndRefill(GameTestHelper h) {
		TerminalSafetyChecks.normalCraftWithBucketsAndRefill(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void normalRecipeFill(GameTestHelper h) {
		TerminalSafetyChecks.normalRecipeFill(h);
	}
}
