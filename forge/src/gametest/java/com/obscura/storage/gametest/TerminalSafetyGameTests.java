package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTest;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link TerminalSafetyChecks}. */
@GameTestNamespace(StorageMod.modid)
public class TerminalSafetyGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void recipeFillOnARemovedTerminal(GameTestHelper h) {
		TerminalSafetyChecks.recipeFillOnARemovedTerminal(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void recipeFillFromTooFarAway(GameTestHelper h) {
		TerminalSafetyChecks.recipeFillFromTooFarAway(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void clickMessageOnARemovedTerminal(GameTestHelper h) {
		TerminalSafetyChecks.clickMessageOnARemovedTerminal(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void craftToCursorUsesEveryIngredientWhenTheRefillFails(GameTestHelper h) {
		TerminalSafetyChecks.craftToCursorUsesEveryIngredientWhenTheRefillFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void craftAndThrowKeepsTheResultWhenTheRefillFails(GameTestHelper h) {
		TerminalSafetyChecks.craftAndThrowKeepsTheResultWhenTheRefillFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void shiftCraftDropsTheRestWhenTheRefillFails(GameTestHelper h) {
		TerminalSafetyChecks.shiftCraftDropsTheRestWhenTheRefillFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void craftKeepsRemaindersWhenTheNetworkFails(GameTestHelper h) {
		TerminalSafetyChecks.craftKeepsRemaindersWhenTheNetworkFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void resultFollowsTheGridAfterAFailedCraft(GameTestHelper h) {
		TerminalSafetyChecks.resultFollowsTheGridAfterAFailedCraft(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void noFreeResultAfterAFailedClear(GameTestHelper h) {
		TerminalSafetyChecks.noFreeResultAfterAFailedClear(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void craftIsFinishedWhenAListenerFails(GameTestHelper h) {
		TerminalSafetyChecks.craftIsFinishedWhenAListenerFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void craftIsFinishedWhenAListenerChangesTheGridAndTheRecipeFails(GameTestHelper h) {
		TerminalSafetyChecks.craftIsFinishedWhenAListenerChangesTheGridAndTheRecipeFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void nothingIsCraftedWhenTheRecipeFails(GameTestHelper h) {
		TerminalSafetyChecks.nothingIsCraftedWhenTheRecipeFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void shiftCraftFailsBeforeTheResultIsInTheInventory(GameTestHelper h) {
		TerminalSafetyChecks.shiftCraftFailsBeforeTheResultIsInTheInventory(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void shiftCraftFailsOnceTheResultIsInTheInventory(GameTestHelper h) {
		TerminalSafetyChecks.shiftCraftFailsOnceTheResultIsInTheInventory(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void shiftCraftFailsOncePartOfTheResultIsInTheInventory(GameTestHelper h) {
		TerminalSafetyChecks.shiftCraftFailsOncePartOfTheResultIsInTheInventory(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void numberKeyFailsBeforeTheResultIsInTheHotbar(GameTestHelper h) {
		TerminalSafetyChecks.numberKeyFailsBeforeTheResultIsInTheHotbar(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void numberKeyFailsOnceTheResultIsInTheHotbar(GameTestHelper h) {
		TerminalSafetyChecks.numberKeyFailsOnceTheResultIsInTheHotbar(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void craftIsFinishedWhenARefillFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.craftIsFinishedWhenARefillFailsWithAnError(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void leftoversAreKeptWhenTheInventoryFails(GameTestHelper h) {
		TerminalSafetyChecks.leftoversAreKeptWhenTheInventoryFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void leftoversAreGivenOnceWhenTheInventoryFailsAfterwards(GameTestHelper h) {
		TerminalSafetyChecks.leftoversAreGivenOnceWhenTheInventoryFailsAfterwards(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void leftoversAreKeptWhenTheInventoryFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.leftoversAreKeptWhenTheInventoryFailsWithAnError(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void leftoversAreKeptWhenTheyCannotBeDropped(GameTestHelper h) {
		TerminalSafetyChecks.leftoversAreKeptWhenTheyCannotBeDropped(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void leftoversAreDroppedOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		TerminalSafetyChecks.leftoversAreDroppedOnceWhenTheDropFailsAfterwards(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void refillIsKeptWhenWrongItemsCannotBeDropped(GameTestHelper h) {
		TerminalSafetyChecks.refillIsKeptWhenWrongItemsCannotBeDropped(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void resultIsKeptWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.resultIsKeptWhenTheNextResultFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void resultIsKeptWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.resultIsKeptWhenTheNextResultFailsWithAnError(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void shiftCraftDropsTheRestWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.shiftCraftDropsTheRestWhenTheNextResultFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void shiftCraftDropsTheRestWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.shiftCraftDropsTheRestWhenTheNextResultFailsWithAnError(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void resultIsKeptWhenSendingTheInventoryFails(GameTestHelper h) {
		TerminalSafetyChecks.resultIsKeptWhenSendingTheInventoryFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void thrownResultIsKeptWhenItCannotBeDropped(GameTestHelper h) {
		TerminalSafetyChecks.thrownResultIsKeptWhenItCannotBeDropped(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void thrownResultIsDroppedOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		TerminalSafetyChecks.thrownResultIsDroppedOnceWhenTheDropFailsAfterwards(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void thrownResultIsKeptWhenTheDropStatisticFails(GameTestHelper h) {
		TerminalSafetyChecks.thrownResultIsKeptWhenTheDropStatisticFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void restOfAShiftCraftIsKeptWhenItCannotBeDropped(GameTestHelper h) {
		TerminalSafetyChecks.restOfAShiftCraftIsKeptWhenItCannotBeDropped(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void restOfAShiftCraftIsDroppedOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		TerminalSafetyChecks.restOfAShiftCraftIsDroppedOnceWhenTheDropFailsAfterwards(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void waitingItemsAreSavedAndDroppedLater(GameTestHelper h) {
		TerminalSafetyChecks.waitingItemsAreSavedAndDroppedLater(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void waitingItemsDropWhenTheTerminalIsBroken(GameTestHelper h) {
		TerminalSafetyChecks.waitingItemsDropWhenTheTerminalIsBroken(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void clearKeepsTheItemsWhenTheInventoryFails(GameTestHelper h) {
		TerminalSafetyChecks.clearKeepsTheItemsWhenTheInventoryFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void clearKeepsTheRestWhenTheInventoryFailsInBetween(GameTestHelper h) {
		TerminalSafetyChecks.clearKeepsTheRestWhenTheInventoryFailsInBetween(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void clearGivesTheItemsOnceWhenTheInventoryFailsAfterwards(GameTestHelper h) {
		TerminalSafetyChecks.clearGivesTheItemsOnceWhenTheInventoryFailsAfterwards(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void clearKeepsTheItemsWhenTheyCannotBeDropped(GameTestHelper h) {
		TerminalSafetyChecks.clearKeepsTheItemsWhenTheyCannotBeDropped(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void clearDropsTheItemsOnceWhenTheDropFailsAfterwards(GameTestHelper h) {
		TerminalSafetyChecks.clearDropsTheItemsOnceWhenTheDropFailsAfterwards(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void noFreeResultWhenTheNextResultFailsAfterAClear(GameTestHelper h) {
		TerminalSafetyChecks.noFreeResultWhenTheNextResultFailsAfterAClear(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void noFreeResultWhenTheRecipeButtonFails(GameTestHelper h) {
		TerminalSafetyChecks.noFreeResultWhenTheRecipeButtonFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void ingredientTakenByHandIsKeptWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.ingredientTakenByHandIsKeptWhenTheNextResultFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void draggedIngredientsAreNotDuplicatedWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.draggedIngredientsAreNotDuplicatedWhenTheNextResultFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void craftMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.craftMarksTheChunkWhenTheNextResultFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void craftMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.craftMarksTheChunkWhenTheNextResultFailsWithAnError(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void itemPutInMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.itemPutInMarksTheChunkWhenTheNextResultFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void itemPutInMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.itemPutInMarksTheChunkWhenTheNextResultFailsWithAnError(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void itemTakenOutMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.itemTakenOutMarksTheChunkWhenTheNextResultFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void itemTakenOutMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.itemTakenOutMarksTheChunkWhenTheNextResultFailsWithAnError(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void clearMarksTheChunkWhenTheNextResultFails(GameTestHelper h) {
		TerminalSafetyChecks.clearMarksTheChunkWhenTheNextResultFails(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void clearMarksTheChunkWhenTheNextResultFailsWithAnError(GameTestHelper h) {
		TerminalSafetyChecks.clearMarksTheChunkWhenTheNextResultFailsWithAnError(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void loadingATerminalDoesNotMarkTheChunk(GameTestHelper h) {
		TerminalSafetyChecks.loadingATerminalDoesNotMarkTheChunk(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void loadingIntoAPlacedTerminalDoesNotMarkTheChunk(GameTestHelper h) {
		TerminalSafetyChecks.loadingIntoAPlacedTerminalDoesNotMarkTheChunk(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void gridChangesMarkTheChunkAfterAFailedLoad(GameTestHelper h) {
		TerminalSafetyChecks.gridChangesMarkTheChunkAfterAFailedLoad(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void errorInTheUpdateDoesNotStopLoading(GameTestHelper h) {
		TerminalSafetyChecks.errorInTheUpdateDoesNotStopLoading(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void normalCraftsAndGridChangesMarkTheChunk(GameTestHelper h) {
		TerminalSafetyChecks.normalCraftsAndGridChangesMarkTheChunk(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void clickTakesAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.clickTakesAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void shiftClickTakesAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.shiftClickTakesAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void numberKeyTakesAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.numberKeyTakesAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void qThrowsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.qThrowsAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void ctrlQThrowsIngredientsWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.ctrlQThrowsIngredientsWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void doubleClickTakesIngredientsWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.doubleClickTakesIngredientsWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void clickPutsAnIngredientInWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.clickPutsAnIngredientInWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void clickAddsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.clickAddsAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void dragPutsIngredientsInWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.dragPutsIngredientsInWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void clickSwapsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.clickSwapsAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void numberKeyPutsAnIngredientInWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.numberKeyPutsAnIngredientInWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void numberKeySwapsAnIngredientWhenAnErrorStopsTheUpdate(GameTestHelper h) {
		TerminalSafetyChecks.numberKeySwapsAnIngredientWhenAnErrorStopsTheUpdate(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void errorInTheUpdateStaysInTheGrid(GameTestHelper h) {
		TerminalSafetyChecks.errorInTheUpdateStaysInTheGrid(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void normalCrafts(GameTestHelper h) {
		TerminalSafetyChecks.normalCrafts(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void normalCraftWithAListenerThatChangesAnIngredient(GameTestHelper h) {
		TerminalSafetyChecks.normalCraftWithAListenerThatChangesAnIngredient(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void normalCtrlQ(GameTestHelper h) {
		TerminalSafetyChecks.normalCtrlQ(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void normalClicksWithoutRoom(GameTestHelper h) {
		TerminalSafetyChecks.normalClicksWithoutRoom(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void normalShiftCraftWithLittleRoom(GameTestHelper h) {
		TerminalSafetyChecks.normalShiftCraftWithLittleRoom(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void normalCraftWithBucketsAndRefill(GameTestHelper h) {
		TerminalSafetyChecks.normalCraftWithBucketsAndRefill(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void normalRecipeFill(GameTestHelper h) {
		TerminalSafetyChecks.normalRecipeFill(h);
	}
}
