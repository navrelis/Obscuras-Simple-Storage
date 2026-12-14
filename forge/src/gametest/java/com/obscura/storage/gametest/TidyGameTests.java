package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link TidyChecks}. */
@GameTestNamespace(StorageMod.modid)
public class TidyGameTests {
	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void scatteredStacksGoHomeNothingLost(GameTestHelper h) {
		TidyChecks.scatteredStacksGoHomeNothingLost(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void dockedShulkerBoxIsLeftAlone(GameTestHelper h) {
		TidyChecks.dockedShulkerBoxIsLeftAlone(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void filingCabinetIsLeftAlone(GameTestHelper h) {
		TidyChecks.filingCabinetIsLeftAlone(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300, environment = "tidy_label")
	public void labelledChestReceivesItsItems(GameTestHelper h) {
		TidyChecks.labelledChestReceivesItsItems(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400, environment = "tidy_break")
	public void chestBrokenMidRunLosesNothing(GameTestHelper h) {
		TidyChecks.chestBrokenMidRunLosesNothing(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400, environment = "tidy_stop")
	public void stopMidRunKeepsEverything(GameTestHelper h) {
		TidyChecks.stopMidRunKeepsEverything(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400, environment = "tidy_config")
	public void cooldownSwitchAndPermissions(GameTestHelper h) {
		TidyChecks.cooldownSwitchAndPermissions(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400, environment = "tidy_rate")
	public void movesPerTickIsRespected(GameTestHelper h) {
		TidyChecks.movesPerTickIsRespected(h);
	}
}
