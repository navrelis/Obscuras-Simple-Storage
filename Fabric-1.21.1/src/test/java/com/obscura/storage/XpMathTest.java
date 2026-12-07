package com.obscura.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.obscura.storage.fluid.XpMath;

/** XP levels and points as vanilla counts them, the XP buttons' amounts and the Fluids tab's short amounts. */
public class XpMathTest {
	@Test
	void vanillaTotals() {
		assertEquals(0, XpMath.pointsForLevel(0));
		assertEquals(7, XpMath.pointsForLevel(1));
		assertEquals(315, XpMath.pointsForLevel(15));
		assertEquals(352, XpMath.pointsForLevel(16));
		assertEquals(394, XpMath.pointsForLevel(17));
		assertEquals(1395, XpMath.pointsForLevel(30));
		assertEquals(1507, XpMath.pointsForLevel(31));
		assertEquals(1628, XpMath.pointsForLevel(32));
	}

	@Test
	void stepsMatchPointsToNextLevel() {
		for (int l = 0; l < 500; l++) {
			assertEquals(XpMath.pointsToNextLevel(l), XpMath.pointsForLevel(l + 1) - XpMath.pointsForLevel(l), "level " + l);
			assertEquals(l, XpMath.levelForPoints(XpMath.pointsForLevel(l)), "start of level " + l);
			assertEquals(l, XpMath.levelForPoints(XpMath.pointsForLevel(l + 1) - 1), "end of level " + l);
		}
	}

	@Test
	void deposit() {
		long at30 = XpMath.pointsForLevel(30);
		// Level 30, no progress: one level down to 29, ten down to 20, all
		assertEquals(at30 - XpMath.pointsForLevel(29), XpMath.depositPoints(30, at30, 1));
		assertEquals(at30 - XpMath.pointsForLevel(20), XpMath.depositPoints(30, at30, 10));
		assertEquals(at30, XpMath.depositPoints(30, at30, -1));
		// Level 30 with 50 points of progress: one level takes the progress and level 29 -> 30
		assertEquals(50 + at30 - XpMath.pointsForLevel(29), XpMath.depositPoints(30, at30 + 50, 1));
		// Fewer levels than asked: down to 0
		assertEquals(XpMath.pointsForLevel(3) + 4, XpMath.depositPoints(3, XpMath.pointsForLevel(3) + 4, 10));
		assertEquals(0, XpMath.depositPoints(0, 0, 1));
	}

	@Test
	void withdraw() {
		long at30 = XpMath.pointsForLevel(30);
		assertEquals(XpMath.pointsForLevel(31) - at30, XpMath.withdrawPoints(30, at30, 1));
		assertEquals(XpMath.pointsForLevel(40) - at30 - 20, XpMath.withdrawPoints(30, at30 + 20, 10));
		assertEquals(7, XpMath.withdrawPoints(0, 0, 1));
		assertEquals(Long.MAX_VALUE, XpMath.withdrawPoints(5, 60, -1));
	}

	@Test
	void shortAmounts() {
		assertEquals("0m", XpMath.formatMb(0));
		assertEquals("750m", XpMath.formatMb(750));
		assertEquals("1B", XpMath.formatMb(1000));
		assertEquals("48B", XpMath.formatMb(48_999));
		assertEquals("999B", XpMath.formatMb(999_000));
		assertEquals("1.2kB", XpMath.formatMb(1_250_000));
		assertEquals("12kB", XpMath.formatMb(12_000_000));
		assertEquals("3.4MB", XpMath.formatMb(3_456_000_000L));
	}

	@Test
	void enchantPayment() {
		// Offer 3 (index 2) at level requirement 30 pays 3 levels: from level 27 to 30
		long p = XpMath.pointsForLevel(30) - XpMath.pointsForLevel(27);
		assertEquals(p, XpMath.enchantPoints(30, 2));
		assertEquals(XpMath.pointsForLevel(10) - XpMath.pointsForLevel(9), XpMath.enchantPoints(10, 0));
		// Cost 1 with offer 3 is never offered, but must not go below level 0
		assertEquals(XpMath.pointsForLevel(1), XpMath.enchantPoints(1, 2));
		// The network gives first, the player the rest
		assertEquals(p, XpMath.networkShare(p, p + 100));
		assertEquals(10, XpMath.networkShare(p, 10));
		assertEquals(0, XpMath.networkShare(p, 0));
	}

	@Test
	void enchantUsable() {
		long at30 = XpMath.pointsForLevel(30);
		long p = XpMath.enchantPoints(30, 2);
		// Level reached: vanilla, network not needed
		assertTrue(XpMath.enchantUsable(30, at30, 0, 30, 2));
		assertFalse(XpMath.enchantUsable(29, XpMath.pointsForLevel(29), 0, 30, 2));
		// Network alone covers the level, or player and network together
		assertTrue(XpMath.enchantUsable(0, 0, at30, 30, 2));
		assertTrue(XpMath.enchantUsable(10, XpMath.pointsForLevel(10), at30 - XpMath.pointsForLevel(10), 30, 2));
		// One point short
		assertFalse(XpMath.enchantUsable(10, XpMath.pointsForLevel(10), at30 - XpMath.pointsForLevel(10) - 1, 30, 2));
		assertTrue(p <= at30);
	}
}
