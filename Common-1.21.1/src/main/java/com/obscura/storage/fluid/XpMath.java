package com.obscura.storage.fluid;

import java.util.Locale;

/**
 * Experience points and levels as vanilla counts them, and the fluid amounts the terminal shows. No game classes,
 * so JUnit can check it.
 */
public final class XpMath {
	/** Liquid experience per experience point, in millibuckets (the common convention, also Mob Grindworks'). */
	public static final int MB_PER_POINT = 20;

	private XpMath() {}

	/** Points from level 0 to the start of {@code level} (vanilla's formula). */
	public static long pointsForLevel(int level) {
		long l = Math.max(0, level);
		if (l <= 16)return l * l + 6 * l;
		if (l <= 31)return (5 * l * l - 81 * l + 720) / 2;
		return (9 * l * l - 325 * l + 4440) / 2;
	}

	/** Points from the start of {@code level} to the next one (vanilla's {@code Player.getXpNeededForNextLevel}). */
	public static int pointsToNextLevel(int level) {
		if (level >= 30)return 112 + (level - 30) * 9;
		if (level >= 15)return 37 + (level - 15) * 5;
		return 7 + level * 2;
	}

	/** The level a player with {@code points} points in total is at. */
	public static int levelForPoints(long points) {
		int l = 0;
		while (pointsForLevel(l + 1) <= points)l++;
		return l;
	}

	/**
	 * Points a deposit of {@code levels} takes from a player at {@code level} with {@code total} points: down to the
	 * start of level {@code level - levels} (or 0). {@code levels < 0} = all.
	 */
	public static long depositPoints(int level, long total, int levels) {
		if (levels < 0)return total;
		return Math.max(0, total - pointsForLevel(Math.max(0, level - levels)));
	}

	/**
	 * Points a withdrawal of {@code levels} gives a player at {@code level} with {@code total} points: up to the start
	 * of level {@code level + levels}. {@code levels < 0} = as many as the network has.
	 */
	public static long withdrawPoints(int level, long total, int levels) {
		if (levels < 0)return Long.MAX_VALUE;
		return Math.max(0, pointsForLevel(level + levels) - total);
	}

	/** Short amount at the 0.6 count scale: {@code 750m} under a bucket, then {@code 48B}, {@code 1.2kB}, {@code 3.4MB}. */
	public static String formatMb(long mb) {
		if (mb < 1000)return mb + "m";
		long b = mb / 1000;
		if (b < 1000)return b + "B";
		if (b < 1000_000)return fmt(b / 1000.0) + "kB";
		return fmt(b / 1000_000.0) + "MB";
	}

	private static String fmt(double v) {
		return v < 10 ? String.format(Locale.ROOT, "%.1f", Math.floor(v * 10) / 10) : Long.toString((long) v);
	}
}
