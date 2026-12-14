package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link PolyFilterChecks}. */
public class PolyFilterGameTests {
	@GameTest(maxTicks = 100)
	public void polyFilterMatchesWhatTheChestHolds(GameTestHelper h) {
		PolyFilterChecks.polyFilterMatchesWhatTheChestHolds(h);
	}
}
