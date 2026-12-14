package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link HopperChecks}. */
public class HopperGameTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void normalModeMovesOneItemPerCooldown(GameTestHelper h) {
		HopperChecks.normalModeMovesOneItemPerCooldown(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void keepStockStopsAtAmount(GameTestHelper h) {
		HopperChecks.keepStockStopsAtAmount(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void pulseMovesAmountPerRisingEdge(GameTestHelper h) {
		HopperChecks.pulseMovesAmountPerRisingEdge(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void pulseNineIronIntoCrafterGivesOnePerSlot(GameTestHelper h) {
		HopperChecks.pulseNineIronIntoCrafterGivesOnePerSlot(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void conditionFilterDamagedTools(GameTestHelper h) {
		HopperChecks.conditionFilterDamagedTools(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void conditionFilterFuel(GameTestHelper h) {
		HopperChecks.conditionFilterFuel(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void savedStateSurvivesReloadWithoutPulsing(GameTestHelper h) {
		HopperChecks.savedStateSurvivesReloadWithoutPulsing(h);
	}
}
