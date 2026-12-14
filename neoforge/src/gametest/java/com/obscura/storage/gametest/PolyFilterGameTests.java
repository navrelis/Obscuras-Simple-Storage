package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTestHelper;

import com.obscura.storage.StorageMod;

/** See {@link PolyFilterChecks}. */
public class PolyFilterGameTests {
	@GameTest(template = GameTestUtil.EMPTY_STRUCTURE)
	public void polyFilterMatchesWhatTheChestHolds(GameTestHelper h) {
		PolyFilterChecks.polyFilterMatchesWhatTheChestHolds(h);
	}
}
