package com.obscura.storage.platform.services;

import net.minecraft.world.phys.HitResult;

import com.obscura.storage.platform.Services;

/** A VR mod (Vivecraft). The default is a game without one. */
public interface IVrIntegration {
	IVrIntegration INSTANCE = Services.loadIntegration("vivecraft", IVrIntegration.class, new IVrIntegration() {});

	/** What the VR controller points at, null to use the player's view. */
	default HitResult rayTrace(double maxDist, boolean hitFluids) {
		return null;
	}
}
