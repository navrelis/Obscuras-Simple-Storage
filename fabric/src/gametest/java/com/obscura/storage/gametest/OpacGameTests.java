package com.obscura.storage.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link OpacChecks}. */
public class OpacGameTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void withoutOpacNoClaimChecks(GameTestHelper h) {
		OpacChecks.withoutOpacNoClaimChecks(h);
	}
}
