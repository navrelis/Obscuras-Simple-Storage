package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link ShulkerDockChecks}. */
public class ShulkerDockGameTests {
	@GameTest(maxTicks = 100)
	public void handInsertSwapTakeOut(GameTestHelper h) {
		ShulkerDockChecks.handInsertSwapTakeOut(h);
	}

	@GameTest(maxTicks = 100)
	public void offHandAndSneak(GameTestHelper h) {
		ShulkerDockChecks.offHandAndSneak(h);
	}

	@GameTest(maxTicks = 100)
	public void creativeMovesTheBoxNeverCopies(GameTestHelper h) {
		ShulkerDockChecks.creativeMovesTheBoxNeverCopies(h);
	}

	@GameTest(maxTicks = 200)
	public void networkReadsAndWritesTheBox(GameTestHelper h) {
		ShulkerDockChecks.networkReadsAndWritesTheBox(h);
	}

	@GameTest(maxTicks = 200)
	public void takeOutWhileNetworkAttachedNoDupe(GameTestHelper h) {
		ShulkerDockChecks.takeOutWhileNetworkAttachedNoDupe(h);
	}

	@GameTest(maxTicks = 100)
	public void breakingDropsDockAndBoxWithContents(GameTestHelper h) {
		ShulkerDockChecks.breakingDropsDockAndBoxWithContents(h);
	}

	@GameTest(maxTicks = 100)
	public void explosionDropsDockAndBoxWithContents(GameTestHelper h) {
		ShulkerDockChecks.explosionDropsDockAndBoxWithContents(h);
	}

	@GameTest(maxTicks = 100)
	public void saveLoadRoundTrip(GameTestHelper h) {
		ShulkerDockChecks.saveLoadRoundTrip(h);
	}

	@GameTest(maxTicks = 100)
	public void containerRules(GameTestHelper h) {
		ShulkerDockChecks.containerRules(h);
	}

	@GameTest(maxTicks = 100)
	public void lootBoxRefused(GameTestHelper h) {
		ShulkerDockChecks.lootBoxRefused(h);
	}

	@GameTest(maxTicks = 100)
	public void comparatorValues(GameTestHelper h) {
		ShulkerDockChecks.comparatorValues(h);
	}

	@GameTest(maxTicks = 300)
	public void frameLabelOnDock(GameTestHelper h) {
		ShulkerDockChecks.frameLabelOnDock(h);
	}

	@GameTest(maxTicks = 20)
	public void recipeTagsAndLoot(GameTestHelper h) {
		ShulkerDockChecks.recipeTagsAndLoot(h);
	}

	@GameTest(maxTicks = 20)
	public void blockstateVariantsResolve(GameTestHelper h) {
		ShulkerDockChecks.blockstateVariantsResolve(h);
	}
}
