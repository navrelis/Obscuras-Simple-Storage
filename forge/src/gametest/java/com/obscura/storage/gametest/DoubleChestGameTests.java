package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import java.util.Set;

import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.gametest.GameTestNamespace;
import net.minecraftforge.registries.RegisterEvent;

import com.obscura.storage.StorageMod;

/** See {@link DoubleChestChecks}. */
@GameTestNamespace(StorageMod.modid)
public class DoubleChestGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void vanillaDoubleChests(GameTestHelper h) {
		DoubleChestChecks.vanillaDoubleChests(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void chestsWithSlotsPerHalf(GameTestHelper h) {
		DoubleChestChecks.chestsWithSlotsPerHalf(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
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
			event.register(Registries.BLOCK_ENTITY_TYPE, DoubleChestChecks.id("half_chest"), () -> DoubleChestChecks.TYPE = new BlockEntityType<>(DoubleChestChecks.HalfChestBlockEntity::new,
					Set.of(DoubleChestChecks.HALF_CHEST, DoubleChestChecks.OTHER_CHEST)));
		}

	}
}
