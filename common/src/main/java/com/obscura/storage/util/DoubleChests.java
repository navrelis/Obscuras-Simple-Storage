package com.obscura.storage.util;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * The one rule for what a double chest is. It reads the game's chest properties (type and facing) instead of asking
 * for the vanilla chest class: chests of other mods (Sophisticated Storage, FramedBlocks) use the same properties
 * on a block class of their own.
 */
public final class DoubleChests {
	private DoubleChests() {}

	/** Whether blocks like this one can be half of a double chest. */
	public static boolean canBeDouble(BlockState state) {
		return state.hasProperty(BlockStateProperties.CHEST_TYPE) && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING);
	}

	/** Where the other half has to be when {@code state} is half of a double chest, else null. Does not look at the world. */
	public static @Nullable BlockPos otherHalfPos(BlockPos pos, BlockState state) {
		if (!canBeDouble(state))return null;
		ChestType type = state.getValue(BlockStateProperties.CHEST_TYPE);
		if (type == ChestType.SINGLE)return null;
		Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		return pos.relative(type == ChestType.LEFT ? facing.getClockWise() : facing.getCounterClockWise());
	}

	/** The other half of the double chest at {@code pos}: same block, opposite type, same facing. Null for anything else. */
	public static @Nullable BlockPos partner(BlockGetter level, BlockPos pos, BlockState state) {
		BlockPos other = otherHalfPos(pos, state);
		if (other == null)return null;
		BlockState o = level.getBlockState(other);
		return o.getBlock() == state.getBlock() && pos.equals(otherHalfPos(other, o))
				&& o.getValue(BlockStateProperties.HORIZONTAL_FACING) == state.getValue(BlockStateProperties.HORIZONTAL_FACING) ? other : null;
	}

	/**
	 * Whether the other half has to be looked at as well, because the inventory found at {@code pos} may hold the slots
	 * of this half only. The vanilla chest gives all slots from either half; other mods may not.
	 *
	 * @param slots slot count of the inventory found at {@code pos}
	 */
	public static boolean halvesMayDiffer(BlockGetter level, BlockPos pos, BlockState state, int slots) {
		if (level.getBlockEntity(pos) instanceof Container half)return slots <= half.getContainerSize();
		return !(state.getBlock() instanceof ChestBlock);
	}
}
