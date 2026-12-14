package com.obscura.storage.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTest;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** Changes made with the Inventory Configurator are saved, and only they, see {@link ConfiguratorSaveChecks}. */
// 24000 ticks: chunks and entities load on other threads, and the GameTest server ticks without sleeping
@GameTestNamespace(StorageMod.modid)
public class ConfiguratorSaveGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void putIn(GameTestHelper h) {
		ConfiguratorSaveChecks.putIn(h, 0);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void putInThenStop(GameTestHelper h) {
		ConfiguratorSaveChecks.putInThenStop(h, 1);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void putInWithKey(GameTestHelper h) {
		ConfiguratorSaveChecks.putInWithKey(h, 2);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void putInByDragging(GameTestHelper h) {
		ConfiguratorSaveChecks.putInByDragging(h, 3);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void takeOut(GameTestHelper h) {
		ConfiguratorSaveChecks.takeOut(h, 4);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void takeOutThenDisconnect(GameTestHelper h) {
		ConfiguratorSaveChecks.takeOutThenDisconnect(h, 5);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void takeOutThenStop(GameTestHelper h) {
		ConfiguratorSaveChecks.takeOutThenStop(h, 6);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void takeOutWithKey(GameTestHelper h) {
		ConfiguratorSaveChecks.takeOutWithKey(h, 7);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void dropWithQ(GameTestHelper h) {
		ConfiguratorSaveChecks.dropWithQ(h, 8);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void swap(GameTestHelper h) {
		ConfiguratorSaveChecks.swap(h, 9);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void swapWithKeyThenStop(GameTestHelper h) {
		ConfiguratorSaveChecks.swapWithKeyThenStop(h, 10);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void priority(GameTestHelper h) {
		ConfiguratorSaveChecks.priority(h, 11);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void priorityThenStop(GameTestHelper h) {
		ConfiguratorSaveChecks.priorityThenStop(h, 12);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void clearConnected(GameTestHelper h) {
		ConfiguratorSaveChecks.clearConnected(h, 13);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void side(GameTestHelper h) {
		ConfiguratorSaveChecks.side(h, 14);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void skip(GameTestHelper h) {
		ConfiguratorSaveChecks.skip(h, 15);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void keepLast(GameTestHelper h) {
		ConfiguratorSaveChecks.keepLast(h, 16);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void removeFilter(GameTestHelper h) {
		ConfiguratorSaveChecks.removeFilter(h, 17);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void removeFilterWithoutItem(GameTestHelper h) {
		ConfiguratorSaveChecks.removeFilterWithoutItem(h, 18);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void itemFilterMenu(GameTestHelper h) {
		ConfiguratorSaveChecks.itemFilterMenu(h, 19);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void conditionFilterMenuThenStop(GameTestHelper h) {
		ConfiguratorSaveChecks.conditionFilterMenuThenStop(h, 20);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void connectBlock(GameTestHelper h) {
		ConfiguratorSaveChecks.connectBlock(h, 21);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void disconnectBlock(GameTestHelper h) {
		ConfiguratorSaveChecks.disconnectBlock(h, 22);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void connectBox(GameTestHelper h) {
		ConfiguratorSaveChecks.connectBox(h, 23);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void openRemovesConnectedFilter(GameTestHelper h) {
		ConfiguratorSaveChecks.openRemovesConnectedFilter(h, 24);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void selectFromClickedHalf(GameTestHelper h) {
		ConfiguratorSaveChecks.selectFromClickedHalf(h, 25);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void newFilterThenStop(GameTestHelper h) {
		ConfiguratorSaveChecks.newFilterThenStop(h, 26);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void noChange(GameTestHelper h) {
		ConfiguratorSaveChecks.noChange(h, 27);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void noChangeEmptySlot(GameTestHelper h) {
		ConfiguratorSaveChecks.noChangeEmptySlot(h, 28);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void mainBroken(GameTestHelper h) {
		ConfiguratorSaveChecks.mainBroken(h, 29);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void mainReplaced(GameTestHelper h) {
		ConfiguratorSaveChecks.mainReplaced(h, 30);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "configurator_save")
	public void mainUnloaded(GameTestHelper h) {
		ConfiguratorSaveChecks.mainUnloaded(h, 31);
	}
}
