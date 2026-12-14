package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link ShulkerDockChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class ShulkerDockGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void handInsertSwapTakeOut(GameTestHelper h) {
		ShulkerDockChecks.handInsertSwapTakeOut(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void offHandAndSneak(GameTestHelper h) {
		ShulkerDockChecks.offHandAndSneak(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void creativeMovesTheBoxNeverCopies(GameTestHelper h) {
		ShulkerDockChecks.creativeMovesTheBoxNeverCopies(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void networkReadsAndWritesTheBox(GameTestHelper h) {
		ShulkerDockChecks.networkReadsAndWritesTheBox(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void takeOutWhileNetworkAttachedNoDupe(GameTestHelper h) {
		ShulkerDockChecks.takeOutWhileNetworkAttachedNoDupe(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void breakingDropsDockAndBoxWithContents(GameTestHelper h) {
		ShulkerDockChecks.breakingDropsDockAndBoxWithContents(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void explosionDropsDockAndBoxWithContents(GameTestHelper h) {
		ShulkerDockChecks.explosionDropsDockAndBoxWithContents(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void saveLoadRoundTrip(GameTestHelper h) {
		ShulkerDockChecks.saveLoadRoundTrip(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void containerRules(GameTestHelper h) {
		ShulkerDockChecks.containerRules(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void lootBoxRefused(GameTestHelper h) {
		ShulkerDockChecks.lootBoxRefused(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void comparatorValues(GameTestHelper h) {
		ShulkerDockChecks.comparatorValues(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void frameLabelOnDock(GameTestHelper h) {
		ShulkerDockChecks.frameLabelOnDock(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void recipeTagsAndLoot(GameTestHelper h) {
		ShulkerDockChecks.recipeTagsAndLoot(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20)
	public void blockstateVariantsResolve(GameTestHelper h) {
		ShulkerDockChecks.blockstateVariantsResolve(h);
	}
}
