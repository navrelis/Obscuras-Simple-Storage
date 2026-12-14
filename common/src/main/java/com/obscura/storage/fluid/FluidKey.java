package com.obscura.storage.fluid;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** One kind of fluid in the network: the fluid and its NBT (the loaders' FluidVariant / FluidStack without the amount). */
public record FluidKey(Fluid fluid, @Nullable CompoundTag nbt) {
	/** Liquid experience of Fabric mods (and some Forge ones). */
	public static final TagKey<Fluid> EXPERIENCE = TagKey.create(Registry.FLUID_REGISTRY, new ResourceLocation("c", "experience"));
	/** Liquid experience of Forge 1.20.1 mods. */
	public static final TagKey<Fluid> EXPERIENCE_FORGE = TagKey.create(Registry.FLUID_REGISTRY, new ResourceLocation("forge", "experience"));

	public static FluidKey of(Fluid fluid) {
		return new FluidKey(fluid, null);
	}

	public boolean isEmpty() {
		return fluid == Fluids.EMPTY;
	}

	public boolean isExperience() {
		return fluid.defaultFluidState().is(EXPERIENCE) || fluid.defaultFluidState().is(EXPERIENCE_FORGE);
	}

	public Tag save() {
		CompoundTag t = new CompoundTag();
		t.putString("id", Registry.FLUID.getKey(fluid).toString());
		if (nbt != null)t.put("tag", nbt.copy());
		return t;
	}

	/** Null for anything that does not decode (an unknown fluid). */
	public static FluidKey load(Tag tag) {
		if (!(tag instanceof CompoundTag t))return null;
		ResourceLocation id = ResourceLocation.tryParse(t.getString("id"));
		if (id == null || !Registry.FLUID.containsKey(id))return null;
		FluidKey k = new FluidKey(Registry.FLUID.get(id), t.contains("tag", Tag.TAG_COMPOUND) ? t.getCompound("tag") : null);
		return k.isEmpty() ? null : k;
	}
}
