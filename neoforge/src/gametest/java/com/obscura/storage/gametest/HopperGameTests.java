package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.BasicInventoryHopperBlockEntity;
import com.obscura.storage.util.FilterCondition;

/** See {@link HopperChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class HopperGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void normalModeMovesOneItemPerCooldown(GameTestHelper h) {
		HopperChecks.normalModeMovesOneItemPerCooldown(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void keepStockStopsAtAmount(GameTestHelper h) {
		HopperChecks.keepStockStopsAtAmount(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void pulseMovesAmountPerRisingEdge(GameTestHelper h) {
		HopperChecks.pulseMovesAmountPerRisingEdge(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void pulseNineIronIntoCrafterGivesOnePerSlot(GameTestHelper h) {
		HopperChecks.pulseNineIronIntoCrafterGivesOnePerSlot(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void conditionFilterDamagedTools(GameTestHelper h) {
		HopperChecks.conditionFilterDamagedTools(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void conditionFilterFuel(GameTestHelper h) {
		HopperChecks.conditionFilterFuel(h);
	}

	/**
	 * Dirt is only a fuel through the test-only furnace_fuels data map in src/gametest/resources (the
	 * data map is not part of the release jar). The hard-coded vanilla list behind the deprecated
	 * AbstractFurnaceBlockEntity.getFuel() does not know it, a real furnace does.
	 */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void conditionFilterFuelFromDataMap(GameTestHelper h) {
		ItemStack dirt = new ItemStack(Items.DIRT);
		h.assertTrue(dirt.getBurnTime(RecipeType.SMELTING) > 0, "sanity: the test data map must make dirt a furnace fuel");
		BasicInventoryHopperBlockEntity hopper = HopperChecks.buildExport(h, new ItemStack(Items.STONE, 3), new ItemStack(Items.DIRT, 3), new ItemStack(Items.IRON_INGOT, 3));
		hopper.setFilter(conditionFilter(FilterCondition.FUEL));
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(count(h, HopperChecks.EX_NET_CHEST, Items.DIRT), 3, "dirt (a fuel through the data map) moved"))
		.thenIdle(40)
		.thenExecute(() -> {
			h.assertValueEqual(count(h, HopperChecks.EX_NET_CHEST, Items.STONE), 0, "stone is not fuel");
			h.assertValueEqual(count(h, HopperChecks.EX_NET_CHEST, Items.IRON_INGOT), 0, "iron is not fuel");
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void savedStateSurvivesReloadWithoutPulsing(GameTestHelper h) {
		HopperChecks.savedStateSurvivesReloadWithoutPulsing(h);
	}
}
