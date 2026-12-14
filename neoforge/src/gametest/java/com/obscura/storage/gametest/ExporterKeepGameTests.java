package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link ExporterKeepChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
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
