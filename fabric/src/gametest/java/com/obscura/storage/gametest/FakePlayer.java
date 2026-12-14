package com.obscura.storage.gametest;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

import com.mojang.authlib.GameProfile;

import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundClientInformationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.stats.Stat;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * A server player without a client. Fabric API has none for 1.19.2, so this does what its FakePlayer of later versions
 * does: nothing is sent, it cannot be hurt, does not tick and cannot open menus or ride.
 */
public class FakePlayer extends ServerPlayer {
	private static final Map<GameProfile, FakePlayer> PLAYERS = new HashMap<>();

	public static FakePlayer get(ServerLevel level, GameProfile profile) {
		return PLAYERS.computeIfAbsent(profile, p -> new FakePlayer(level, p));
	}

	protected FakePlayer(ServerLevel level, GameProfile profile) {
		super(level.getServer(), level, profile, null);
		connection = new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), this) {
			@Override
			public void send(Packet<?> packet) {}

			@Override
			public void send(Packet<?> packet, PacketSendListener listener) {}
		};
	}

	@Override
	public void tick() {}

	@Override
	public void updateOptions(ServerboundClientInformationPacket packet) {}

	@Override
	public void awardStat(Stat<?> stat, int amount) {}

	@Override
	public void resetStat(Stat<?> stat) {}

	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		return true;
	}

	@Override
	public boolean canHarmPlayer(Player other) {
		return false;
	}

	@Override
	public void die(DamageSource source) {}

	@Override
	public OptionalInt openMenu(MenuProvider provider) {
		return OptionalInt.empty();
	}

	@Override
	public boolean startRiding(Entity entity, boolean force) {
		return false;
	}
}
