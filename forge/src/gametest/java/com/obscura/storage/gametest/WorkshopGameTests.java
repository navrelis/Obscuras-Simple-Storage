package com.obscura.storage.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTest;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** The Workshop Terminal, see {@link WorkshopChecks}. */
@GameTestNamespace(StorageMod.modid)
public class WorkshopGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopUpgradeSlots(GameTestHelper h) {
		WorkshopChecks.upgradeSlots(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopTabsFollowUpgrades(GameTestHelper h) {
		WorkshopChecks.tabsFollowUpgrades(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopCrafting(GameTestHelper h) {
		WorkshopChecks.crafting(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopStonecutter(GameTestHelper h) {
		WorkshopChecks.stonecutter(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopGrindstone(GameTestHelper h) {
		WorkshopChecks.grindstone(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopWorkItemsReturned(GameTestHelper h) {
		WorkshopChecks.workItemsReturned(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopAnvil(GameTestHelper h) {
		WorkshopChecks.anvil(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopSmithing(GameTestHelper h) {
		WorkshopChecks.smithing(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopUpgradesSavedAndDropped(GameTestHelper h) {
		WorkshopChecks.upgradesSavedAndDropped(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopHiddenSlotsLocked(GameTestHelper h) {
		WorkshopChecks.hiddenSlotsLocked(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopEnchanting(GameTestHelper h) {
		WorkshopChecks.enchanting(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopEnchantingNetworkCovers(GameTestHelper h) {
		WorkshopChecks.enchantingNetworkCovers(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopEnchantingNetworkPartial(GameTestHelper h) {
		WorkshopChecks.enchantingNetworkPartial(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopEnchantingNetworkMakesUpLevel(GameTestHelper h) {
		WorkshopChecks.enchantingNetworkMakesUpLevel(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopEnchantingNoNetworkXp(GameTestHelper h) {
		WorkshopChecks.enchantingNoNetworkXp(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopEnchantingInsufficient(GameTestHelper h) {
		WorkshopChecks.enchantingInsufficient(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopEnchantingNoLapis(GameTestHelper h) {
		WorkshopChecks.enchantingNoLapis(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopEnchantingTwoPlayers(GameTestHelper h) {
		WorkshopChecks.enchantingTwoPlayers(h, WorkshopChecks.player(h), WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopEnchantingNoShelves(GameTestHelper h) {
		WorkshopChecks.enchantingNoShelves(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopCompressedBookshelf(GameTestHelper h) {
		WorkshopChecks.compressedBookshelf(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopEnchantingItemsSafe(GameTestHelper h) {
		WorkshopChecks.enchantingItemsSafe(h, WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopEnderChest(GameTestHelper h) {
		WorkshopChecks.enderChest(h, WorkshopChecks.player(h), WorkshopChecks.player(h));
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void workshopEnderChestShiftClick(GameTestHelper h) {
		WorkshopChecks.enderChestShiftClick(h, WorkshopChecks.player(h));
	}
}
