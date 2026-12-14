package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import java.util.Set;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.registries.RegisterEvent;

import com.obscura.storage.StorageMod;

/** See {@link DoubleChestChecks}. */
@GameTestHolder(namespace = StorageMod.modid)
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
	@Mod.EventBusSubscriber(modid = "simple_storage_remastered_gametest", bus = Mod.EventBusSubscriber.Bus.MOD)
	public static class Setup {

		@SubscribeEvent
		public static void register(RegisterEvent event) {
			event.register(Registries.BLOCK, DoubleChestChecks.id("half_chest"), DoubleChestChecks::halfChest);
			event.register(Registries.BLOCK, DoubleChestChecks.id("other_chest"), DoubleChestChecks::otherChest);
			event.register(Registries.BLOCK_ENTITY_TYPE, DoubleChestChecks.id("half_chest"), DoubleChestChecks::chestType);
		}

	}
}
