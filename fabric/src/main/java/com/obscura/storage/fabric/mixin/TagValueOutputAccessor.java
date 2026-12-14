package com.obscura.storage.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.TagValueOutput;

@Mixin(TagValueOutput.class)
public interface TagValueOutputAccessor {
	@Accessor("output")
	CompoundTag simple_storage_remastered$output();
}
