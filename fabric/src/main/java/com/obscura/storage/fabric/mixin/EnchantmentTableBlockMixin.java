package com.obscura.storage.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantmentTableBlock;

import com.obscura.storage.Content;

/**
 * The Compressed Bookshelf counts as one bookshelf around a vanilla enchanting table. 1.20.1 checks
 * {@code Blocks.BOOKSHELF} only (no {@code enchantment_power_provider} tag, and Fabric API 0.90 has no hook);
 * Forge uses the block's getEnchantPowerBonus instead. Also the table's particles use this check.
 */
@Mixin(EnchantmentTableBlock.class)
public class EnchantmentTableBlockMixin {
	@Inject(method = "isValidBookShelf", at = @At("RETURN"), cancellable = true)
	private static void simple_storage_remastered$compressedBookshelf(Level level, BlockPos pos, BlockPos offset, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && level.getBlockState(pos.offset(offset)).is(Content.compressedBookshelf.get())
				&& level.getBlockState(pos.offset(offset.getX() / 2, offset.getY(), offset.getZ() / 2)).is(BlockTags.ENCHANTMENT_POWER_TRANSMITTER))
			cir.setReturnValue(true);
	}
}
