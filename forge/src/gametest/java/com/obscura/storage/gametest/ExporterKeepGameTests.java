package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link ExporterKeepChecks}. */
@GameTestNamespace(StorageMod.modid)
public class ExporterKeepGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void keepSixteenCoalInFurnaceRefillsAfterBurning(GameTestHelper h) {
		ExporterKeepChecks.keepSixteenCoalInFurnaceRefillsAfterBurning(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void keepHundredIntoChestAcrossTwoSlots(GameTestHelper h) {
		ExporterKeepChecks.keepHundredIntoChestAcrossTwoSlots(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void keepIntoRefusingTargetStops(GameTestHelper h) {
		ExporterKeepChecks.keepIntoRefusingTargetStops(h);
	}
}
