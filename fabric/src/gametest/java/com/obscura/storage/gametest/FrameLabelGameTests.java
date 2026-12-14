package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link FrameLabelChecks}. */
public class FrameLabelGameTests {
	@GameTest(maxTicks = 300)
	public void labelledChestTakesItsItemFirstAndOnlyIt(GameTestHelper h) {
		FrameLabelChecks.labelledChestTakesItsItemFirstAndOnlyIt(h);
	}

	@GameTest(maxTicks = 300)
	public void severalFramesLabelWithTheirUnion(GameTestHelper h) {
		FrameLabelChecks.severalFramesLabelWithTheirUnion(h);
	}

	@GameTest(maxTicks = 300)
	public void filterItemInFrameIsTheLabel(GameTestHelper h) {
		FrameLabelChecks.filterItemInFrameIsTheLabel(h);
	}

	@GameTest(maxTicks = 300)
	public void normalItemFrameHasNoEffect(GameTestHelper h) {
		FrameLabelChecks.normalItemFrameHasNoEffect(h);
	}

	@GameTest(maxTicks = 300)
	public void configuratorFilterOverridesFrame(GameTestHelper h) {
		FrameLabelChecks.configuratorFilterOverridesFrame(h);
	}

	@GameTest(maxTicks = 300)
	public void emptiedFrameRemovesLabelWithinTheHeartbeat(GameTestHelper h) {
		FrameLabelChecks.emptiedFrameRemovesLabelWithinTheHeartbeat(h);
	}

	@GameTest(maxTicks = 300)
	public void brokenFrameRemovesLabel(GameTestHelper h) {
		FrameLabelChecks.brokenFrameRemovesLabel(h);
	}

	@GameTest(maxTicks = 300)
	public void frameOnEitherHalfLabelsTheDoubleChest(GameTestHelper h) {
		FrameLabelChecks.frameOnEitherHalfLabelsTheDoubleChest(h);
	}

	@GameTest(maxTicks = 100, environment = "simple_storage_remastered_gametest:frame_labels_epoch")
	public void loadingFrameOffNetworkDoesNotBumpEpoch(GameTestHelper h) {
		FrameLabelChecks.loadingFrameOffNetworkDoesNotBumpEpoch(h);
	}

	@GameTest(maxTicks = 300, environment = "simple_storage_remastered_gametest:frame_labels_off")
	public void configSwitchOffDisablesLabels(GameTestHelper h) {
		FrameLabelChecks.configSwitchOffDisablesLabels(h);
	}

	@GameTest(maxTicks = 300)
	public void clickPutsItemIntoEmptyFrame(GameTestHelper h) {
		FrameLabelChecks.clickPutsItemIntoEmptyFrame(h);
	}

	@GameTest(maxTicks = 300)
	public void clickThatOnlyRotatesChangesNothing(GameTestHelper h) {
		FrameLabelChecks.clickThatOnlyRotatesChangesNothing(h);
	}

	@GameTest(maxTicks = 300)
	public void clickKnocksItemOutOfFrame(GameTestHelper h) {
		FrameLabelChecks.clickKnocksItemOutOfFrame(h);
	}

	@GameTest(maxTicks = 300)
	public void frameRemovedBeforeClickIsLookedAt(GameTestHelper h) {
		FrameLabelChecks.frameRemovedBeforeClickIsLookedAt(h);
	}

	@GameTest(maxTicks = 300)
	public void twoFramesClickedInTheSameTick(GameTestHelper h) {
		FrameLabelChecks.twoFramesClickedInTheSameTick(h);
	}
}
