package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.registries.RegisterEvent;

import com.obscura.storage.StorageMod;

/** See {@link DoubleChestChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class DoubleChestGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void vanillaDoubleChests(GameTestHelper h) {
		DoubleChestChecks.vanillaDoubleChests(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void chestsWithSlotsPerHalf(GameTestHelper h) {
		DoubleChestChecks.chestsWithSlotsPerHalf(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void chestsOfAnotherClassWithSlotsPerHalf(GameTestHelper h) {
		DoubleChestChecks.chestsOfAnotherClassWithSlotsPerHalf(h);
	}

	/** Registers the test chests. */
	@EventBusSubscriber(modid = StorageMod.modid, bus = EventBusSubscriber.Bus.MOD)
	public static class Setup {

		@SubscribeEvent
		public static void register(RegisterEvent event) {
			event.register(Registries.BLOCK, DoubleChestChecks.id("half_chest"), DoubleChestChecks::halfChest);
			event.register(Registries.BLOCK, DoubleChestChecks.id("other_chest"), DoubleChestChecks::otherChest);
			event.register(Registries.BLOCK_ENTITY_TYPE, DoubleChestChecks.id("half_chest"), DoubleChestChecks::chestType);
		}

		@SubscribeEvent
		public static void capabilities(RegisterCapabilitiesEvent event) {
			event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, DoubleChestChecks.TYPE, (be, side) -> new InvWrapper(be));
		}
	}
}
