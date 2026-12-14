package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link DoctorChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class DoctorGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void doctorAtReportsNetwork(GameTestHelper h) {
		DoctorChecks.doctorAtReportsNetwork(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void doctorExportWritesFiles(GameTestHelper h) {
		DoctorChecks.doctorExportWritesFiles(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void doctorBlockExplains(GameTestHelper h) {
		DoctorChecks.doctorBlockExplains(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "doctor_cap")
	public void doctorCapSkipsOverCap(GameTestHelper h) {
		DoctorChecks.doctorCapSkipsOverCap(h);
	}
}
