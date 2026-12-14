package com.obscura.storage.components;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.Content;
import com.obscura.storage.platform.GameObject;

/** The mod's data on item stacks. Versions before 1.20.5 keep it in the stack's NBT, so only this class touches it. */
public final class StackData {
	public static final Type<BlockState> PAINT = new Type<>(Content.paintComponent);
	public static final Type<WorldPos> BOUND_POS = new Type<>(Content.boundPosComponent);
	public static final Type<SimpleItemFilterComponent> SIMPLE_FILTER = new Type<>(Content.simpleItemFilterComponent);
	public static final Type<TagFilterComponent> TAG_FILTER = new Type<>(Content.tagFilterComponent);
	public static final Type<ConditionFilterComponent> CONDITION_FILTER = new Type<>(Content.conditionFilterComponent);
	public static final Type<ConfiguratorComponent> CONFIGURATOR = new Type<>(Content.configuratorComponent);
	public static final Type<Boolean> RESTOCK = new Type<>(Content.restockComponent);

	public record Type<T>(GameObject<DataComponentType<T>> component) {}

	/** The stack's value, or null when it has none. */
	public static <T> T get(ItemStack stack, Type<T> type) {
		return stack.get(type.component().get());
	}

	public static <T> void set(ItemStack stack, Type<T> type, T value) {
		stack.set(type.component().get(), value);
	}

	/** {@link #set} as a component patch, after which the item checks the stack again (`verifyComponentsAfterLoad`). */
	public static <T> void apply(ItemStack stack, Type<T> type, T value) {
		stack.applyComponents(DataComponentPatch.builder().set(type.component().get(), value).build());
	}

	public static void remove(ItemStack stack, Type<?> type) {
		stack.remove(type.component().get());
	}
}
