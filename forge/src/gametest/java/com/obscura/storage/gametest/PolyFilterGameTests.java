package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link PolyFilterChecks}. */
@GameTestNamespace(StorageMod.modid)
public class PolyFilterGameTests {
	@GameTest(structure = GameTestUtil.EMPTY_STRUCTURE)
	public void polyFilterMatchesWhatTheChestHolds(GameTestHelper h) {
		PolyFilterChecks.polyFilterMatchesWhatTheChestHolds(h);
	}
}
