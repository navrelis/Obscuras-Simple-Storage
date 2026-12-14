package com.obscura.storage.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link Upgrade1201Checks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class Upgrade1201GameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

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
