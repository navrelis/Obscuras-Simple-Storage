package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link RedstoneChecks}. */
@GameTestNamespace(StorageMod.modid)
public class RedstoneGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 900)
	public void levelEmitterAnalogSignal(GameTestHelper h) {
		RedstoneChecks.levelEmitterAnalogSignal(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void levelEmitterAnalogModeIsSaved(GameTestHelper h) {
		RedstoneChecks.levelEmitterAnalogModeIsSaved(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 500)
	public void connectorComparatorReadsNetworkFill(GameTestHelper h) {
		RedstoneChecks.connectorComparatorReadsNetworkFill(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 500)
	public void interfaceComparatorReadsNetworkFill(GameTestHelper h) {
		RedstoneChecks.interfaceComparatorReadsNetworkFill(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void filingCabinetComparator(GameTestHelper h) {
		RedstoneChecks.filingCabinetComparator(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void openCrateComparator(GameTestHelper h) {
		RedstoneChecks.openCrateComparator(h);
	}
}
