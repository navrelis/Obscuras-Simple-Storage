package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestHelpers.*;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;

import com.obscura.storage.Content;
import com.obscura.storage.block.InventoryCableBlock;
import com.obscura.storage.block.entity.InventoryCableConnectorBlockEntity;

/**
 * A world saved by the mod's Minecraft 1.20.1 builds, upgraded to 1.21.1: every block entity, the saved
 * data and the mod's items keep their contents and settings. See Legacy1201Checks for the data.
 */
public final class Upgrade1201Checks {
	private Upgrade1201Checks() {}

	public static void dockBoxLoads(GameTestHelper h) {
		Legacy1201Checks.shulkerDock(h, new BlockPos(2, 2, 2));
		h.succeed();
	}

	public static void filingCabinetLoads(GameTestHelper h) {
		Legacy1201Checks.filingCabinet(h, new BlockPos(2, 2, 2));
		h.succeed();
	}

	public static void hopperAndEmitterFiltersLoad(GameTestHelper h) {
		Legacy1201Checks.hopper(h, new BlockPos(2, 2, 2));
		Legacy1201Checks.levelEmitter(h, new BlockPos(4, 2, 4));
		h.succeed();
	}

	public static void craftingTerminalLoads(GameTestHelper h) {
		Legacy1201Checks.craftingTerminal(h, new BlockPos(2, 2, 2));
		h.succeed();
	}

	public static void paintedAndRenamedBlockEntitiesLoad(GameTestHelper h) {
		Legacy1201Checks.paintedAndRenamed(h, new BlockPos(2, 2, 2), new BlockPos(4, 2, 2), new BlockPos(6, 2, 2));
		Legacy1201Checks.filteredConnectorIds(h);
		h.succeed();
	}

	public static void paintedVariantsLoad(GameTestHelper h) {
		BlockPos cable = Legacy1201Checks.paintedVariants(h, new BlockPos(3, 2, 3));
		h.succeedWhen(() -> {
			var st = h.getBlockState(cable);
			assertTrue(h, st.getValue(InventoryCableBlock.WEST) && st.getValue(InventoryCableBlock.EAST), "connections not worked out: " + st);
		});
	}

	public static void filteredConnectorDropsItsFilters(GameTestHelper h) {
		BlockPos rel = new BlockPos(3, 2, 3);
		InventoryCableConnectorBlockEntity c = Legacy1201Checks.filteredConnectorLoads(h, rel);
		h.succeedWhen(() -> {
			assertTrue(h, c.getLegacyFilterItems().isEmpty(), "filter items not handed out yet");
			boolean dropped = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(2))
					.stream().anyMatch(e -> e.getItem().is(Content.itemFilter.get()));
			assertTrue(h, dropped, "filter item not dropped");
			assertFalse(h, c.saveWithFullMetadata(h.getLevel().registryAccess()).contains("filter"), "dropped items still saved");
		});
	}

	public static void savedDataLoads(GameTestHelper h) {
		Legacy1201Checks.remoteConnections(h);
		Legacy1201Checks.blockFilterFile(h, new BlockPos(2, 2, 2), GameTestUtil::storedFilter);
		h.succeed();
	}

	public static void itemSettingsLoad(GameTestHelper h) {
		Legacy1201Checks.items(h);
		h.succeed();
	}
}
