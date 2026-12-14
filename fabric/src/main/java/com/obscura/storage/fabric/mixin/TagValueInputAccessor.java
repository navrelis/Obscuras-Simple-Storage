package com.obscura.storage.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.TagValueInput;

@Mixin(TagValueInput.class)
public interface TagValueInputAccessor {
	@Accessor("input")
	CompoundTag simple_storage_remastered$input();
}
