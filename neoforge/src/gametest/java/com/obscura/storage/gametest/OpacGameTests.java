package com.obscura.storage.gametest;

import net.minecraft.gametest.framework.GameTestHelper;

import com.obscura.storage.StorageMod;

/** See {@link OpacChecks}. */
public class OpacGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void withoutOpacNoClaimChecks(GameTestHelper h) {
		OpacChecks.withoutOpacNoClaimChecks(h);
	}
}
