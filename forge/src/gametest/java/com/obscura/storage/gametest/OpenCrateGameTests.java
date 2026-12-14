package com.obscura.storage.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;

import com.obscura.storage.StorageMod;

/** See {@link OpenCrateChecks}. */
@GameTestHolder(namespace = StorageMod.modid)
public class OpenCrateGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void twoCratesOneEntityCommit(GameTestHelper h) {
		OpenCrateChecks.twoCratesOneEntityCommit(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void twoCratesOneEntityThroughANetwork(GameTestHelper h) {
		OpenCrateChecks.twoCratesOneEntityThroughANetwork(h);
	}
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void unloadListenerFailsAfterATake(GameTestHelper h) {
		OpenCrateChecks.unloadListenerFailsAfterATake(h);
	}
}
