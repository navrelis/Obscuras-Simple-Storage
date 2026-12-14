package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link ExporterKeepChecks}. */
public class ExporterKeepGameTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void keepSixteenCoalInFurnaceRefillsAfterBurning(GameTestHelper h) {
		ExporterKeepChecks.keepSixteenCoalInFurnaceRefillsAfterBurning(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void keepHundredIntoChestAcrossTwoSlots(GameTestHelper h) {
		ExporterKeepChecks.keepHundredIntoChestAcrossTwoSlots(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void keepIntoRefusingTargetStops(GameTestHelper h) {
		ExporterKeepChecks.keepIntoRefusingTargetStops(h);
	}
}
