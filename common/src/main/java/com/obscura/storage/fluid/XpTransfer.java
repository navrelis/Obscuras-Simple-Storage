package com.obscura.storage.fluid;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.Fluid;

/**
 * Player XP to and from liquid experience in the network, {@link XpMath#MB_PER_POINT} mB per point. Only whole
 * points move; a part of a point that a tank took or gave is put back, so nothing is lost or made.
 */
public final class XpTransfer {
	private XpTransfer() {}

	public static long playerPoints(Player p) {
		return XpMath.pointsForLevel(p.experienceLevel) + Math.round(p.experienceProgress * p.getXpNeededForNextLevel());
	}

	/** Sets the player's XP to exactly {@code total} points (level and progress). */
	public static void setPlayerPoints(ServerPlayer p, long total) {
		setPoints(p, total, total - playerPoints(p));
	}

	private static void setPoints(ServerPlayer p, long total, long delta) {
		int lvl = XpMath.levelForPoints(total);
		p.setExperienceLevels(lvl);
		p.setExperiencePoints((int) (total - XpMath.pointsForLevel(lvl)));
		p.totalExperience = (int) Mth.clamp(p.totalExperience + delta, 0, Integer.MAX_VALUE);
	}

	private static long perPoint() {
		return XpMath.MB_PER_POINT * FluidNetwork.MB;
	}

	/** Deposits {@code levels} levels (-1 = all) into the network's liquid experience. Returns the points moved. */
	public static long deposit(ServerPlayer p, FluidNetwork net, int levels) {
		return deposit(p, net, levels, FluidKey::isExperience, tagFluids());
	}

	/** {@link #deposit(ServerPlayer, FluidNetwork, int)} with the XP fluids given (GameTests use water). */
	public static long deposit(ServerPlayer p, FluidNetwork net, int levels, Predicate<FluidKey> isXp, List<FluidKey> fallback) {
		long total = playerPoints(p);
		long want = XpMath.depositPoints(p.experienceLevel, total, levels);
		long per = perPoint();
		long moved = 0;
		List<FluidKey> keys = stored(net, isXp);
		for (FluidKey k : fallback)if (!keys.contains(k))keys.add(k);
		for (FluidKey k : keys) {
			if (want - moved <= 0)break;
			long fits = net.insert(k, (want - moved) * per, true) / per;
			if (fits <= 0)continue;
			long in = net.insert(k, fits * per, false);
			if (in % per > 0)net.extract(k, in % per, false);
			moved += in / per;
		}
		if (moved > 0)setPoints(p, total - moved, -moved);
		return moved;
	}

	/** Withdraws {@code levels} levels (-1 = all the network has) from its liquid experience. Returns the points moved. */
	public static long withdraw(ServerPlayer p, FluidNetwork net, int levels) {
		return withdraw(p, net, levels, FluidKey::isExperience);
	}

	public static long withdraw(ServerPlayer p, FluidNetwork net, int levels, Predicate<FluidKey> isXp) {
		long total = playerPoints(p);
		long want = Math.min(XpMath.withdrawPoints(p.experienceLevel, total, levels), Integer.MAX_VALUE - total);
		long per = perPoint();
		long moved = 0;
		for (FluidKey k : stored(net, isXp)) {
			if (want - moved <= 0)break;
			long has = net.extract(k, (want - moved) * per, true) / per;
			if (has <= 0)continue;
			long out = net.extract(k, has * per, false);
			if (out % per > 0)net.insert(k, out % per, false);
			moved += out / per;
		}
		if (moved > 0)setPoints(p, total + moved, moved);
		return moved;
	}

	/** Whole XP points stored in the network. */
	public static long storedPoints(Map<FluidKey, Long> contents) {
		return storedPoints(contents.entrySet());
	}

	public static long storedPoints(Iterable<Map.Entry<FluidKey, Long>> contents) {
		long mb = 0;
		for (Map.Entry<FluidKey, Long> e : contents)if (e.getKey().isExperience())mb += e.getValue();
		return mb / perPoint();
	}

	/** Whole XP points stored in the network. */
	public static long storedPoints(FluidNetwork net) {
		return storedPoints(net.contents());
	}

	/** Takes up to {@code points} points from the network's XP fluids ({@code simulate}: only counts). Returns the points taken. */
	public static long takePoints(FluidNetwork net, long points, boolean simulate) {
		long per = perPoint();
		long moved = 0;
		for (FluidKey k : stored(net, FluidKey::isExperience)) {
			if (points - moved <= 0)break;
			long has = net.extract(k, (points - moved) * per, true) / per;
			if (has <= 0)continue;
			if (!simulate) {
				long out = net.extract(k, has * per, false);
				if (out % per > 0)net.insert(k, out % per, false);
				has = out / per;
			}
			moved += has;
		}
		return moved;
	}

	/** The XP fluids in the network, the most first. */
	private static List<FluidKey> stored(FluidNetwork net, Predicate<FluidKey> isXp) {
		Map<FluidKey, Long> c = net.contents();
		List<FluidKey> l = new ArrayList<>();
		for (FluidKey k : c.keySet())if (isXp.test(k))l.add(k);
		l.sort(Comparator.comparing((FluidKey k) -> c.get(k)).reversed());
		return l;
	}

	/** Source fluids in {@code c:experience} and {@code forge:experience}: what a deposit puts into empty tanks. */
	private static List<FluidKey> tagFluids() {
		List<FluidKey> l = new ArrayList<>();
		for (TagKey<Fluid> tag : List.of(FluidKey.EXPERIENCE, FluidKey.EXPERIENCE_FORGE)) {
			for (Holder<Fluid> h : BuiltInRegistries.FLUID.getTagOrEmpty(tag)) {
				Fluid f = h.value();
				if (f.isSource(f.defaultFluidState()) && !l.contains(FluidKey.of(f)))l.add(FluidKey.of(f));
			}
		}
		return l;
	}
}
