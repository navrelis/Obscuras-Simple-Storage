package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link HopperChecks}. */
public class HopperGameTests {
	@GameTest(maxTicks = 200)
	public void normalModeMovesOneItemPerCooldown(GameTestHelper h) {
		HopperChecks.normalModeMovesOneItemPerCooldown(h);
	}

	@GameTest(maxTicks = 300)
	public void keepStockStopsAtAmount(GameTestHelper h) {
		HopperChecks.keepStockStopsAtAmount(h);
	}

	@GameTest(maxTicks = 300)
	public void pulseMovesAmountPerRisingEdge(GameTestHelper h) {
		HopperChecks.pulseMovesAmountPerRisingEdge(h);
	}

	@GameTest(maxTicks = 200)
	public void pulseNineIronIntoCrafterGivesOnePerSlot(GameTestHelper h) {
		HopperChecks.pulseNineIronIntoCrafterGivesOnePerSlot(h);
	}

	@GameTest(maxTicks = 300)
	public void conditionFilterDamagedTools(GameTestHelper h) {
		HopperChecks.conditionFilterDamagedTools(h);
	}

	@GameTest(maxTicks = 300)
	public void conditionFilterFuel(GameTestHelper h) {
		HopperChecks.conditionFilterFuel(h);
	}

	@GameTest(maxTicks = 300)
	public void savedStateSurvivesReloadWithoutPulsing(GameTestHelper h) {
		HopperChecks.savedStateSurvivesReloadWithoutPulsing(h);
	}
}
