package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link FrameLabelChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class FrameLabelGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void labelledChestTakesItsItemFirstAndOnlyIt(GameTestHelper h) {
		FrameLabelChecks.labelledChestTakesItsItemFirstAndOnlyIt(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void severalFramesLabelWithTheirUnion(GameTestHelper h) {
		FrameLabelChecks.severalFramesLabelWithTheirUnion(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void filterItemInFrameIsTheLabel(GameTestHelper h) {
		FrameLabelChecks.filterItemInFrameIsTheLabel(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void normalItemFrameHasNoEffect(GameTestHelper h) {
		FrameLabelChecks.normalItemFrameHasNoEffect(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void configuratorFilterOverridesFrame(GameTestHelper h) {
		FrameLabelChecks.configuratorFilterOverridesFrame(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void emptiedFrameRemovesLabelWithinTheHeartbeat(GameTestHelper h) {
		FrameLabelChecks.emptiedFrameRemovesLabelWithinTheHeartbeat(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void brokenFrameRemovesLabel(GameTestHelper h) {
		FrameLabelChecks.brokenFrameRemovesLabel(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void frameOnEitherHalfLabelsTheDoubleChest(GameTestHelper h) {
		FrameLabelChecks.frameOnEitherHalfLabelsTheDoubleChest(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "frame_labels_epoch")
	public void loadingFrameOffNetworkDoesNotBumpEpoch(GameTestHelper h) {
		FrameLabelChecks.loadingFrameOffNetworkDoesNotBumpEpoch(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300, batch = "frame_labels_off")
	public void configSwitchOffDisablesLabels(GameTestHelper h) {
		FrameLabelChecks.configSwitchOffDisablesLabels(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void clickPutsItemIntoEmptyFrame(GameTestHelper h) {
		FrameLabelChecks.clickPutsItemIntoEmptyFrame(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void clickThatOnlyRotatesChangesNothing(GameTestHelper h) {
		FrameLabelChecks.clickThatOnlyRotatesChangesNothing(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void clickKnocksItemOutOfFrame(GameTestHelper h) {
		FrameLabelChecks.clickKnocksItemOutOfFrame(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void frameRemovedBeforeClickIsLookedAt(GameTestHelper h) {
		FrameLabelChecks.frameRemovedBeforeClickIsLookedAt(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void twoFramesClickedInTheSameTick(GameTestHelper h) {
		FrameLabelChecks.twoFramesClickedInTheSameTick(h);
	}
}
