package com.obscura.storage.gametest;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link OpacChecks}. */
@GameTestNamespace(StorageMod.modid)
public class OpacGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void withoutOpacNoClaimChecks(GameTestHelper h) {
		OpacChecks.withoutOpacNoClaimChecks(h);
	}
}
