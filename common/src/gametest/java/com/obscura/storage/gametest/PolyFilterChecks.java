package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.inventory.filter.PolyFilter;
import com.obscura.storage.util.BlockFaceReference;

/** The Polymorphic Filter lets through exactly what the inventory it is bound to holds, components included. */
public final class PolyFilterChecks {
	private PolyFilterChecks() {}

	static final BlockPos POS = new BlockPos(3, 2, 3);

	static ItemStack named(String name) {
		ItemStack s = new ItemStack(Items.PAPER);
		s.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		return s;
	}

	/** With the usual hash and with a foreign one, as some trackers build their stacks. */
	static void expect(GameTestHelper h, PolyFilter filter, ItemStack stack, boolean match) {
		assertValueEqual(h, filter.test(new StoredItemStack(stack)), match, "match of " + stack);
		assertValueEqual(h, filter.test(new StoredItemStack(stack, 1, 12345)), match, "match with a foreign hash of " + stack);
	}

	public static void polyFilterMatchesWhatTheChestHolds(GameTestHelper h) {
		chest(h, POS, new ItemStack(Items.DIRT, 5), named("a"));
		PolyFilter filter = new PolyFilter(new BlockFaceReference(h.getLevel(), h.absolutePos(POS), Direction.UP));
		filter.updateState();
		expect(h, filter, new ItemStack(Items.DIRT), true);
		expect(h, filter, named("a"), true);
		expect(h, filter, new ItemStack(Items.STONE), false);
		expect(h, filter, named("b"), false);
		expect(h, filter, new ItemStack(Items.PAPER), false);
		h.succeed();
	}
}
