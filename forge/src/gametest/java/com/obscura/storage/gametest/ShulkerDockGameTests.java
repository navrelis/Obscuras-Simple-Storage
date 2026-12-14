package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link ShulkerDockChecks}. */
@GameTestNamespace(StorageMod.modid)
public class ShulkerDockGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void handInsertSwapTakeOut(GameTestHelper h) {
		ShulkerDockChecks.handInsertSwapTakeOut(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void offHandAndSneak(GameTestHelper h) {
		ShulkerDockChecks.offHandAndSneak(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void creativeMovesTheBoxNeverCopies(GameTestHelper h) {
		ShulkerDockChecks.creativeMovesTheBoxNeverCopies(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void networkReadsAndWritesTheBox(GameTestHelper h) {
		ShulkerDockChecks.networkReadsAndWritesTheBox(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void takeOutWhileNetworkAttachedNoDupe(GameTestHelper h) {
		ShulkerDockChecks.takeOutWhileNetworkAttachedNoDupe(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void breakingDropsDockAndBoxWithContents(GameTestHelper h) {
		ShulkerDockChecks.breakingDropsDockAndBoxWithContents(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void explosionDropsDockAndBoxWithContents(GameTestHelper h) {
		ShulkerDockChecks.explosionDropsDockAndBoxWithContents(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void saveLoadRoundTrip(GameTestHelper h) {
		ShulkerDockChecks.saveLoadRoundTrip(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void containerRules(GameTestHelper h) {
		ShulkerDockChecks.containerRules(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void lootBoxRefused(GameTestHelper h) {
		ShulkerDockChecks.lootBoxRefused(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void comparatorValues(GameTestHelper h) {
		ShulkerDockChecks.comparatorValues(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void frameLabelOnDock(GameTestHelper h) {
		ShulkerDockChecks.frameLabelOnDock(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void recipeTagsAndLoot(GameTestHelper h) {
		ShulkerDockChecks.recipeTagsAndLoot(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 20)
	public void blockstateVariantsResolve(GameTestHelper h) {
		ShulkerDockChecks.blockstateVariantsResolve(h);
	}
}
