package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link TidyChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class TidyGameTests {
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void scatteredStacksGoHomeNothingLost(GameTestHelper h) {
		TidyChecks.scatteredStacksGoHomeNothingLost(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void dockedShulkerBoxIsLeftAlone(GameTestHelper h) {
		TidyChecks.dockedShulkerBoxIsLeftAlone(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void filingCabinetIsLeftAlone(GameTestHelper h) {
		TidyChecks.filingCabinetIsLeftAlone(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300, batch = "tidy_label")
	public void labelledChestReceivesItsItems(GameTestHelper h) {
		TidyChecks.labelledChestReceivesItsItems(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "tidy_break")
	public void chestBrokenMidRunLosesNothing(GameTestHelper h) {
		TidyChecks.chestBrokenMidRunLosesNothing(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "tidy_stop")
	public void stopMidRunKeepsEverything(GameTestHelper h) {
		TidyChecks.stopMidRunKeepsEverything(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "tidy_config")
	public void cooldownSwitchAndPermissions(GameTestHelper h) {
		TidyChecks.cooldownSwitchAndPermissions(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "tidy_rate")
	public void movesPerTickIsRespected(GameTestHelper h) {
		TidyChecks.movesPerTickIsRespected(h);
	}
}
