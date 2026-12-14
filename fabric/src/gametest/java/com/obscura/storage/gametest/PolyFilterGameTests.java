package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link PolyFilterChecks}. */
public class PolyFilterGameTests implements FabricGameTest {
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void polyFilterMatchesWhatTheChestHolds(GameTestHelper h) {
		PolyFilterChecks.polyFilterMatchesWhatTheChestHolds(h);
	}
}
