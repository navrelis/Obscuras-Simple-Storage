package com.obscura.storage.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** The Workshop Terminal, see {@link WorkshopChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class WorkshopGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopUpgradeSlots(GameTestHelper h) {
		WorkshopChecks.upgradeSlots(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopTabsFollowUpgrades(GameTestHelper h) {
		WorkshopChecks.tabsFollowUpgrades(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopCrafting(GameTestHelper h) {
		WorkshopChecks.crafting(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopStonecutter(GameTestHelper h) {
		WorkshopChecks.stonecutter(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopGrindstone(GameTestHelper h) {
		WorkshopChecks.grindstone(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopWorkItemsReturned(GameTestHelper h) {
		WorkshopChecks.workItemsReturned(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopAnvil(GameTestHelper h) {
		WorkshopChecks.anvil(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopSmithing(GameTestHelper h) {
		WorkshopChecks.smithing(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopUpgradesSavedAndDropped(GameTestHelper h) {
		WorkshopChecks.upgradesSavedAndDropped(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopHiddenSlotsLocked(GameTestHelper h) {
		WorkshopChecks.hiddenSlotsLocked(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchanting(GameTestHelper h) {
		WorkshopChecks.enchanting(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingNetworkCovers(GameTestHelper h) {
		WorkshopChecks.enchantingNetworkCovers(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingNetworkPartial(GameTestHelper h) {
		WorkshopChecks.enchantingNetworkPartial(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingNetworkMakesUpLevel(GameTestHelper h) {
		WorkshopChecks.enchantingNetworkMakesUpLevel(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingNoNetworkXp(GameTestHelper h) {
		WorkshopChecks.enchantingNoNetworkXp(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingInsufficient(GameTestHelper h) {
		WorkshopChecks.enchantingInsufficient(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingNoLapis(GameTestHelper h) {
		WorkshopChecks.enchantingNoLapis(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingTwoPlayers(GameTestHelper h) {
		WorkshopChecks.enchantingTwoPlayers(h, WorkshopChecks.player(h), WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingNoShelves(GameTestHelper h) {
		WorkshopChecks.enchantingNoShelves(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopCompressedBookshelf(GameTestHelper h) {
		WorkshopChecks.compressedBookshelf(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingItemsSafe(GameTestHelper h) {
		WorkshopChecks.enchantingItemsSafe(h, WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnderChest(GameTestHelper h) {
		WorkshopChecks.enderChest(h, WorkshopChecks.player(h), WorkshopChecks.player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnderChestShiftClick(GameTestHelper h) {
		WorkshopChecks.enderChestShiftClick(h, WorkshopChecks.player(h));
	}
}
