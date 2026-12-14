package com.obscura.storage.gametest;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link OpenCrateChecks}. */
@GameTestNamespace(StorageMod.modid)
public class OpenCrateGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void twoCratesOneEntityCommit(GameTestHelper h) {
		OpenCrateChecks.twoCratesOneEntityCommit(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void twoCratesOneEntityThroughANetwork(GameTestHelper h) {
		OpenCrateChecks.twoCratesOneEntityThroughANetwork(h);
	}
	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void unloadListenerFailsAfterATake(GameTestHelper h) {
		OpenCrateChecks.unloadListenerFailsAfterATake(h);
	}
}
