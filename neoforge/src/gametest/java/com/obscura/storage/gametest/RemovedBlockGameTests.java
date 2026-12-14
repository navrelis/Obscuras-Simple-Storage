package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link RemovedBlockChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class RemovedBlockGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void keepStockBoxTakenAwayAndPutBack(GameTestHelper h) {
		RemovedBlockChecks.keepStockBoxTakenAwayAndPutBack(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void keepStockBoxReplacedInOneTick(GameTestHelper h) {
		RemovedBlockChecks.keepStockBoxReplacedInOneTick(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void keepStockOneInventoryNetworkBoxReplaced(GameTestHelper h) {
		RemovedBlockChecks.keepStockOneInventoryNetworkBoxReplaced(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void keepStockLargerNetworkBoxReplaced(GameTestHelper h) {
		RemovedBlockChecks.keepStockLargerNetworkBoxReplaced(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void pulseAfterBoxReplaced(GameTestHelper h) {
		RemovedBlockChecks.pulseAfterBoxReplaced(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void takeInTheTickTheBoxWasBroken(GameTestHelper h) {
		RemovedBlockChecks.takeInTheTickTheBoxWasBroken(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void takeThroughAFilterInTheTickTheBoxWasBroken(GameTestHelper h) {
		RemovedBlockChecks.takeThroughAFilterInTheTickTheBoxWasBroken(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void takeInTheTickTheBoxWasReplaced(GameTestHelper h) {
		RemovedBlockChecks.takeInTheTickTheBoxWasReplaced(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void insertInTheTickTheBoxWasBroken(GameTestHelper h) {
		RemovedBlockChecks.insertInTheTickTheBoxWasBroken(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void hopperInTheTickItsSourceWasBroken(GameTestHelper h) {
		RemovedBlockChecks.hopperInTheTickItsSourceWasBroken(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void pulseInTheTickItsSourceWasBroken(GameTestHelper h) {
		RemovedBlockChecks.pulseInTheTickItsSourceWasBroken(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void hopperInTheTickItsTargetWasBroken(GameTestHelper h) {
		RemovedBlockChecks.hopperInTheTickItsTargetWasBroken(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void insertInTheTickHalfTheDoubleChestWasRemoved(GameTestHelper h) {
		RemovedBlockChecks.insertInTheTickHalfTheDoubleChestWasRemoved(h);
	}
}
