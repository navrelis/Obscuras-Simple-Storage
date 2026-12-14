package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link RemovedBlockChecks}. */
@GameTestNamespace(StorageMod.modid)
public class RemovedBlockGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void keepStockBoxTakenAwayAndPutBack(GameTestHelper h) {
		RemovedBlockChecks.keepStockBoxTakenAwayAndPutBack(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void keepStockBoxReplacedInOneTick(GameTestHelper h) {
		RemovedBlockChecks.keepStockBoxReplacedInOneTick(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void keepStockOneInventoryNetworkBoxReplaced(GameTestHelper h) {
		RemovedBlockChecks.keepStockOneInventoryNetworkBoxReplaced(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void keepStockLargerNetworkBoxReplaced(GameTestHelper h) {
		RemovedBlockChecks.keepStockLargerNetworkBoxReplaced(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void pulseAfterBoxReplaced(GameTestHelper h) {
		RemovedBlockChecks.pulseAfterBoxReplaced(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void takeInTheTickTheBoxWasBroken(GameTestHelper h) {
		RemovedBlockChecks.takeInTheTickTheBoxWasBroken(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void takeThroughAFilterInTheTickTheBoxWasBroken(GameTestHelper h) {
		RemovedBlockChecks.takeThroughAFilterInTheTickTheBoxWasBroken(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void takeInTheTickTheBoxWasReplaced(GameTestHelper h) {
		RemovedBlockChecks.takeInTheTickTheBoxWasReplaced(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void insertInTheTickTheBoxWasBroken(GameTestHelper h) {
		RemovedBlockChecks.insertInTheTickTheBoxWasBroken(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void hopperInTheTickItsSourceWasBroken(GameTestHelper h) {
		RemovedBlockChecks.hopperInTheTickItsSourceWasBroken(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void pulseInTheTickItsSourceWasBroken(GameTestHelper h) {
		RemovedBlockChecks.pulseInTheTickItsSourceWasBroken(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void hopperInTheTickItsTargetWasBroken(GameTestHelper h) {
		RemovedBlockChecks.hopperInTheTickItsTargetWasBroken(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void insertInTheTickHalfTheDoubleChestWasRemoved(GameTestHelper h) {
		RemovedBlockChecks.insertInTheTickHalfTheDoubleChestWasRemoved(h);
	}
}
