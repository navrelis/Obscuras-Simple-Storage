package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;

import com.obscura.storage.StorageMod;

/** See {@link ExporterKeepChecks}. */
@GameTestHolder(namespace = StorageMod.modid)
public class ExporterKeepGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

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
