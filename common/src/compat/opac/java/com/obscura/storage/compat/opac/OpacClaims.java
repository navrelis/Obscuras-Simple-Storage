package com.obscura.storage.compat.opac;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.obscura.storage.platform.services.IClaimsIntegration;

import xaero.pac.common.parties.party.api.IPartyAPI;
import xaero.pac.common.server.api.OpenPACServerAPI;

/** Every Open Parties and Claims call of the mod. Only loaded with OPAC installed. */
public class OpacClaims implements IClaimsIntegration {
	@Override
	public boolean isLoaded() {
		return true;
	}

	@Override
	public boolean sameParty(MinecraftServer server, UUID a, UUID b) {
		if (server == null)return false;
		try {
			var parties = OpenPACServerAPI.get(server).getPartyManager();
			IPartyAPI pa = parties.getPartyByMember(a);
			if (pa == null)return false;
			IPartyAPI pb = parties.getPartyByMember(b);
			return pb != null && pa.getId().equals(pb.getId());
		} catch (LinkageError e) {
			return IClaimsIntegration.blocked(e).sameParty(server, a, b);
		}
	}

	/** True on the client: claims are checked by the server. Sends no message. */
	@Override
	public boolean canInteract(Player player, Level level, BlockPos pos, ItemStack stack) {
		if (!(level instanceof ServerLevel sl))return true;
		try {
			// true = OPAC protects the block against this interaction
			return !OpenPACServerAPI.get(sl.getServer()).getChunkProtection().onBlockInteraction(player, InteractionHand.MAIN_HAND, stack, sl, pos, Direction.UP, false, false, true);
		} catch (LinkageError e) {
			return IClaimsIntegration.blocked(e).canInteract(player, level, pos, stack);
		}
	}
}
