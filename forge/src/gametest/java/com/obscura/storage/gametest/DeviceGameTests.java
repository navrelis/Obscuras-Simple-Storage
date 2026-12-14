package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestNamespace;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.FilingCabinetBlockEntity;

/** See {@link DeviceChecks}. */
@GameTestNamespace(StorageMod.modid)
public class DeviceGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	private static IItemHandler handler(GameTestHelper h, BlockPos rel, Direction side) {
		return h.getLevel().getBlockEntity(h.absolutePos(rel)).getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void levelEmitterFollowsThreshold(GameTestHelper h) {
		DeviceChecks.levelEmitterFollowsThreshold(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void filingCabinetKeepsMoreThan256Items(GameTestHelper h) {
		BlockPos pos = new BlockPos(3, 2, 3);
		h.setBlock(pos, Content.filingCabinet.get());
		FilingCabinetBlockEntity be = GameTestHelpers.blockEntity(h, pos);
		IItemHandler storage = handler(h, pos, Direction.UP);
		GameTestHelpers.assertTrue(h, storage != null, "filing cabinet exposes no item handler");
		int total = 300;
		for (int i = 0; i < total; i++) {
			ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
			sword.set(DataComponents.DAMAGE, i); // makes every item distinct
			ItemStack rest = ItemHandlerHelper.insertItem(storage, sword, false);
			GameTestHelpers.assertTrue(h, rest.isEmpty(), "insert of sword " + i);
		}
		GameTestHelpers.assertValueEqual(h, DeviceChecks.damages(be.getInv()).size(), total, "swords in the cabinet before saving");

		// Save and load into a fresh block entity, like a chunk reload
		CompoundTag tag = be.saveWithFullMetadata(h.getLevel().registryAccess());
		BlockEntity loaded = BlockEntity.loadStatic(h.absolutePos(pos), h.getBlockState(pos), tag, h.getLevel().registryAccess());
		GameTestHelpers.assertTrue(h, loaded instanceof FilingCabinetBlockEntity, "reloaded block entity type");
		Set<Integer> after = DeviceChecks.damages(((FilingCabinetBlockEntity) loaded).getInv());
		GameTestHelpers.assertValueEqual(h, after.size(), total, "distinct swords after reload");
		for (int i = 0; i < total; i++)GameTestHelpers.assertTrue(h, after.contains(i), "sword " + i + " lost on reload");

		// Stackables and container items are rejected, on an empty cabinet too
		BlockPos pos2 = new BlockPos(5, 2, 3);
		h.setBlock(pos2, Content.filingCabinet.get());
		IItemHandler empty = handler(h, pos2, Direction.UP);
		for (Item rejected : List.of(Items.SHULKER_BOX, Items.DYED_SHULKER_BOX.red(), Items.BUNDLE, Items.COBBLESTONE)) {
			ItemStack rest = ItemHandlerHelper.insertItem(empty, new ItemStack(rejected), false);
			GameTestHelpers.assertValueEqual(h, rest.getCount(), 1, rejected + " must be rejected");
			GameTestHelpers.assertFalse(h, ((FilingCabinetBlockEntity) GameTestHelpers.blockEntity(h, pos2)).getInv().canPlaceItem(0, new ItemStack(rejected)), rejected + " canPlaceItem");
		}
		h.succeed();
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void openCrateStackSizesAndExtract(GameTestHelper h) {
		BlockPos pos = new BlockPos(3, 2, 3);
		h.setBlock(pos, facing(Content.openCrate.get(), Direction.UP));
		AABB above = new AABB(h.absolutePos(pos.above())).inflate(1);
		h.startSequence()
		.thenIdle(2)
		.thenExecute(() -> {
			IItemHandler st = handler(h, pos, Direction.UP);
			GameTestHelpers.assertTrue(h, st != null, "open crate exposes no item handler");
			// The free slot is always the last one; one insert makes at most one full stack
			ItemStack rest = new ItemStack(Items.COBBLESTONE, 128);
			for (int i = 0; i < 4 && !rest.isEmpty(); i++)rest = st.insertItem(st.getSlots() - 1, rest, false);
			GameTestHelpers.assertTrue(h, rest.isEmpty(), "cobblestone left over: " + rest);
			ItemStack pearls = st.insertItem(st.getSlots() - 1, new ItemStack(Items.ENDER_PEARL, 40), false);
			GameTestHelpers.assertValueEqual(h, pearls.getCount(), 24, "one insert gives at most one ender pearl stack (16), rest returned");
			List<ItemEntity> items = h.getLevel().getEntitiesOfClass(ItemEntity.class, above);
			long cobble = 0;
			for (ItemEntity e : items) {
				ItemStack s = e.getItem();
				GameTestHelpers.assertTrue(h, s.getCount() >= 1 && s.getCount() <= s.getMaxStackSize(), "item entity of " + s.getCount() + " " + s.getItem() + " exceeds the max stack size");
				if (s.is(Items.COBBLESTONE))cobble += s.getCount();
			}
			GameTestHelpers.assertValueEqual(h, cobble, 128L, "cobblestone in item entities");
		})
		// The crate refreshes its entity list every 5 ticks
		.thenIdle(10)
		.thenExecute(() -> {
			IItemHandler st = handler(h, pos, Direction.UP);
			long out = 0;
			for (int i = 0; i < st.getSlots(); i++) {
				if (st.getStackInSlot(i).is(Items.COBBLESTONE))out += st.extractItem(i, 64, false).getCount();
			}
			GameTestHelpers.assertValueEqual(h, out, 128L, "cobblestone extracted");
			// Partial extract writes the rest back to the entity
			for (int i = 0; i < st.getSlots(); i++) {
				if (st.getStackInSlot(i).is(Items.ENDER_PEARL)) {
					GameTestHelpers.assertValueEqual(h, st.extractItem(i, 5, false).getCount(), 5, "partial pearl extract");
				}
			}
		})
		.thenIdle(1)
		.thenExecute(() -> {
			long left = h.getLevel().getEntitiesOfClass(ItemEntity.class, above).stream().filter(e -> e.isAlive() && e.getItem().is(Items.COBBLESTONE)).mapToLong(e -> e.getItem().getCount()).sum();
			GameTestHelpers.assertValueEqual(h, left, 0L, "cobblestone entities left after extracting everything");
			long pearls = h.getLevel().getEntitiesOfClass(ItemEntity.class, above).stream().filter(e -> e.isAlive() && e.getItem().is(Items.ENDER_PEARL)).mapToLong(e -> e.getItem().getCount()).sum();
			GameTestHelpers.assertValueEqual(h, pearls, 11L, "ender pearls left in the entity");
			h.killAllEntitiesOfClass(ItemEntity.class);
		})
		.thenSucceed();
	}
}
