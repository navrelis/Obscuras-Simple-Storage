package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link DoctorChecks}. */
public class DoctorGameTests implements FabricGameTest {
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
