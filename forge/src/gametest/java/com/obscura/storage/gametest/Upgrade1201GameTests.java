package com.obscura.storage.gametest;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link Upgrade1201Checks}. */
@GameTestNamespace(StorageMod.modid)
public class Upgrade1201GameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void dockBoxLoads(GameTestHelper h) {
		Upgrade1201Checks.dockBoxLoads(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void filingCabinetLoads(GameTestHelper h) {
		Upgrade1201Checks.filingCabinetLoads(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void hopperAndEmitterFiltersLoad(GameTestHelper h) {
		Upgrade1201Checks.hopperAndEmitterFiltersLoad(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void craftingTerminalLoads(GameTestHelper h) {
		Upgrade1201Checks.craftingTerminalLoads(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void paintedAndRenamedBlockEntitiesLoad(GameTestHelper h) {
		Upgrade1201Checks.paintedAndRenamedBlockEntitiesLoad(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void paintedVariantsLoad(GameTestHelper h) {
		Upgrade1201Checks.paintedVariantsLoad(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 60)
	public void filteredConnectorDropsItsFilters(GameTestHelper h) {
		Upgrade1201Checks.filteredConnectorDropsItsFilters(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void savedDataLoads(GameTestHelper h) {
		Upgrade1201Checks.savedDataLoads(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void itemSettingsLoad(GameTestHelper h) {
		Upgrade1201Checks.itemSettingsLoad(h);
	}
}
