package com.obscura.storage.platform.services;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.obscura.storage.StorageMod;
import com.obscura.storage.compat.opac.OpacCompat;
import com.obscura.storage.platform.Services;

/** A claim and party mod (Open Parties and Claims); the facade is {@link OpacCompat}. The defaults are a game without one. */
public interface IClaimsIntegration {
	/**
	 * For a claim mod that is installed but that the integration does not fit: the server reaches nothing remotely, so
	 * no claim is bypassed. The client still allows, claims are checked by the server.
	 */
	IClaimsIntegration BLOCKED = new IClaimsIntegration() {
		@Override
		public boolean canInteract(Player player, Level level, BlockPos pos, ItemStack stack) {
			return level.isClientSide();
		}
	};
	AtomicBoolean BLOCKED_LOGGED = new AtomicBoolean();
	// Below BLOCKED and BLOCKED_LOGGED: loading may already need them
	IClaimsIntegration INSTANCE = Services.loadIntegration("openpartiesandclaims", IClaimsIntegration.class, new IClaimsIntegration() {},
			IClaimsIntegration::blocked);

	/** {@link #BLOCKED}; the first call logs why. */
	static IClaimsIntegration blocked(Throwable cause) {
		if (BLOCKED_LOGGED.compareAndSet(false, true)) {
			StorageMod.LOGGER.error("Remote access is blocked: the claims integration does not fit the installed Open Parties and Claims version", cause);
		}
		return BLOCKED;
	}

	default boolean isLoaded() {
		return false;
	}

	default boolean sameParty(MinecraftServer server, UUID a, UUID b) {
		return false;
	}

	default boolean canInteract(Player player, Level level, BlockPos pos, ItemStack stack) {
		return true;
	}

	/** {@link #canInteract}, showing the denied message in the action bar when it is not allowed. */
	default boolean checkInteract(Player player, Level level, BlockPos pos, ItemStack stack) {
		if (canInteract(player, level, pos, stack))return true;
		player.displayClientMessage(Component.translatable(OpacCompat.DENIED_MESSAGE), true);
		return false;
	}
}
