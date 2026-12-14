package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link StaleSlotChecks}. */
public class StaleSlotGameTests {
	@GameTest(maxTicks = 100)
	public void pullOneOntoCarriedSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.pullOneOntoCarriedSkipsSwappedSlot(h);
	}

	@GameTest(maxTicks = 100)
	public void pullOverSeveralSlotsSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.pullOverSeveralSlotsSkipsSwappedSlot(h);
	}

	@GameTest(maxTicks = 100)
	public void pullOverSeveralMembersSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.pullOverSeveralMembersSkipsSwappedSlot(h);
	}

	@GameTest(maxTicks = 100)
	public void componentsChangedOnTheSameItem(GameTestHelper h) {
		StaleSlotChecks.componentsChangedOnTheSameItem(h);
	}

	@GameTest(maxTicks = 100)
	public void keepLastUsesTheLiveCount(GameTestHelper h) {
		StaleSlotChecks.keepLastUsesTheLiveCount(h);
	}

	@GameTest(maxTicks = 100)
	public void recipeBookSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.recipeBookSkipsSwappedSlot(h);
	}

	@GameTest(maxTicks = 100)
	public void recipeFillSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.recipeFillSkipsSwappedSlot(h);
	}
}
