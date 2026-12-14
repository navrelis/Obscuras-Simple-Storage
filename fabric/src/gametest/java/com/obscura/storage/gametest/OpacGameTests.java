package com.obscura.storage.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link OpacChecks}. */
public class OpacGameTests {
	@GameTest(maxTicks = 100)
	public void withoutOpacNoClaimChecks(GameTestHelper h) {
		OpacChecks.withoutOpacNoClaimChecks(h);
	}
}
