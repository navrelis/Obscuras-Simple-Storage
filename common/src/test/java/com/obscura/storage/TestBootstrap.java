package com.obscura.storage;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.DevUtil;

/** Vanilla bootstrap for unit tests. Since 26.x item components are only bound when data loads, so bind them here. */
public final class TestBootstrap {
	private static boolean done;

	private TestBootstrap() {}

	public static synchronized void bootstrap() {
		if (done) return;
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		// NeoForge checks in development that every component overrides equals, which the tag sets of this lookup do not
		boolean ide = DevUtil.IS_RUNNING_IN_IDE;
		DevUtil.IS_RUNNING_IN_IDE = false;
		try {
			BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())
					.forEach(DataComponentInitializers.PendingComponents::apply);
		} finally {
			DevUtil.IS_RUNNING_IN_IDE = ide;
		}
		done = true;
	}
}
