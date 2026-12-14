package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link DoctorChecks}. */
@GameTestNamespace(StorageMod.modid)
public class DoctorGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void doctorAtReportsNetwork(GameTestHelper h) {
		DoctorChecks.doctorAtReportsNetwork(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void doctorExportWritesFiles(GameTestHelper h) {
		DoctorChecks.doctorExportWritesFiles(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void doctorBlockExplains(GameTestHelper h) {
		DoctorChecks.doctorBlockExplains(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400, environment = "doctor_cap")
	public void doctorCapSkipsOverCap(GameTestHelper h) {
		DoctorChecks.doctorCapSkipsOverCap(h);
	}
}
