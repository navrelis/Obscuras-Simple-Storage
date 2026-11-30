package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.BasicInventoryHopperBlockEntity;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.menu.InventoryConfiguratorMenu;

/**
 * Filter items that are swapped out, removed or in a block a player breaks: they drop exactly once, whatever the game
 * rule doTileDrops says. Loader independent except for the class header and the fake player (see the bottom).
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class FilterDropGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	private static final BlockPos POS = new BlockPos(3, 2, 3);

	private static void withBlockDrops(GameTestHelper h, boolean drops, Runnable action) {
		GameRules.BooleanValue rule = h.getLevel().getGameRules().getRule(GameRules.RULE_DOBLOCKDROPS);
		boolean was = rule.get();
		rule.set(drops, h.getLevel().getServer());
		try {
			action.run();
		} finally {
			rule.set(was, h.getLevel().getServer());
		}
	}

	private static int droppedFilters(GameTestHelper h) {
		int n = 0;
		for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(POS)).inflate(3)))
			if (e.getItem().is(Content.itemFilter.get()))n += e.getItem().getCount();
		return n;
	}

	/** A chest with an Item Filter set with the Inventory Configurator. */
	private static BlockFilter filteredChest(GameTestHelper h) {
		chest(h, POS);
		BlockFilter f = BlockFilter.getOrCreateFilterAt(h.getLevel(), h.absolutePos(POS));
		f.filter.setItem(0, itemFilter(Items.COBBLESTONE));
		return f;
	}

	private static void swap(GameTestHelper h, boolean drops) {
		h.setBlock(POS, facing(Content.basicInvHopper.get(), Direction.DOWN));
		BasicInventoryHopperBlockEntity hopper = h.getBlockEntity(POS);
		hopper.setFilter(itemFilter(Items.COBBLESTONE));
		ServerPlayer p = player(h);
		p.setItemInHand(InteractionHand.MAIN_HAND, conditionFilter());
		BlockPos abs = h.absolutePos(POS);
		withBlockDrops(h, drops, () -> h.getLevel().getBlockState(abs).useItemOn(p.getMainHandItem(), h.getLevel(), p, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
		h.assertTrue(hopper.getFilter().is(Content.conditionFilter.get()), "filter in the hopper: " + hopper.getFilter());
		h.assertTrue(p.getMainHandItem().isEmpty(), "still in the hand: " + p.getMainHandItem());
		h.assertValueEqual(droppedFilters(h), 1, "dropped old filters");
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void hopperFilterSwap(GameTestHelper h) {
		swap(h, true);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void hopperFilterSwapWithoutBlockDrops(GameTestHelper h) {
		swap(h, false);
	}

	private static void remove(GameTestHelper h, boolean drops) {
		BlockFilter f = filteredChest(h);
		ServerPlayer p = player(h);
		InventoryConfiguratorMenu m = new InventoryConfiguratorMenu(0, p.getInventory(), h.absolutePos(POS), f, InteractionHand.MAIN_HAND);
		withBlockDrops(h, drops, () -> m.clickMenuButton(p, 7));
		h.assertTrue(BlockFilter.getFilterAt(h.getLevel(), h.absolutePos(POS)) == null, "the block still has a filter");
		h.assertValueEqual(droppedFilters(h), 1, "dropped filters");
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void configuredFilterRemoved(GameTestHelper h) {
		remove(h, true);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void configuredFilterRemovedWithoutBlockDrops(GameTestHelper h) {
		remove(h, false);
	}

	private static void playerBreaks(GameTestHelper h, boolean drops) {
		filteredChest(h);
		ServerPlayer p = player(h);
		withBlockDrops(h, drops, () -> h.assertTrue(p.gameMode.destroyBlock(h.absolutePos(POS)), "the chest was not broken"));
		h.assertValueEqual(droppedFilters(h), 1, "dropped filters");
		h.killAllEntitiesOfClass(ItemEntity.class);
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void playerBreaksAFilteredBlock(GameTestHelper h) {
		playerBreaks(h, true);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void playerBreaksAFilteredBlockWithoutBlockDrops(GameTestHelper h) {
		playerBreaks(h, false);
	}

	/** A survival player with an empty inventory. */
	private static ServerPlayer player(GameTestHelper h) {
		ServerPlayer p = fakePlayer(h);
		BlockPos abs = h.absolutePos(POS);
		p.moveTo(abs.getX() + 2.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
		p.getInventory().clearContent();
		return p;
	}

	// ---- loader specific ----

	private static ServerPlayer fakePlayer(GameTestHelper h) {
		return FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "filter-drop"));
	}
}
