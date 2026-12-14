package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link StaleSlotChecks}. */
@GameTestNamespace(StorageMod.modid)
public class StaleSlotGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void pullOneOntoCarriedSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.pullOneOntoCarriedSkipsSwappedSlot(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void pullOverSeveralSlotsSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.pullOverSeveralSlotsSkipsSwappedSlot(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void pullOverSeveralMembersSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.pullOverSeveralMembersSkipsSwappedSlot(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void componentsChangedOnTheSameItem(GameTestHelper h) {
		StaleSlotChecks.componentsChangedOnTheSameItem(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void keepLastUsesTheLiveCount(GameTestHelper h) {
		StaleSlotChecks.keepLastUsesTheLiveCount(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void recipeBookSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.recipeBookSkipsSwappedSlot(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void recipeFillSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.recipeFillSkipsSwappedSlot(h);
	}
}
