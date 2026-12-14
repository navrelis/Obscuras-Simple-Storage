package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link StaleSlotChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class StaleSlotGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pullOneOntoCarriedSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.pullOneOntoCarriedSkipsSwappedSlot(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pullOverSeveralSlotsSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.pullOverSeveralSlotsSkipsSwappedSlot(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pullOverSeveralMembersSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.pullOverSeveralMembersSkipsSwappedSlot(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void componentsChangedOnTheSameItem(GameTestHelper h) {
		StaleSlotChecks.componentsChangedOnTheSameItem(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void keepLastUsesTheLiveCount(GameTestHelper h) {
		StaleSlotChecks.keepLastUsesTheLiveCount(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void recipeBookSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.recipeBookSkipsSwappedSlot(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void recipeFillSkipsSwappedSlot(GameTestHelper h) {
		StaleSlotChecks.recipeFillSkipsSwappedSlot(h);
	}
}
