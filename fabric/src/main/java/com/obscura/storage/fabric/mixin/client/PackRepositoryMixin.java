package com.obscura.storage.fabric.mixin.client;

import java.util.LinkedHashSet;
import java.util.Set;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;

import net.fabricmc.loader.api.FabricLoader;

import com.obscura.storage.StorageMod;
import com.obscura.storage.client.DarkMode;

/** Adds the dark mode pack to the client's resource packs; Fabric has no event for a conditional pack. */
@Mixin(PackRepository.class)
public class PackRepositoryMixin {
	@Shadow @Final @Mutable
	private Set<RepositorySource> sources;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void addDarkPack(CallbackInfo ci) {
		if (sources.stream().noneMatch(s -> s instanceof ClientPackSource)) return;
		Set<RepositorySource> all = new LinkedHashSet<>(sources);
		FabricLoader.getInstance().getModContainer(StorageMod.modid).flatMap(m -> m.findPath(DarkMode.PACK_PATH))
				.ifPresent(root -> all.add(DarkMode.source(new PathPackResources.PathResourcesSupplier(root))));
		sources = all;
	}
}
