package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link TidyChecks}. */
public class TidyGameTests {
	@GameTest(maxTicks = 300)
	public void scatteredStacksGoHomeNothingLost(GameTestHelper h) {
		TidyChecks.scatteredStacksGoHomeNothingLost(h);
	}

	@GameTest(maxTicks = 300)
	public void dockedShulkerBoxIsLeftAlone(GameTestHelper h) {
		TidyChecks.dockedShulkerBoxIsLeftAlone(h);
	}

	@GameTest(maxTicks = 300)
	public void filingCabinetIsLeftAlone(GameTestHelper h) {
		TidyChecks.filingCabinetIsLeftAlone(h);
	}

	@GameTest(maxTicks = 300, environment = "simple_storage_remastered_gametest:tidy_label")
	public void labelledChestReceivesItsItems(GameTestHelper h) {
		TidyChecks.labelledChestReceivesItsItems(h);
	}

	@GameTest(maxTicks = 400, environment = "simple_storage_remastered_gametest:tidy_break")
	public void chestBrokenMidRunLosesNothing(GameTestHelper h) {
		TidyChecks.chestBrokenMidRunLosesNothing(h);
	}

	@GameTest(maxTicks = 400, environment = "simple_storage_remastered_gametest:tidy_stop")
	public void stopMidRunKeepsEverything(GameTestHelper h) {
		TidyChecks.stopMidRunKeepsEverything(h);
	}

	@GameTest(maxTicks = 400, environment = "simple_storage_remastered_gametest:tidy_config")
	public void cooldownSwitchAndPermissions(GameTestHelper h) {
		TidyChecks.cooldownSwitchAndPermissions(h);
	}

	@GameTest(maxTicks = 400, environment = "simple_storage_remastered_gametest:tidy_rate")
	public void movesPerTickIsRespected(GameTestHelper h) {
		TidyChecks.movesPerTickIsRespected(h);
	}
}
