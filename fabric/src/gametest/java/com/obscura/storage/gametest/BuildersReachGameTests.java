package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link BuildersReachChecks}. */
public class BuildersReachGameTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void pickBlockFromStorage(GameTestHelper h) {
		BuildersReachChecks.pickBlockFromStorage(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void terminalReachCountsOnlyBoundTerminals(GameTestHelper h) {
		BuildersReachChecks.terminalReachCountsOnlyBoundTerminals(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void validatedHitKeepsPlausibleClientHit(GameTestHelper h) {
		BuildersReachChecks.validatedHitKeepsPlausibleClientHit(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void pickBlockSwapsWithFullHotbar(GameTestHelper h) {
		BuildersReachChecks.pickBlockSwapsWithFullHotbar(h);
	}
}
