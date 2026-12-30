package com.obscura.storage.gametest;

import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** The Workshop Terminal, see {@link WorkshopChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class WorkshopGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY;

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopUpgradeSlots(GameTestHelper h) {
		WorkshopChecks.upgradeSlots(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopTabsFollowUpgrades(GameTestHelper h) {
		WorkshopChecks.tabsFollowUpgrades(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopCrafting(GameTestHelper h) {
		WorkshopChecks.crafting(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopStonecutter(GameTestHelper h) {
		WorkshopChecks.stonecutter(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopStonecutterManyRecipes(GameTestHelper h) {
		WorkshopChecks.stonecutterManyRecipes(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopGrindstone(GameTestHelper h) {
		WorkshopChecks.grindstone(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopWorkItemsReturned(GameTestHelper h) {
		WorkshopChecks.workItemsReturned(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopAnvil(GameTestHelper h) {
		WorkshopChecks.anvil(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopSmithing(GameTestHelper h) {
		WorkshopChecks.smithing(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopUpgradesSavedAndDropped(GameTestHelper h) {
		WorkshopChecks.upgradesSavedAndDropped(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopHiddenSlotsLocked(GameTestHelper h) {
		WorkshopChecks.hiddenSlotsLocked(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchanting(GameTestHelper h) {
		WorkshopChecks.enchanting(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingNetworkCovers(GameTestHelper h) {
		WorkshopChecks.enchantingNetworkCovers(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingNetworkPartial(GameTestHelper h) {
		WorkshopChecks.enchantingNetworkPartial(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingNetworkMakesUpLevel(GameTestHelper h) {
		WorkshopChecks.enchantingNetworkMakesUpLevel(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingNoNetworkXp(GameTestHelper h) {
		WorkshopChecks.enchantingNoNetworkXp(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingInsufficient(GameTestHelper h) {
		WorkshopChecks.enchantingInsufficient(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingEachOffer(GameTestHelper h) {
		WorkshopChecks.enchantingEachOffer(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingNoLapis(GameTestHelper h) {
		WorkshopChecks.enchantingNoLapis(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingTwoPlayers(GameTestHelper h) {
		WorkshopChecks.enchantingTwoPlayers(h, player(h), player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingNoShelves(GameTestHelper h) {
		WorkshopChecks.enchantingNoShelves(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopCompressedBookshelf(GameTestHelper h) {
		WorkshopChecks.compressedBookshelf(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnchantingItemsSafe(GameTestHelper h) {
		WorkshopChecks.enchantingItemsSafe(h, player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnderChest(GameTestHelper h) {
		WorkshopChecks.enderChest(h, player(h), player(h));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void workshopEnderChestShiftClick(GameTestHelper h) {
		WorkshopChecks.enderChestShiftClick(h, player(h));
	}

	/** A survival player with an empty inventory, next to the terminal. */
	private static ServerPlayer player(GameTestHelper h) {
		ServerPlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "workshop"));
		BlockPos abs = h.absolutePos(WorkshopChecks.TERMINAL);
		p.moveTo(abs.getX() + 2.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
		p.getInventory().clearContent();
		return p;
	}
}
