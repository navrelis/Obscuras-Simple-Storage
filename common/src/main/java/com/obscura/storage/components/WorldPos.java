package com.obscura.storage.components;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** A block in a dimension. {@code dim} is null when the stored dimension id can not be read. */
public record WorldPos(ResourceKey<Level> dim, BlockPos pos) {
}
