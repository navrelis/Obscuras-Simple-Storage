package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link RedstoneChecks}. */
public class RedstoneGameTests {
	@GameTest(maxTicks = 900)
	public void levelEmitterAnalogSignal(GameTestHelper h) {
		RedstoneChecks.levelEmitterAnalogSignal(h);
	}

	@GameTest(maxTicks = 100)
	public void levelEmitterAnalogModeIsSaved(GameTestHelper h) {
		RedstoneChecks.levelEmitterAnalogModeIsSaved(h);
	}

	@GameTest(maxTicks = 500)
	public void connectorComparatorReadsNetworkFill(GameTestHelper h) {
		RedstoneChecks.connectorComparatorReadsNetworkFill(h);
	}

	@GameTest(maxTicks = 500)
	public void interfaceComparatorReadsNetworkFill(GameTestHelper h) {
		RedstoneChecks.interfaceComparatorReadsNetworkFill(h);
	}

	@GameTest(maxTicks = 200)
	public void filingCabinetComparator(GameTestHelper h) {
		RedstoneChecks.filingCabinetComparator(h);
	}

	@GameTest(maxTicks = 300)
	public void openCrateComparator(GameTestHelper h) {
		RedstoneChecks.openCrateComparator(h);
	}
}
