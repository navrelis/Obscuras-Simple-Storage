package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link ExporterKeepChecks}. */
public class ExporterKeepGameTests {
	@GameTest(maxTicks = 400)
	public void keepSixteenCoalInFurnaceRefillsAfterBurning(GameTestHelper h) {
		ExporterKeepChecks.keepSixteenCoalInFurnaceRefillsAfterBurning(h);
	}

	@GameTest(maxTicks = 400)
	public void keepHundredIntoChestAcrossTwoSlots(GameTestHelper h) {
		ExporterKeepChecks.keepHundredIntoChestAcrossTwoSlots(h);
	}

	@GameTest(maxTicks = 300)
	public void keepIntoRefusingTargetStops(GameTestHelper h) {
		ExporterKeepChecks.keepIntoRefusingTargetStops(h);
	}
}
