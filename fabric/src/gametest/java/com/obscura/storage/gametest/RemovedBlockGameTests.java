package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link RemovedBlockChecks}. */
public class RemovedBlockGameTests {
	@GameTest(maxTicks = 400)
	public void keepStockBoxTakenAwayAndPutBack(GameTestHelper h) {
		RemovedBlockChecks.keepStockBoxTakenAwayAndPutBack(h);
	}

	@GameTest(maxTicks = 400)
	public void keepStockBoxReplacedInOneTick(GameTestHelper h) {
		RemovedBlockChecks.keepStockBoxReplacedInOneTick(h);
	}

	@GameTest(maxTicks = 400)
	public void keepStockOneInventoryNetworkBoxReplaced(GameTestHelper h) {
		RemovedBlockChecks.keepStockOneInventoryNetworkBoxReplaced(h);
	}

	@GameTest(maxTicks = 400)
	public void keepStockLargerNetworkBoxReplaced(GameTestHelper h) {
		RemovedBlockChecks.keepStockLargerNetworkBoxReplaced(h);
	}

	@GameTest(maxTicks = 300)
	public void pulseAfterBoxReplaced(GameTestHelper h) {
		RemovedBlockChecks.pulseAfterBoxReplaced(h);
	}

	@GameTest(maxTicks = 100)
	public void takeInTheTickTheBoxWasBroken(GameTestHelper h) {
		RemovedBlockChecks.takeInTheTickTheBoxWasBroken(h);
	}

	@GameTest(maxTicks = 100)
	public void takeThroughAFilterInTheTickTheBoxWasBroken(GameTestHelper h) {
		RemovedBlockChecks.takeThroughAFilterInTheTickTheBoxWasBroken(h);
	}

	@GameTest(maxTicks = 100)
	public void takeInTheTickTheBoxWasReplaced(GameTestHelper h) {
		RemovedBlockChecks.takeInTheTickTheBoxWasReplaced(h);
	}

	@GameTest(maxTicks = 100)
	public void insertInTheTickTheBoxWasBroken(GameTestHelper h) {
		RemovedBlockChecks.insertInTheTickTheBoxWasBroken(h);
	}

	@GameTest(maxTicks = 200)
	public void hopperInTheTickItsSourceWasBroken(GameTestHelper h) {
		RemovedBlockChecks.hopperInTheTickItsSourceWasBroken(h);
	}

	@GameTest(maxTicks = 200)
	public void pulseInTheTickItsSourceWasBroken(GameTestHelper h) {
		RemovedBlockChecks.pulseInTheTickItsSourceWasBroken(h);
	}

	@GameTest(maxTicks = 200)
	public void hopperInTheTickItsTargetWasBroken(GameTestHelper h) {
		RemovedBlockChecks.hopperInTheTickItsTargetWasBroken(h);
	}

	@GameTest(maxTicks = 100)
	public void insertInTheTickHalfTheDoubleChestWasRemoved(GameTestHelper h) {
		RemovedBlockChecks.insertInTheTickHalfTheDoubleChestWasRemoved(h);
	}
}
