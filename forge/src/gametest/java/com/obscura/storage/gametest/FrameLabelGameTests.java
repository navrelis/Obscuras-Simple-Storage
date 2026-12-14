package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link FrameLabelChecks}. */
@GameTestNamespace(StorageMod.modid)
public class FrameLabelGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void labelledChestTakesItsItemFirstAndOnlyIt(GameTestHelper h) {
		FrameLabelChecks.labelledChestTakesItsItemFirstAndOnlyIt(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void severalFramesLabelWithTheirUnion(GameTestHelper h) {
		FrameLabelChecks.severalFramesLabelWithTheirUnion(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void filterItemInFrameIsTheLabel(GameTestHelper h) {
		FrameLabelChecks.filterItemInFrameIsTheLabel(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void normalItemFrameHasNoEffect(GameTestHelper h) {
		FrameLabelChecks.normalItemFrameHasNoEffect(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void configuratorFilterOverridesFrame(GameTestHelper h) {
		FrameLabelChecks.configuratorFilterOverridesFrame(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void emptiedFrameRemovesLabelWithinTheHeartbeat(GameTestHelper h) {
		FrameLabelChecks.emptiedFrameRemovesLabelWithinTheHeartbeat(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void brokenFrameRemovesLabel(GameTestHelper h) {
		FrameLabelChecks.brokenFrameRemovesLabel(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void frameOnEitherHalfLabelsTheDoubleChest(GameTestHelper h) {
		FrameLabelChecks.frameOnEitherHalfLabelsTheDoubleChest(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100, environment = "frame_labels_epoch")
	public void loadingFrameOffNetworkDoesNotBumpEpoch(GameTestHelper h) {
		FrameLabelChecks.loadingFrameOffNetworkDoesNotBumpEpoch(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300, environment = "frame_labels_off")
	public void configSwitchOffDisablesLabels(GameTestHelper h) {
		FrameLabelChecks.configSwitchOffDisablesLabels(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void clickPutsItemIntoEmptyFrame(GameTestHelper h) {
		FrameLabelChecks.clickPutsItemIntoEmptyFrame(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void clickThatOnlyRotatesChangesNothing(GameTestHelper h) {
		FrameLabelChecks.clickThatOnlyRotatesChangesNothing(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void clickKnocksItemOutOfFrame(GameTestHelper h) {
		FrameLabelChecks.clickKnocksItemOutOfFrame(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void frameRemovedBeforeClickIsLookedAt(GameTestHelper h) {
		FrameLabelChecks.frameRemovedBeforeClickIsLookedAt(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void twoFramesClickedInTheSameTick(GameTestHelper h) {
		FrameLabelChecks.twoFramesClickedInTheSameTick(h);
	}
}
