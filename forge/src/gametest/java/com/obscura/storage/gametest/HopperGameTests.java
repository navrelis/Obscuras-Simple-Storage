package com.obscura.storage.gametest;

import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.BasicInventoryHopperBlockEntity;
import com.obscura.storage.util.FilterCondition;

/** See {@link HopperChecks}. */
@GameTestNamespace(StorageMod.modid)
public class HopperGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void normalModeMovesOneItemPerCooldown(GameTestHelper h) {
		HopperChecks.normalModeMovesOneItemPerCooldown(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void keepStockStopsAtAmount(GameTestHelper h) {
		HopperChecks.keepStockStopsAtAmount(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void pulseMovesAmountPerRisingEdge(GameTestHelper h) {
		HopperChecks.pulseMovesAmountPerRisingEdge(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void pulseNineIronIntoCrafterGivesOnePerSlot(GameTestHelper h) {
		HopperChecks.pulseNineIronIntoCrafterGivesOnePerSlot(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void conditionFilterDamagedTools(GameTestHelper h) {
		HopperChecks.conditionFilterDamagedTools(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void conditionFilterFuel(GameTestHelper h) {
		HopperChecks.conditionFilterFuel(h);
	}

	/**
	 * Dirt is only a fuel through the test-only burn time event of ForgeGameTestMod (Forge has no
	 * data map; the test mod is not part of the release jar). The hard-coded vanilla list behind the deprecated
	 * AbstractFurnaceBlockEntity.getFuel() does not know it, a real furnace does.
	 */
	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void conditionFilterFuelFromDataMap(GameTestHelper h) {
		ItemStack dirt = new ItemStack(Items.DIRT);
		GameTestHelpers.assertTrue(h, ForgeEventFactory.getItemBurnTime(dirt, 0, RecipeType.SMELTING) > 0, "sanity: the test burn time event must make dirt a furnace fuel");
		BasicInventoryHopperBlockEntity hopper = HopperChecks.buildExport(h, new ItemStack(Items.STONE, 3), new ItemStack(Items.DIRT, 3), new ItemStack(Items.IRON_INGOT, 3));
		hopper.setFilter(conditionFilter(FilterCondition.FUEL));
		h.startSequence()
		.thenWaitUntil(() -> GameTestHelpers.assertValueEqual(h, count(h, HopperChecks.EX_NET_CHEST, Items.DIRT), 3, "dirt (a fuel through the data map) moved"))
		.thenIdle(40)
		.thenExecute(() -> {
			GameTestHelpers.assertValueEqual(h, count(h, HopperChecks.EX_NET_CHEST, Items.STONE), 0, "stone is not fuel");
			GameTestHelpers.assertValueEqual(h, count(h, HopperChecks.EX_NET_CHEST, Items.IRON_INGOT), 0, "iron is not fuel");
		})
		.thenSucceed();
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void savedStateSurvivesReloadWithoutPulsing(GameTestHelper h) {
		HopperChecks.savedStateSurvivesReloadWithoutPulsing(h);
	}
}
