package com.obscura.storage.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link Upgrade1201Checks}. */
public class Upgrade1201GameTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void dockBoxLoads(GameTestHelper h) {
		Upgrade1201Checks.dockBoxLoads(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void filingCabinetLoads(GameTestHelper h) {
		Upgrade1201Checks.filingCabinetLoads(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void hopperAndEmitterFiltersLoad(GameTestHelper h) {
		Upgrade1201Checks.hopperAndEmitterFiltersLoad(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void craftingTerminalLoads(GameTestHelper h) {
		Upgrade1201Checks.craftingTerminalLoads(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void paintedAndRenamedBlockEntitiesLoad(GameTestHelper h) {
		Upgrade1201Checks.paintedAndRenamedBlockEntitiesLoad(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 40)
	public void paintedVariantsLoad(GameTestHelper h) {
		Upgrade1201Checks.paintedVariantsLoad(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 60)
	public void filteredConnectorDropsItsFilters(GameTestHelper h) {
		Upgrade1201Checks.filteredConnectorDropsItsFilters(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void savedDataLoads(GameTestHelper h) {
		Upgrade1201Checks.savedDataLoads(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void itemSettingsLoad(GameTestHelper h) {
		Upgrade1201Checks.itemSettingsLoad(h);
	}
}
