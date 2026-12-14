package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import com.mojang.authlib.GameProfile;

import com.obscura.storage.Content;
import com.obscura.storage.block.entity.BasicInventoryHopperBlockEntity;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.menu.InventoryConfiguratorMenu;

/**
 * Filter items that are swapped out, removed or in a block a player breaks: they drop exactly once, whatever the game
 * rule doTileDrops says. Loader independent except for the class header and the fake player (see the bottom).
 */
public final class FilterDropChecks {
	private FilterDropChecks() {}

	static final BlockPos POS = new BlockPos(3, 2, 3);

	static void withBlockDrops(GameTestHelper h, boolean drops, Runnable action) {
		GameRules rules = h.getLevel().getGameRules();
		boolean was = rules.get(GameRules.BLOCK_DROPS);
		rules.set(GameRules.BLOCK_DROPS, drops, h.getLevel().getServer());
		try {
			action.run();
		} finally {
			rules.set(GameRules.BLOCK_DROPS, was, h.getLevel().getServer());
		}
	}

	static int droppedFilters(GameTestHelper h) {
		int n = 0;
		for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(POS)).inflate(3)))
			if (e.getItem().is(Content.itemFilter.get()))n += e.getItem().getCount();
		return n;
	}

	/** A chest with an Item Filter set with the Inventory Configurator. */
	static BlockFilter filteredChest(GameTestHelper h) {
		chest(h, POS);
		BlockFilter f = BlockFilter.getOrCreateFilterAt(h.getLevel(), h.absolutePos(POS));
		f.filter.setItem(0, itemFilter(Items.COBBLESTONE));
		return f;
	}

	static void swap(GameTestHelper h, boolean drops) {
		h.setBlock(POS, facing(Content.basicInvHopper.get(), Direction.DOWN));
		BasicInventoryHopperBlockEntity hopper = blockEntity(h, POS);
		hopper.setFilter(itemFilter(Items.COBBLESTONE));
		ServerPlayer p = player(h);
		p.setItemInHand(InteractionHand.MAIN_HAND, conditionFilter());
		BlockPos abs = h.absolutePos(POS);
		withBlockDrops(h, drops, () -> h.getLevel().getBlockState(abs).useItemOn(p.getMainHandItem(), h.getLevel(), p, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
		assertTrue(h, hopper.getFilter().is(Content.conditionFilter.get()), "filter in the hopper: " + hopper.getFilter());
		assertTrue(h, p.getMainHandItem().isEmpty(), "still in the hand: " + p.getMainHandItem());
		assertValueEqual(h, droppedFilters(h), 1, "dropped old filters");
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	public static void hopperFilterSwap(GameTestHelper h) {
		swap(h, true);
	}

	public static void hopperFilterSwapWithoutBlockDrops(GameTestHelper h) {
		swap(h, false);
	}

	static void remove(GameTestHelper h, boolean drops) {
		BlockFilter f = filteredChest(h);
		ServerPlayer p = player(h);
		InventoryConfiguratorMenu m = new InventoryConfiguratorMenu(0, p.getInventory(), h.absolutePos(POS), f, InteractionHand.MAIN_HAND);
		withBlockDrops(h, drops, () -> m.clickMenuButton(p, 7));
		assertTrue(h, BlockFilter.getFilterAt(h.getLevel(), h.absolutePos(POS)) == null, "the block still has a filter");
		assertValueEqual(h, droppedFilters(h), 1, "dropped filters");
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	public static void configuredFilterRemoved(GameTestHelper h) {
		remove(h, true);
	}

	public static void configuredFilterRemovedWithoutBlockDrops(GameTestHelper h) {
		remove(h, false);
	}

	static void playerBreaks(GameTestHelper h, boolean drops) {
		filteredChest(h);
		ServerPlayer p = player(h);
		withBlockDrops(h, drops, () -> assertTrue(h, p.gameMode.destroyBlock(h.absolutePos(POS)), "the chest was not broken"));
		assertValueEqual(h, droppedFilters(h), 1, "dropped filters");
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	public static void playerBreaksAFilteredBlock(GameTestHelper h) {
		playerBreaks(h, true);
	}

	public static void playerBreaksAFilteredBlockWithoutBlockDrops(GameTestHelper h) {
		playerBreaks(h, false);
	}

	/** A survival player with an empty inventory. */
	static ServerPlayer player(GameTestHelper h) {
		ServerPlayer p = fakePlayer(h);
		BlockPos abs = h.absolutePos(POS);
		p.snapTo(abs.getX() + 2.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
		p.getInventory().clearContent();
		return p;
	}

	// ---- loader specific ----

	static ServerPlayer fakePlayer(GameTestHelper h) {
		return GameTestUtil.fakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "filter-drop"));
	}
}
