package com.obscura.storage.components;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * Stored state of the Inventory Configurator: the bound connector, the selection box and the selected positions.
 * <p>
 * The state is kept in the stack's NBT under {@code ts_configurator}, so it survives saving and is
 * synced to the client with the item.
 */
public record ConfiguratorComponent(BlockPos bound, boolean isBound, boolean selecting, boolean showInvBox, boolean massSelect, BlockPos boxStart, List<BlockPos> selection, long lastAction) {
	static final String ROOT_TAG = "ts_configurator";
	private static final String BOUND_TAG = "bound";
	private static final String BOUND_B = "is_bound";
	private static final String SELECTING_TAG = "selecting";
	private static final String SHOW_INV_TAG = "show_inv_box";
	private static final String MASS_SELECT_TAG = "mass_select";
	private static final String BOX_START_TAG = "box_start";
	private static final String SELECTION_TAG = "selection";
	private static final String LAST_ACTION_TAG = "last_action";

	private static final ConfiguratorComponent EMPTY = new ConfiguratorComponent(BlockPos.ZERO, false, false, false, false, BlockPos.ZERO, Collections.emptyList(), 0L);

	private record Cached(CompoundTag tag, ConfiguratorComponent state) {}

	// Single entry cache: the client reads this every frame, don't re-deserialize the same tag over and over
	private static volatile Cached cached;

	public static ConfiguratorComponent empty() {
		return EMPTY;
	}

	/** The stack's state, {@link #empty()} when it has none. */
	public static ConfiguratorComponent of(ItemStack stack) {
		ConfiguratorComponent c = StackData.get(stack, StackData.CONFIGURATOR);
		return c == null ? EMPTY : c;
	}

	static ConfiguratorComponent read(CompoundTag root) {
		if (!root.contains(ROOT_TAG, Tag.TAG_COMPOUND))return null;
		CompoundTag tag = root.getCompound(ROOT_TAG);
		Cached c = cached;
		if (c != null && c.tag() == tag)return c.state();
		BlockPos bound = tag.contains(BOUND_TAG, Tag.TAG_COMPOUND) ? NbtUtils.readBlockPos(tag.getCompound(BOUND_TAG)) : BlockPos.ZERO;
		BlockPos boxStart = tag.contains(BOX_START_TAG, Tag.TAG_COMPOUND) ? NbtUtils.readBlockPos(tag.getCompound(BOX_START_TAG)) : BlockPos.ZERO;
		ListTag list = tag.getList(SELECTION_TAG, Tag.TAG_COMPOUND);
		List<BlockPos> selection = new ArrayList<>(list.size());
		for (int i = 0; i < list.size(); i++) {
			selection.add(NbtUtils.readBlockPos(list.getCompound(i)));
		}
		ConfiguratorComponent state = new ConfiguratorComponent(bound, tag.getBoolean(BOUND_B), tag.getBoolean(SELECTING_TAG), tag.getBoolean(SHOW_INV_TAG),
				tag.getBoolean(MASS_SELECT_TAG), boxStart, selection, tag.getLong(LAST_ACTION_TAG));
		cached = new Cached(tag, state);
		return state;
	}

	/** A state that holds nothing is not stored. */
	static void write(ItemStack stack, ConfiguratorComponent state) {
		if (state.isEmpty()) {
			StackData.removeKeys(stack, ROOT_TAG);
			return;
		}
		CompoundTag tag = new CompoundTag();
		tag.put(BOUND_TAG, NbtUtils.writeBlockPos(state.bound));
		tag.putBoolean(BOUND_B, state.isBound);
		tag.putBoolean(SELECTING_TAG, state.selecting);
		tag.putBoolean(SHOW_INV_TAG, state.showInvBox);
		tag.putBoolean(MASS_SELECT_TAG, state.massSelect);
		tag.put(BOX_START_TAG, NbtUtils.writeBlockPos(state.boxStart));
		ListTag list = new ListTag();
		for (BlockPos pos : state.selection) {
			list.add(NbtUtils.writeBlockPos(pos));
		}
		tag.put(SELECTION_TAG, list);
		tag.putLong(LAST_ACTION_TAG, state.lastAction);
		stack.getOrCreateTag().put(ROOT_TAG, tag);
	}

	private boolean isEmpty() {
		return !isBound && !selecting && !showInvBox && !massSelect && selection.isEmpty();
	}

	public ConfiguratorComponent hiddenItem(long actionTime) {
		return new ConfiguratorComponent(bound, isBound, selecting, false, false, boxStart, selection, actionTime);
	}

	public ConfiguratorComponent showInv(Collection<BlockPos> sel, long actionTime) {
		return new ConfiguratorComponent(bound, isBound, selecting, true, massSelect, boxStart, new ArrayList<>(sel), actionTime);
	}

	public ConfiguratorComponent massSelectStart(BlockPos start, long actionTime) {
		return new ConfiguratorComponent(bound, isBound, selecting, showInvBox, true, start, selection, actionTime);
	}

	public ConfiguratorComponent massSelectEnd(long actionTime) {
		return new ConfiguratorComponent(bound, isBound, selecting, showInvBox, false, BlockPos.ZERO, selection, actionTime);
	}

	public ConfiguratorComponent massSelectEnd(Collection<BlockPos> sel, long actionTime) {
		return new ConfiguratorComponent(bound, isBound, selecting, showInvBox, false, BlockPos.ZERO, new ArrayList<>(sel), actionTime);
	}

	public ConfiguratorComponent setSelection(Collection<BlockPos> sel, long actionTime) {
		return new ConfiguratorComponent(bound, isBound, selecting, showInvBox, massSelect, boxStart, new ArrayList<>(sel), actionTime);
	}

	public static class Configurator {
		private final ItemStack stack;
		private final long actionTime;
		private ConfiguratorComponent state;

		public Configurator(ItemStack stack, long actionTime) {
			this.stack = stack;
			this.actionTime = actionTime;
			this.state = of(stack);
		}

		public boolean debounce() {
			return actionTime - state.lastAction() < 3;
		}

		public BlockPos bound() {
			return state.bound();
		}

		public BlockPos boxStart() {
			return state.boxStart();
		}

		public boolean isBound() {
			return state.isBound();
		}

		public boolean massSelect() {
			return state.massSelect();
		}

		public boolean selecting() {
			return state.selecting();
		}

		public boolean showInvBox() {
			return state.showInvBox();
		}

		public List<BlockPos> selection() {
			return state.selection();
		}

		public void massSelectStart(BlockPos pos) {
			set(state.massSelectStart(pos, actionTime));
		}

		public void massSelectEnd() {
			set(state.massSelectEnd(actionTime));
		}

		public void clear() {
			set(EMPTY);
		}

		public void showInvBox(Collection<BlockPos> sel) {
			set(state.showInv(sel, actionTime));
		}

		public void massSelectEnd(Collection<BlockPos> sel) {
			set(state.massSelectEnd(sel, actionTime));
		}

		public void setSelection(Collection<BlockPos> sel) {
			set(state.setSelection(sel, actionTime));
		}

		public void startSelection(BlockPos bind, Collection<BlockPos> sel) {
			set(new ConfiguratorComponent(bind, true, true, false, false, BlockPos.ZERO, new ArrayList<>(sel), actionTime));
		}

		private void set(ConfiguratorComponent value) {
			state = value;
			StackData.set(stack, StackData.CONFIGURATOR, value);
		}
	}
}
