package com.obscura.storage.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 2x2 bookshelves in one block. Counts as one bookshelf around a vanilla enchanting table: on Forge by
 * {@link #getEnchantPowerBonus}, on Fabric by a mixin into the table's shelf check (1.20.1 has no
 * {@code enchantment_power_provider} tag).
 */
public class CompressedBookshelfBlock extends Block {
	public CompressedBookshelfBlock() {
		super(Block.Properties.copy(Blocks.BOOKSHELF));
	}

	/** Forge's IForgeBlock method; unused on Fabric. */
	public float getEnchantPowerBonus(BlockState state, LevelReader level, BlockPos pos) {
		return 1;
	}
}
