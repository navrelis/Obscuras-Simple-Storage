package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link PolyFilterChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class PolyFilterGameTests {
	@GameTest(template = GameTestUtil.EMPTY_STRUCTURE)
	public void polyFilterMatchesWhatTheChestHolds(GameTestHelper h) {
		PolyFilterChecks.polyFilterMatchesWhatTheChestHolds(h);
	}
}
