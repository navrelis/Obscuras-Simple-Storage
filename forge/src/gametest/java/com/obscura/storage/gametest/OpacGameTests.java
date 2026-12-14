package com.obscura.storage.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link OpacChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class OpacGameTests {

	@GameTest(template = GameTestUtil.EMPTY, timeoutTicks = 100, batch = "opac")
	public void withoutOpacNoClaimChecks(GameTestHelper h) {
		OpacChecks.withoutOpacNoClaimChecks(h);
	}
}
