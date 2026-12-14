package com.obscura.storage;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.ServiceConfigurationError;
import java.util.UUID;
import java.util.function.Supplier;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.obscura.storage.platform.Services;
import com.obscura.storage.platform.services.IClaimsIntegration;

class ClaimsFallbackTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	@DisplayName("The blocked claims fallback denies on the server, allows on the client and shares no party")
	void blockedFallback() {
		IClaimsIntegration blocked = IClaimsIntegration.blocked(new NoSuchMethodError("test"));
		assertSame(IClaimsIntegration.BLOCKED, blocked);
		Level level = mock(Level.class);
		assertFalse(blocked.canInteract(null, level, BlockPos.ZERO, ItemStack.EMPTY));
		when(level.isClientSide()).thenReturn(true);
		assertTrue(blocked.canInteract(null, level, BlockPos.ZERO, ItemStack.EMPTY));
		assertFalse(blocked.sameParty(null, UUID.randomUUID(), UUID.randomUUID()));
		assertFalse(blocked.isLoaded());
	}

	@Test
	@DisplayName("An integration is absent without the mod or its classes, and failed when loading it throws")
	void absentOrFailed() {
		assertSame("absent", pick(false, () -> {
			throw new AssertionError("must not load without the mod");
		}));
		assertSame("absent", pick(true, Optional::empty));
		assertSame("loaded", pick(true, () -> Optional.of("loaded")));
		assertSame("failed", pick(true, () -> {
			throw new ServiceConfigurationError("test");
		}));
		assertSame("failed", pick(true, () -> {
			throw new NoClassDefFoundError("test");
		}));
	}

	private static String pick(boolean installed, Supplier<Optional<String>> load) {
		return Services.pickIntegration(installed, load, "absent", e -> "failed");
	}
}
