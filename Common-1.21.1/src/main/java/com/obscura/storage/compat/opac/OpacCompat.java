package com.obscura.storage.compat.opac;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.obscura.storage.platform.Platform;

import xaero.pac.common.parties.party.api.IPartyAPI;
import xaero.pac.common.server.api.OpenPACServerAPI;

/**
 * Open Parties and Claims (optional). Every OPAC call of the mod is in this class; the OPAC types are
 * only touched in {@link Api}, which is never loaded without OPAC. Without OPAC nobody shares a party
 * and claims do not exist.
 */
public final class OpacCompat {
	public static final String DENIED_MESSAGE = "chat.simple_storage_remastered.claim_denied";

	private OpacCompat() {
	}

	public static boolean isLoaded() {
		return Platform.opac;
	}

	/** Whether the two players are members of the same OPAC party. */
	public static boolean sameParty(MinecraftServer server, UUID a, UUID b) {
		return isLoaded() && server != null && Api.sameParty(server, a, b);
	}

	/**
	 * Whether OPAC's claim protection lets {@code player} use the block at {@code pos} with {@code stack}
	 * (true without OPAC or on the client). Sends no message.
	 */
	public static boolean canInteract(Player player, Level level, BlockPos pos, ItemStack stack) {
		if (!isLoaded() || !(level instanceof ServerLevel sl))return true;
		return !Api.isProtected(player, sl, pos, stack);
	}

	/** {@link #canInteract}, showing the denied message in the action bar when it is not allowed. */
	public static boolean checkInteract(Player player, Level level, BlockPos pos, ItemStack stack) {
		if (canInteract(player, level, pos, stack))return true;
		player.displayClientMessage(Component.translatable(DENIED_MESSAGE), true);
		return false;
	}

	private static final class Api {
		static boolean sameParty(MinecraftServer server, UUID a, UUID b) {
			var parties = OpenPACServerAPI.get(server).getPartyManager();
			IPartyAPI pa = parties.getPartyByMember(a);
			if (pa == null)return false;
			IPartyAPI pb = parties.getPartyByMember(b);
			return pb != null && pa.getId().equals(pb.getId());
		}

		static boolean isProtected(Player player, ServerLevel level, BlockPos pos, ItemStack stack) {
			// true = OPAC protects the block against this interaction
			return OpenPACServerAPI.get(level.getServer()).getChunkProtection().onBlockInteraction(player, InteractionHand.MAIN_HAND, stack, level, pos, Direction.UP, false, false, true);
		}
	}
}
