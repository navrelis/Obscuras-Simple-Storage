package com.obscura.storage.gametest;

import java.util.Objects;

import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.obscura.storage.StorageMod;
import com.obscura.storage.components.StackData;

/**
 * World compatibility: every value reads the stack NBT 6.3.0 writes and writes it back unchanged. Forge unit tests
 * can not start the registries, so these checks of the Fabric StackDataTest run in game.
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class StackDataGameTests {

	private static <T> void roundTrip(StackData.Type<T> type, String snbt) throws Exception {
		CompoundTag written = TagParser.parseTag(snbt);
		ItemStack old = new ItemStack(Items.PAPER);
		old.setTag(written.copy());
		T value = StackData.get(old, type);
		check(written, old.getTag(), "reading changed the tag");

		ItemStack fresh = new ItemStack(Items.PAPER);
		StackData.set(fresh, type, value);
		check(written, fresh.getTag(), "written back differently");

		StackData.remove(fresh, type);
		check(null, fresh.getTag(), "an empty tag must be dropped");
	}

	private static void check(Object expected, Object actual, String message) {
		if (!Objects.equals(expected, actual))throw new GameTestAssertException(message + ": expected " + expected + ", got " + actual);
	}

	@GameTest(template = GameTestUtil.EMPTY, batch = "stack_data")
	public void stackDataPaint(GameTestHelper h) throws Exception {
		roundTrip(StackData.PAINT, "{block:{Name:\"minecraft:oak_log\",Properties:{axis:\"x\"}}}");
		h.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, batch = "stack_data")
	public void stackDataBlockPaint(GameTestHelper h) throws Exception {
		roundTrip(StackData.BLOCK_PAINT, "{BlockEntityTag:{block:{Name:\"minecraft:stone\"}}}");
		h.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, batch = "stack_data")
	public void stackDataBoundPos(GameTestHelper h) throws Exception {
		roundTrip(StackData.BOUND_POS, "{BindX:12,BindY:-60,BindZ:-7,BindDim:\"minecraft:the_nether\"}");
		h.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, batch = "stack_data")
	public void stackDataRestock(GameTestHelper h) throws Exception {
		roundTrip(StackData.RESTOCK, "{Restock:1b}");
		h.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, batch = "stack_data")
	public void stackDataSimpleFilter(GameTestHelper h) throws Exception {
		roundTrip(StackData.SIMPLE_FILTER, "{Filter:[{id:\"minecraft:stone\",Count:1b},{id:\"minecraft:iron_sword\",Count:1b,tag:{Damage:3}}],matchNBT:1b,allowlist:0b}");
		roundTrip(StackData.SIMPLE_FILTER, "{Filter:[],matchNBT:0b,allowlist:0b}");
		h.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, batch = "stack_data")
	public void stackDataTagFilter(GameTestHelper h) throws Exception {
		roundTrip(StackData.TAG_FILTER, "{allowlist:1b,tags:[\"minecraft:logs\",\"minecraft:planks\"]}");
		h.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, batch = "stack_data")
	public void stackDataConditionFilter(GameTestHelper h) throws Exception {
		roundTrip(StackData.CONDITION_FILTER, "{Required:1,Excluded:2}");
		h.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, batch = "stack_data")
	public void stackDataConfigurator(GameTestHelper h) throws Exception {
		roundTrip(StackData.CONFIGURATOR, "{ts_configurator:{bound:{X:1,Y:2,Z:3},is_bound:1b,selecting:1b,show_inv_box:0b,mass_select:0b,"
				+ "box_start:{X:0,Y:0,Z:0},selection:[{X:4,Y:5,Z:6}],last_action:123L}}");
		h.succeed();
	}

	@GameTest(template = GameTestUtil.EMPTY, batch = "stack_data")
	public void stackDataReadingCreatesNoTag(GameTestHelper h) {
		ItemStack stack = new ItemStack(Items.PAPER);
		for (StackData.Type<?> type : new StackData.Type<?>[] {StackData.PAINT, StackData.BLOCK_PAINT, StackData.BOUND_POS, StackData.RESTOCK,
				StackData.SIMPLE_FILTER, StackData.TAG_FILTER, StackData.CONDITION_FILTER, StackData.CONFIGURATOR}) {
			check(null, StackData.get(stack, type), "value of an untagged stack");
		}
		check(null, stack.getTag(), "reading created a tag");
		h.succeed();
	}
}
