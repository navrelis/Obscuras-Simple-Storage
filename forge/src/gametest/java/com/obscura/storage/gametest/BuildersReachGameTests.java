package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link BuildersReachChecks}. */
@GameTestNamespace(StorageMod.modid)
public class BuildersReachGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void pickBlockFromStorage(GameTestHelper h) {
		BuildersReachChecks.pickBlockFromStorage(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void terminalReachCountsOnlyBoundTerminals(GameTestHelper h) {
		BuildersReachChecks.terminalReachCountsOnlyBoundTerminals(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void validatedHitKeepsPlausibleClientHit(GameTestHelper h) {
		BuildersReachChecks.validatedHitKeepsPlausibleClientHit(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void pickBlockSwapsWithFullHotbar(GameTestHelper h) {
		BuildersReachChecks.pickBlockSwapsWithFullHotbar(h);
	}
}
