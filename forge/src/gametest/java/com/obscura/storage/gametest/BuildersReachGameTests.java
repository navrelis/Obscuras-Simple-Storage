package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;

import com.obscura.storage.StorageMod;

/** See {@link BuildersReachChecks}. */
@GameTestHolder(namespace = StorageMod.modid)
public class BuildersReachGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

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
