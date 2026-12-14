package com.obscura.storage.compat.opac;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.obscura.storage.platform.services.IClaimsIntegration;

/**
 * Open Parties and Claims (optional), as the rest of the mod sees it. Without OPAC nobody shares a party and claims do
 * not exist.
 */
public final class OpacCompat {
	public static final String DENIED_MESSAGE = "chat.simple_storage_remastered.claim_denied";

	private OpacCompat() {
	}

	public static boolean isLoaded() {
		return IClaimsIntegration.INSTANCE.isLoaded();
	}

	/** Whether the two players are members of the same OPAC party. */
	public static boolean sameParty(MinecraftServer server, UUID a, UUID b) {
		return IClaimsIntegration.INSTANCE.sameParty(server, a, b);
	}

	/**
	 * Whether OPAC's claim protection lets {@code player} use the block at {@code pos} with {@code stack}
	 * (true without OPAC or on the client). Sends no message.
	 */
	public static boolean canInteract(Player player, Level level, BlockPos pos, ItemStack stack) {
		return IClaimsIntegration.INSTANCE.canInteract(player, level, pos, stack);
	}

	/** {@link #canInteract}, showing the denied message in the action bar when it is not allowed. */
	public static boolean checkInteract(Player player, Level level, BlockPos pos, ItemStack stack) {
		return IClaimsIntegration.INSTANCE.checkInteract(player, level, pos, stack);
	}
}
