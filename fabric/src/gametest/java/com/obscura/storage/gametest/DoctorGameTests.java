package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link DoctorChecks}. */
public class DoctorGameTests {
	@GameTest(maxTicks = 400)
	public void doctorAtReportsNetwork(GameTestHelper h) {
		DoctorChecks.doctorAtReportsNetwork(h);
	}

	@GameTest(maxTicks = 400)
	public void doctorExportWritesFiles(GameTestHelper h) {
		DoctorChecks.doctorExportWritesFiles(h);
	}

	@GameTest(maxTicks = 300)
	public void doctorBlockExplains(GameTestHelper h) {
		DoctorChecks.doctorBlockExplains(h);
	}

	@GameTest(maxTicks = 400, environment = "simple_storage_remastered_gametest:doctor_cap")
	public void doctorCapSkipsOverCap(GameTestHelper h) {
		DoctorChecks.doctorCapSkipsOverCap(h);
	}
}
