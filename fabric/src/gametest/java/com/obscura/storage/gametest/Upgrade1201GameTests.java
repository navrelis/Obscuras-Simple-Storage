package com.obscura.storage.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link Upgrade1201Checks}. */
public class Upgrade1201GameTests {
	@GameTest(maxTicks = 20)
	public void dockBoxLoads(GameTestHelper h) {
		Upgrade1201Checks.dockBoxLoads(h);
	}

	@GameTest(maxTicks = 20)
	public void filingCabinetLoads(GameTestHelper h) {
		Upgrade1201Checks.filingCabinetLoads(h);
	}

	@GameTest(maxTicks = 20)
	public void hopperAndEmitterFiltersLoad(GameTestHelper h) {
		Upgrade1201Checks.hopperAndEmitterFiltersLoad(h);
	}

	@GameTest(maxTicks = 20)
	public void craftingTerminalLoads(GameTestHelper h) {
		Upgrade1201Checks.craftingTerminalLoads(h);
	}

	@GameTest(maxTicks = 20)
	public void paintedAndRenamedBlockEntitiesLoad(GameTestHelper h) {
		Upgrade1201Checks.paintedAndRenamedBlockEntitiesLoad(h);
	}

	@GameTest(maxTicks = 40)
	public void paintedVariantsLoad(GameTestHelper h) {
		Upgrade1201Checks.paintedVariantsLoad(h);
	}

	@GameTest(maxTicks = 60)
	public void filteredConnectorDropsItsFilters(GameTestHelper h) {
		Upgrade1201Checks.filteredConnectorDropsItsFilters(h);
	}

	@GameTest(maxTicks = 20)
	public void savedDataLoads(GameTestHelper h) {
		Upgrade1201Checks.savedDataLoads(h);
	}

	@GameTest(maxTicks = 20)
	public void itemSettingsLoad(GameTestHelper h) {
		Upgrade1201Checks.itemSettingsLoad(h);
	}
}
