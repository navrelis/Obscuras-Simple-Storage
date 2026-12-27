package com.obscura.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.obscura.storage.screen.TerminalGrid;

class TerminalGridTest {
	@Test
	void fluidsFollowTheItems() {
		assertEquals(-1, TerminalGrid.fluidIndex(0, 5, 3));
		assertEquals(-1, TerminalGrid.fluidIndex(4, 5, 3));
		assertEquals(0, TerminalGrid.fluidIndex(5, 5, 3));
		assertEquals(2, TerminalGrid.fluidIndex(7, 5, 3));
		assertEquals(-1, TerminalGrid.fluidIndex(8, 5, 3));
		assertEquals(1, TerminalGrid.fluidIndex(1, 0, 3));
	}

	@Test
	void scrollCoversTheSum() {
		// 40 items + 20 fluids = 60 cells = 7 rows, 4 visible: 3 hidden rows
		assertEquals(0, TerminalGrid.firstRow(60, 4, 0f));
		assertEquals(3, TerminalGrid.firstRow(60, 4, 1f));
		assertEquals(0, TerminalGrid.firstRow(10, 4, 1f));
	}
}
