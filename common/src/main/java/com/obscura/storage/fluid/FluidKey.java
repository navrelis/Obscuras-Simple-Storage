package com.obscura.storage.fluid;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** One kind of fluid in the network: the fluid and its data components (the loaders' FluidVariant / FluidStack without the amount). */
public record FluidKey(Fluid fluid, DataComponentPatch components) {
	/** Liquid experience of any mod, on Fabric and NeoForge 1.21.1. */
	public static final TagKey<Fluid> EXPERIENCE = TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "experience"));

	public static final Codec<FluidKey> CODEC = RecordCodecBuilder.create(i -> i.group(
			BuiltInRegistries.FLUID.byNameCodec().fieldOf("id").forGetter(FluidKey::fluid),
			DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(FluidKey::components)
			).apply(i, FluidKey::new));

	public static FluidKey of(Fluid fluid) {
		return new FluidKey(fluid, DataComponentPatch.EMPTY);
	}

	public boolean isEmpty() {
		return fluid == Fluids.EMPTY;
	}

	public boolean isExperience() {
		return fluid.defaultFluidState().is(EXPERIENCE);
	}

	public Tag save(HolderLookup.Provider reg) {
		return CODEC.encodeStart(reg.createSerializationContext(NbtOps.INSTANCE), this).getOrThrow();
	}

	/** Null for anything that does not decode (an unknown fluid). */
	public static FluidKey load(HolderLookup.Provider reg, Tag tag) {
		if (!(tag instanceof CompoundTag))return null;
		FluidKey k = CODEC.parse(reg.createSerializationContext(NbtOps.INSTANCE), tag).result().orElse(null);
		return k == null || k.isEmpty() ? null : k;
	}
}
