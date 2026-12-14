package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;

import com.obscura.storage.StorageMod;

/** See {@link RedstoneChecks}. */
@GameTestHolder(namespace = StorageMod.modid)
public class RedstoneGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900)
	public void levelEmitterAnalogSignal(GameTestHelper h) {
		RedstoneChecks.levelEmitterAnalogSignal(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void levelEmitterAnalogModeIsSaved(GameTestHelper h) {
		RedstoneChecks.levelEmitterAnalogModeIsSaved(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 500)
	public void connectorComparatorReadsNetworkFill(GameTestHelper h) {
		RedstoneChecks.connectorComparatorReadsNetworkFill(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 500)
	public void interfaceComparatorReadsNetworkFill(GameTestHelper h) {
		RedstoneChecks.interfaceComparatorReadsNetworkFill(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void filingCabinetComparator(GameTestHelper h) {
		RedstoneChecks.filingCabinetComparator(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void openCrateComparator(GameTestHelper h) {
		RedstoneChecks.openCrateComparator(h);
	}
}
