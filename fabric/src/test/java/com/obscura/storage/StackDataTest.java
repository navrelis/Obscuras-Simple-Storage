package com.obscura.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.obscura.storage.components.StackData;

/** World compatibility: every value reads the stack NBT 6.3.0 writes and writes it back unchanged. */
@DisplayName("Stack data")
public class StackDataTest {

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static <T> void roundTrip(StackData.Type<T> type, String snbt) throws Exception {
		CompoundTag written = TagParser.parseTag(snbt);
		ItemStack old = new ItemStack(Items.PAPER);
		old.setTag(written.copy());
		T value = StackData.get(old, type);
		assertEquals(written, old.getTag(), "reading changed the tag");

		ItemStack fresh = new ItemStack(Items.PAPER);
		StackData.set(fresh, type, value);
		assertEquals(written, fresh.getTag());

		StackData.remove(fresh, type);
		assertNull(fresh.getTag(), "an empty tag must be dropped");
	}

	@Test
	void paint() throws Exception {
		roundTrip(StackData.PAINT, "{block:{Name:\"minecraft:oak_log\",Properties:{axis:\"x\"}}}");
	}

	@Test
	void blockPaint() throws Exception {
		roundTrip(StackData.BLOCK_PAINT, "{BlockEntityTag:{block:{Name:\"minecraft:stone\"}}}");
	}

	@Test
	void boundPos() throws Exception {
		roundTrip(StackData.BOUND_POS, "{BindX:12,BindY:-60,BindZ:-7,BindDim:\"minecraft:the_nether\"}");
	}

	@Test
	void restock() throws Exception {
		roundTrip(StackData.RESTOCK, "{Restock:1b}");
	}

	@Test
	void simpleFilter() throws Exception {
		roundTrip(StackData.SIMPLE_FILTER, "{Filter:[{id:\"minecraft:stone\",Count:1b},{id:\"minecraft:iron_sword\",Count:1b,tag:{Damage:3}}],matchNBT:1b,allowlist:0b}");
		roundTrip(StackData.SIMPLE_FILTER, "{Filter:[],matchNBT:0b,allowlist:0b}");
	}

	@Test
	void tagFilter() throws Exception {
		roundTrip(StackData.TAG_FILTER, "{allowlist:1b,tags:[\"minecraft:logs\",\"minecraft:planks\"]}");
	}

	@Test
	void conditionFilter() throws Exception {
		roundTrip(StackData.CONDITION_FILTER, "{Required:1,Excluded:2}");
	}

	@Test
	void configurator() throws Exception {
		roundTrip(StackData.CONFIGURATOR, "{ts_configurator:{bound:{X:1,Y:2,Z:3},is_bound:1b,selecting:1b,show_inv_box:0b,mass_select:0b,"
				+ "box_start:{X:0,Y:0,Z:0},selection:[{X:4,Y:5,Z:6}],last_action:123L}}");
	}

	@Test
	void readingCreatesNoTag() {
		ItemStack stack = new ItemStack(Items.PAPER);
		for (StackData.Type<?> type : new StackData.Type<?>[] {StackData.PAINT, StackData.BLOCK_PAINT, StackData.BOUND_POS, StackData.RESTOCK,
				StackData.SIMPLE_FILTER, StackData.TAG_FILTER, StackData.CONDITION_FILTER, StackData.CONFIGURATOR}) {
			assertNull(StackData.get(stack, type));
		}
		assertNull(stack.getTag());
	}
}
